package com.smartalarm.app.data.backup

import com.smartalarm.app.data.local.SmartAlarmDao
import com.smartalarm.app.data.model.AlarmEntity
import com.smartalarm.app.data.model.CategoryEntity
import com.smartalarm.app.data.model.TaskEntity
import com.smartalarm.app.data.model.ThemeMode
import com.smartalarm.app.data.model.ThemePalette
import com.smartalarm.app.data.model.WaterLogEntity
import com.smartalarm.app.data.prefs.AppPreferences
import com.smartalarm.app.data.prefs.UserSettings
import com.smartalarm.app.util.AlarmTimeCalculator
import org.json.JSONArray
import org.json.JSONObject

data class ImportSummary(
    val alarmsImported: Int,
    val categoriesImported: Int,
    val tasksImported: Int,
    val waterLogsImported: Int
)

object BackupManager {

    const val SCHEMA_VERSION = 6

    suspend fun exportToJson(dao: SmartAlarmDao, prefs: AppPreferences): String {
        val categories = dao.getAllCategories()
        val alarms = dao.getAllAlarms()
        val tasks = dao.getAllTasks()
        val waterLogs = dao.getAllWaterLogs()
        val settings = prefs.current()

        val root = JSONObject().apply {
            put("app", "SmartAlarm")
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAtMillis", System.currentTimeMillis())

            put(
                "settings",
                JSONObject().apply {
                    put("autoEnableOneTimeAlarm", settings.autoEnableOneTimeAlarm)
                    put("themeMode", settings.themeMode.name)
                    put("themePalette", settings.themePalette.name)
                    put("hapticsEnabled", settings.hapticsEnabled)
                    put("waterDailyGoalMl", settings.waterDailyGoalMl)
                    put("waterCupSizeMl", settings.waterCupSizeMl)
                    put("defaultSnoozeMinutes", settings.defaultSnoozeMinutes)
                }
            )

            put(
                "categories",
                JSONArray().apply {
                    categories.forEach { cat ->
                        put(
                            JSONObject().apply {
                                put("id", cat.id)
                                put("name", cat.name)
                                put("colorHex", cat.colorHex)
                                put("defaultVolumePercent", cat.defaultVolumePercent)
                                put("showInEvents", cat.showInEvents)
                                put("sortOrder", cat.sortOrder)
                            }
                        )
                    }
                }
            )

            put(
                "alarms",
                JSONArray().apply {
                    alarms.forEach { alarm ->
                        put(
                            JSONObject().apply {
                                put("title", alarm.title)
                                put("hour", alarm.hour)
                                put("minute", alarm.minute)
                                put("categoryId", alarm.categoryId)
                                put("repeatType", alarm.repeatType)
                                put("customDaysCsv", alarm.customDaysCsv)
                                if (alarm.scheduledDateEpochDay != null) {
                                    put("scheduledDateEpochDay", alarm.scheduledDateEpochDay)
                                }
                                put("isEnabled", alarm.isEnabled)
                                put("isSkippedNext", alarm.isSkippedNext)
                                put("snoozeMinutes", alarm.snoozeMinutes)
                                put("voiceAnnouncement", alarm.voiceAnnouncement)
                                put("vibrate", alarm.vibrate)
                                if (alarm.volumePercent != null) {
                                    put("volumePercent", alarm.volumePercent)
                                }
                                if (alarm.photoUri != null) {
                                    put("photoUri", alarm.photoUri)
                                }
                                put("notes", alarm.notes)
                            }
                        )
                    }
                }
            )

            put(
                "tasks",
                JSONArray().apply {
                    tasks.forEach { task ->
                        put(
                            JSONObject().apply {
                                put("title", task.title)
                                put("isCompleted", task.isCompleted)
                                if (task.dueDateEpochDay != null) {
                                    put("dueDateEpochDay", task.dueDateEpochDay)
                                }
                                put("categoryId", task.categoryId)
                            }
                        )
                    }
                }
            )

            put(
                "waterLogs",
                JSONArray().apply {
                    waterLogs.forEach { log ->
                        put(
                            JSONObject().apply {
                                put("amountMl", log.amountMl)
                                put("dateEpochDay", log.dateEpochDay)
                                put("timestampMillis", log.timestampMillis)
                            }
                        )
                    }
                }
            )
        }

        prefs.setLastBackupTimestamp(System.currentTimeMillis())
        return root.toString(2)
    }

    suspend fun importFromJson(
        jsonString: String,
        replaceExisting: Boolean,
        dao: SmartAlarmDao,
        prefs: AppPreferences
    ): ImportSummary {
        val root = JSONObject(jsonString)
        val appName = root.optString("app", "")
        if (appName.isNotEmpty() && !appName.equals("SmartAlarm", ignoreCase = true)) {
            throw IllegalArgumentException("This file is not a SmartAlarm backup.")
        }

        val categoriesList = mutableListOf<CategoryEntity>()
        val categoriesArray = root.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until categoriesArray.length()) {
            val obj = categoriesArray.getJSONObject(i)
            categoriesList.add(
                CategoryEntity(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    colorHex = obj.optLong("colorHex", 0xFF3F51B5),
                    defaultVolumePercent = obj.optInt("defaultVolumePercent", 80).coerceIn(0, 100),
                    showInEvents = obj.optBoolean("showInEvents", true),
                    sortOrder = obj.optInt("sortOrder", i)
                )
            )
        }

        val alarmsList = mutableListOf<AlarmEntity>()
        val alarmsArray = root.optJSONArray("alarms") ?: JSONArray()
        for (i in 0 until alarmsArray.length()) {
            val obj = alarmsArray.getJSONObject(i)
            val base = AlarmEntity(
                id = 0L,
                title = obj.optString("title", "Alarm"),
                hour = obj.optInt("hour", 7).coerceIn(0, 23),
                minute = obj.optInt("minute", 0).coerceIn(0, 59),
                categoryId = obj.optString("categoryId", "personal"),
                repeatType = obj.optString("repeatType", "ONCE"),
                customDaysCsv = obj.optString("customDaysCsv", ""),
                scheduledDateEpochDay = if (obj.has("scheduledDateEpochDay") && !obj.isNull("scheduledDateEpochDay")) {
                    obj.getLong("scheduledDateEpochDay")
                } else null,
                isEnabled = obj.optBoolean("isEnabled", true),
                isSkippedNext = obj.optBoolean("isSkippedNext", false),
                snoozeMinutes = obj.optInt("snoozeMinutes", 10).coerceIn(1, 60),
                voiceAnnouncement = obj.optBoolean("voiceAnnouncement", false),
                vibrate = obj.optBoolean("vibrate", true),
                volumePercent = if (obj.has("volumePercent") && !obj.isNull("volumePercent")) {
                    obj.getInt("volumePercent").coerceIn(0, 100)
                } else null,
                photoUri = if (obj.has("photoUri") && !obj.isNull("photoUri")) {
                    obj.getString("photoUri")
                } else null,
                notes = obj.optString("notes", "")
            )
            alarmsList.add(
                base.copy(nextTriggerMillis = AlarmTimeCalculator.computeNextTriggerMillis(base))
            )
        }

        val tasksList = mutableListOf<TaskEntity>()
        val tasksArray = root.optJSONArray("tasks") ?: JSONArray()
        for (i in 0 until tasksArray.length()) {
            val obj = tasksArray.getJSONObject(i)
            tasksList.add(
                TaskEntity(
                    id = 0L,
                    title = obj.optString("title", "Task"),
                    isCompleted = obj.optBoolean("isCompleted", false),
                    dueDateEpochDay = if (obj.has("dueDateEpochDay") && !obj.isNull("dueDateEpochDay")) {
                        obj.getLong("dueDateEpochDay")
                    } else null,
                    categoryId = obj.optString("categoryId", "personal")
                )
            )
        }

        val waterList = mutableListOf<WaterLogEntity>()
        val waterArray = root.optJSONArray("waterLogs") ?: JSONArray()
        for (i in 0 until waterArray.length()) {
            val obj = waterArray.getJSONObject(i)
            waterList.add(
                WaterLogEntity(
                    id = 0L,
                    amountMl = obj.optInt("amountMl", 250),
                    dateEpochDay = obj.optLong("dateEpochDay", 0L),
                    timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis())
                )
            )
        }

        if (replaceExisting) {
            dao.clearAllAlarms()
            dao.clearTasks()
            dao.clearWaterLogs()
        }

        if (categoriesList.isNotEmpty()) dao.upsertCategories(categoriesList)
        if (alarmsList.isNotEmpty()) dao.insertAlarms(alarmsList)
        tasksList.forEach { dao.insertTask(it) }
        waterList.forEach { dao.insertWaterLog(it) }

        root.optJSONObject("settings")?.let { s ->
            prefs.applyImportedSettings(
                UserSettings(
                    autoEnableOneTimeAlarm = s.optBoolean("autoEnableOneTimeAlarm", true),
                    themeMode = ThemeMode.fromName(s.optString("themeMode")),
                    themePalette = ThemePalette.fromName(s.optString("themePalette")),
                    hapticsEnabled = s.optBoolean("hapticsEnabled", true),
                    waterDailyGoalMl = s.optInt("waterDailyGoalMl", 2500),
                    waterCupSizeMl = s.optInt("waterCupSizeMl", 250),
                    defaultSnoozeMinutes = s.optInt("defaultSnoozeMinutes", 10)
                )
            )
        }

        return ImportSummary(
            alarmsImported = alarmsList.size,
            categoriesImported = categoriesList.size,
            tasksImported = tasksList.size,
            waterLogsImported = waterList.size
        )
    }
}
