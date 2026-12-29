package com.smartalarm.app.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartalarm.app.SmartAlarmApp
import com.smartalarm.app.alarm.AlarmPlaybackService
import com.smartalarm.app.alarm.AlarmScheduler
import com.smartalarm.app.data.backup.BackupManager
import com.smartalarm.app.data.backup.ImportSummary
import com.smartalarm.app.data.model.AlarmEntity
import com.smartalarm.app.data.model.CategoryEntity
import com.smartalarm.app.data.model.DefaultCategories
import com.smartalarm.app.data.model.MissedAlarmEntity
import com.smartalarm.app.data.model.RepeatType
import com.smartalarm.app.data.model.TaskEntity
import com.smartalarm.app.data.model.ThemeMode
import com.smartalarm.app.data.model.ThemePalette
import com.smartalarm.app.data.model.WaterLogEntity
import com.smartalarm.app.data.prefs.UserSettings
import com.smartalarm.app.util.AlarmTimeCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class AlarmFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    TOMORROW("Tomorrow"),
    THIS_WEEK("This Week"),
    SKIPPED("Skipped")
}

class SmartAlarmViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SmartAlarmApp
    private val dao = app.database.dao()
    private val prefs = app.preferences

    val categories: StateFlow<List<CategoryEntity>> = dao.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DefaultCategories.seed)

    val alarms: StateFlow<List<AlarmEntity>> = dao.observeAlarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val missedAlarms: StateFlow<List<MissedAlarmEntity>> = dao.observeMissedAlarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waterLogsToday: StateFlow<List<WaterLogEntity>> =
        dao.observeWaterLogsForDay(LocalDate.now().toEpochDay())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = dao.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<UserSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            if (dao.getAllCategories().isEmpty()) {
                dao.upsertCategories(DefaultCategories.seed)
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun resolveCategory(categoryId: String): CategoryEntity {
        return categories.value.firstOrNull { it.id == categoryId }
            ?: DefaultCategories.seed.first()
    }

    fun effectiveVolumeFor(alarm: AlarmEntity): Int {
        return alarm.volumePercent ?: resolveCategory(alarm.categoryId).defaultVolumePercent
    }

    fun saveAlarm(alarm: AlarmEntity, isNew: Boolean) {
        viewModelScope.launch {
            val currentSettings = settings.value
            val repeat = RepeatType.fromName(alarm.repeatType)
            val finalEnabled = if (isNew && repeat == RepeatType.ONCE) {
                currentSettings.autoEnableOneTimeAlarm
            } else {
                alarm.isEnabled
            }
            val nextMillis = AlarmTimeCalculator.computeNextTriggerMillis(
                alarm.copy(isEnabled = finalEnabled)
            )
            val toPersist = alarm.copy(
                isEnabled = finalEnabled,
                nextTriggerMillis = nextMillis
            )
            val id = if (isNew) dao.insertAlarm(toPersist) else {
                dao.updateAlarm(toPersist)
                toPersist.id
            }
            val saved = toPersist.copy(id = id)
            val category = resolveCategory(saved.categoryId)
            val effVolume = saved.volumePercent ?: category.defaultVolumePercent
            if (saved.isEnabled) {
                AlarmScheduler.schedule(app, saved, nextMillis, category.name, effVolume)
            } else {
                AlarmScheduler.cancel(app, saved.id)
            }
            _statusMessage.value = if (saved.isEnabled) {
                "Alarm set ${AlarmTimeCalculator.formatCountdown(nextMillis)}"
            } else {
                "Alarm saved paused"
            }
        }
    }

    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            val updatedBase = alarm.copy(
                isEnabled = enabled,
                isSkippedNext = if (!enabled) false else alarm.isSkippedNext
            )
            val nextMillis = AlarmTimeCalculator.computeNextTriggerMillis(updatedBase)
            val updated = updatedBase.copy(nextTriggerMillis = nextMillis)
            dao.updateAlarm(updated)
            val category = resolveCategory(updated.categoryId)
            val effVolume = updated.volumePercent ?: category.defaultVolumePercent
            if (enabled) {
                AlarmScheduler.schedule(app, updated, nextMillis, category.name, effVolume)
            } else {
                AlarmScheduler.cancel(app, updated.id)
            }
        }
    }

    fun toggleSkipNext(alarm: AlarmEntity) {
        viewModelScope.launch {
            val newSkip = !alarm.isSkippedNext
            val updatedBase = alarm.copy(isSkippedNext = newSkip)
            val nextMillis = AlarmTimeCalculator.computeNextTriggerMillis(updatedBase)
            val updated = updatedBase.copy(nextTriggerMillis = nextMillis)
            dao.updateAlarm(updated)
            if (updated.isEnabled) {
                val category = resolveCategory(updated.categoryId)
                val effVolume = updated.volumePercent ?: category.defaultVolumePercent
                AlarmScheduler.schedule(app, updated, nextMillis, category.name, effVolume)
            }
            _statusMessage.value = if (newSkip) "Next occurrence skipped" else "Skip removed"
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancel(app, alarm.id)
            dao.deleteAlarm(alarm)
            _statusMessage.value = "Deleted \"${alarm.title}\""
        }
    }

    fun testRingAlarm(alarm: AlarmEntity) {
        val category = resolveCategory(alarm.categoryId)
        val effVolume = alarm.volumePercent ?: category.defaultVolumePercent
        val serviceIntent = Intent(app, AlarmPlaybackService::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmScheduler.EXTRA_TITLE, alarm.title)
            putExtra(AlarmScheduler.EXTRA_CATEGORY_ID, alarm.categoryId)
            putExtra(AlarmScheduler.EXTRA_CATEGORY_NAME, category.name)
            putExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, effVolume)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
            putExtra(AlarmScheduler.EXTRA_VOICE, alarm.voiceAnnouncement)
            putExtra(AlarmScheduler.EXTRA_VIBRATE, alarm.vibrate)
            putExtra(AlarmScheduler.EXTRA_PHOTO_URI, alarm.photoUri)
        }
        androidx.core.content.ContextCompat.startForegroundService(app, serviceIntent)
    }

    // Categories
    fun updateCategoryVolume(categoryId: String, volumePercent: Int) {
        viewModelScope.launch {
            val clamped = volumePercent.coerceIn(0, 100)
            dao.updateCategoryVolume(categoryId, clamped)
            val catName = resolveCategory(categoryId).name
            alarms.value
                .filter { it.isEnabled && it.categoryId == categoryId && it.volumePercent == null }
                .forEach { alarm ->
                    AlarmScheduler.schedule(app, alarm, alarm.nextTriggerMillis, catName, clamped)
                }
        }
    }

    fun updateCategoryEventVisibility(categoryId: String, showInEvents: Boolean) {
        viewModelScope.launch {
            dao.updateCategoryEventVisibility(categoryId, showInEvents)
        }
    }

    fun addCustomCategory(name: String, colorHex: Long) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val id = clean.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                .ifEmpty { "cat_${System.currentTimeMillis()}" }
            dao.upsertCategory(
                CategoryEntity(
                    id = id,
                    name = clean,
                    colorHex = colorHex,
                    defaultVolumePercent = 80,
                    showInEvents = true,
                    sortOrder = categories.value.size
                )
            )
            _statusMessage.value = "Category \"$clean\" added"
        }
    }

    // Missed alarms
    fun acknowledgeAllMissed() {
        viewModelScope.launch {
            dao.acknowledgeAllMissedAlarms()
        }
    }

    fun clearAllMissed() {
        viewModelScope.launch {
            dao.clearMissedAlarms()
        }
    }

    // Water
    fun logWater(amountMl: Int) {
        viewModelScope.launch {
            dao.insertWaterLog(
                WaterLogEntity(
                    amountMl = amountMl,
                    dateEpochDay = LocalDate.now().toEpochDay()
                )
            )
        }
    }

    fun deleteWaterLog(log: WaterLogEntity) {
        viewModelScope.launch {
            dao.deleteWaterLog(log)
        }
    }

    fun updateWaterGoal(goalMl: Int, cupMl: Int) {
        viewModelScope.launch {
            prefs.setWaterGoal(goalMl, cupMl)
        }
    }

    // Tasks
    fun addTask(title: String, categoryId: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            dao.insertTask(
                TaskEntity(
                    title = clean,
                    categoryId = categoryId
                )
            )
        }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch {
            dao.updateTask(task.copy(isCompleted = !task.isCompleted))
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            dao.deleteTask(task)
        }
    }

    // Settings
    fun setAutoEnableOneTime(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoEnableOneTime(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setThemePalette(palette: ThemePalette) {
        viewModelScope.launch { prefs.setThemePalette(palette) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setHapticsEnabled(enabled) }
    }

    // Export / Import
    suspend fun buildBackupJson(): String = BackupManager.exportToJson(dao, prefs)

    fun importBackupJson(jsonString: String, replaceExisting: Boolean, onDone: (ImportSummary?) -> Unit) {
        viewModelScope.launch {
            try {
                val summary = BackupManager.importFromJson(jsonString, replaceExisting, dao, prefs)
                val catMap = dao.getAllCategories().associateBy { it.id }
                dao.getEnabledAlarms().forEach { alarm ->
                    val nextMillis = AlarmTimeCalculator.computeNextTriggerMillis(alarm)
                    dao.updateAlarm(alarm.copy(nextTriggerMillis = nextMillis))
                    val cat = catMap[alarm.categoryId]
                    val effVol = alarm.volumePercent ?: cat?.defaultVolumePercent ?: 80
                    AlarmScheduler.schedule(app, alarm, nextMillis, cat?.name ?: "Personal", effVol)
                }
                _statusMessage.value =
                    "Imported ${summary.alarmsImported} alarms & ${summary.categoriesImported} categories"
                onDone(summary)
            } catch (e: Exception) {
                _statusMessage.value = "Import failed: ${e.message ?: "Invalid file"}"
                onDone(null)
            }
        }
    }
}
