package com.smartalarm.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RepeatType(val label: String) {
    ONCE("Once"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKEND("Weekends"),
    CUSTOM("Custom"),
    MONTHLY("Monthly"),
    YEARLY("Yearly");

    companion object {
        fun fromName(value: String?): RepeatType =
            entries.firstOrNull { it.name == value } ?: ONCE
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

enum class ThemePalette(val displayName: String, val previewHex: Long) {
    OCEAN_INDIGO("Ocean Indigo", 0xFF3F51B5),
    EMERALD_SAGE("Emerald Sage", 0xFF0F766E),
    AMBER_SUNSET("Amber Sunset", 0xFFB45309),
    ROSE_QUARTZ("Rose Quartz", 0xFFBE185D),
    NORDIC_SLATE("Nordic Slate", 0xFF334155);

    companion object {
        fun fromName(value: String?): ThemePalette =
            entries.firstOrNull { it.name == value } ?: OCEAN_INDIGO
    }
}

enum class CalendarViewMode(val label: String) {
    MONTH("Month"),
    WEEK("Week"),
    AGENDA("Agenda")
}

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long,
    val defaultVolumePercent: Int = 80,
    val showInEvents: Boolean = true,
    val sortOrder: Int = 0
)

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val hour: Int,
    val minute: Int,
    val categoryId: String = "personal",
    val repeatType: String = RepeatType.ONCE.name,
    /** Comma-separated java.time.DayOfWeek values (1=Mon..7=Sun) for CUSTOM */
    val customDaysCsv: String = "",
    /** Epoch day (LocalDate.toEpochDay) for ONCE, MONTHLY, YEARLY anchor dates */
    val scheduledDateEpochDay: Long? = null,
    val isEnabled: Boolean = true,
    val isSkippedNext: Boolean = false,
    val snoozeMinutes: Int = 10,
    val voiceAnnouncement: Boolean = false,
    val vibrate: Boolean = true,
    /** Nullable per-alarm volume override (0..100). Null uses category defaultVolumePercent. */
    val volumePercent: Int? = null,
    val photoUri: String? = null,
    val notes: String = "",
    val nextTriggerMillis: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "missed_alarms")
data class MissedAlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val alarmId: Long,
    val title: String,
    val categoryId: String,
    val scheduledTimeMillis: Long,
    val loggedAtMillis: Long = System.currentTimeMillis(),
    val acknowledged: Boolean = false
)

@Entity(tableName = "water_logs")
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amountMl: Int,
    val dateEpochDay: Long,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val isCompleted: Boolean = false,
    val dueDateEpochDay: Long? = null,
    val categoryId: String = "personal",
    val createdAtMillis: Long = System.currentTimeMillis()
)

object DefaultCategories {
    val seed: List<CategoryEntity> = listOf(
        CategoryEntity("personal", "Personal", 0xFF3F51B5, 80, false, 0),
        CategoryEntity("work", "Work", 0xFF0284C7, 75, false, 1),
        CategoryEntity("medicine", "Medicine", 0xFFDC2626, 95, true, 2),
        CategoryEntity("health", "Health", 0xFF0F766E, 85, true, 3),
        CategoryEntity("anniversary", "Anniversary", 0xFFBE185D, 70, true, 4),
        CategoryEntity("birthday", "Birthday", 0xFFD97706, 75, true, 5),
        CategoryEntity("bills", "Bills", 0xFF7C3AED, 65, true, 6),
        CategoryEntity("appointment", "Appointment", 0xFF2563EB, 85, true, 7)
    )
}
