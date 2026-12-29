package com.smartalarm.app.util

import com.smartalarm.app.data.model.AlarmEntity
import com.smartalarm.app.data.model.RepeatType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object AlarmTimeCalculator {

    private val shortTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm", Locale.getDefault())
    private val amPmFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("a", Locale.getDefault())
    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

    fun parseCustomDays(csv: String): Set<DayOfWeek> {
        if (csv.isBlank()) return emptySet()
        return csv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .map { DayOfWeek.of(it) }
            .toSet()
    }

    fun formatCustomDaysCsv(days: Set<DayOfWeek>): String =
        days.sortedBy { it.value }.joinToString(",") { it.value.toString() }

    fun computeNextTriggerMillis(
        alarm: AlarmEntity,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val now = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zone)
        val time = LocalTime.of(alarm.hour.coerceIn(0, 23), alarm.minute.coerceIn(0, 59))
        val repeat = RepeatType.fromName(alarm.repeatType)
        val skipOffset = if (alarm.isSkippedNext) 1 else 0

        val baseCandidate: LocalDateTime = when (repeat) {
            RepeatType.ONCE -> {
                val anchorDate = alarm.scheduledDateEpochDay?.let { LocalDate.ofEpochDay(it) }
                if (anchorDate != null) {
                    val candidate = LocalDateTime.of(anchorDate, time)
                    if (candidate.isAfter(now)) candidate else LocalDateTime.of(now.toLocalDate(), time).let {
                        if (it.isAfter(now)) it else it.plusDays(1)
                    }
                } else {
                    val todayCandidate = LocalDateTime.of(now.toLocalDate(), time)
                    if (todayCandidate.isAfter(now)) todayCandidate else todayCandidate.plusDays(1)
                }
            }

            RepeatType.DAILY -> {
                var candidate = LocalDateTime.of(now.toLocalDate(), time)
                if (!candidate.isAfter(now)) candidate = candidate.plusDays(1)
                candidate.plusDays(skipOffset.toLong())
            }

            RepeatType.WEEKDAYS -> {
                findNextMatchingDay(now, time, setOf(
                    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
                ), skipOffset)
            }

            RepeatType.WEEKEND -> {
                findNextMatchingDay(now, time, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), skipOffset)
            }

            RepeatType.CUSTOM -> {
                val days = parseCustomDays(alarm.customDaysCsv).ifEmpty {
                    DayOfWeek.entries.toSet()
                }
                findNextMatchingDay(now, time, days, skipOffset)
            }

            RepeatType.MONTHLY -> {
                val anchor = alarm.scheduledDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: now.toLocalDate()
                val desiredDay = anchor.dayOfMonth
                var monthDate = now.toLocalDate().withDayOfMonth(
                    desiredDay.coerceAtMost(now.toLocalDate().lengthOfMonth())
                )
                var candidate = LocalDateTime.of(monthDate, time)
                if (!candidate.isAfter(now)) {
                    val nextMonth = now.toLocalDate().plusMonths(1)
                    monthDate = nextMonth.withDayOfMonth(desiredDay.coerceAtMost(nextMonth.lengthOfMonth()))
                    candidate = LocalDateTime.of(monthDate, time)
                }
                if (skipOffset > 0) {
                    val nextMonth = candidate.toLocalDate().plusMonths(1)
                    candidate = LocalDateTime.of(
                        nextMonth.withDayOfMonth(desiredDay.coerceAtMost(nextMonth.lengthOfMonth())),
                        time
                    )
                }
                candidate
            }

            RepeatType.YEARLY -> {
                val anchor = alarm.scheduledDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: now.toLocalDate()
                var yearDate = safeYearDate(now.year, anchor.monthValue, anchor.dayOfMonth)
                var candidate = LocalDateTime.of(yearDate, time)
                if (!candidate.isAfter(now)) {
                    yearDate = safeYearDate(now.year + 1, anchor.monthValue, anchor.dayOfMonth)
                    candidate = LocalDateTime.of(yearDate, time)
                }
                if (skipOffset > 0) {
                    yearDate = safeYearDate(candidate.year + 1, anchor.monthValue, anchor.dayOfMonth)
                    candidate = LocalDateTime.of(yearDate, time)
                }
                candidate
            }
        }

        return baseCandidate.atZone(zone).toInstant().toEpochMilli()
    }

    private fun safeYearDate(year: Int, month: Int, day: Int): LocalDate {
        val firstOfMonth = LocalDate.of(year, month, 1)
        return firstOfMonth.withDayOfMonth(day.coerceAtMost(firstOfMonth.lengthOfMonth()))
    }

    private fun findNextMatchingDay(
        now: LocalDateTime,
        time: LocalTime,
        days: Set<DayOfWeek>,
        skipCount: Int
    ): LocalDateTime {
        var remainingSkips = skipCount
        for (offset in 0L..14L) {
            val date = now.toLocalDate().plusDays(offset)
            if (date.dayOfWeek in days) {
                val candidate = LocalDateTime.of(date, time)
                if (candidate.isAfter(now)) {
                    if (remainingSkips == 0) return candidate
                    remainingSkips--
                }
            }
        }
        return LocalDateTime.of(now.toLocalDate().plusDays(1), time)
    }

    fun occursOnDate(alarm: AlarmEntity, date: LocalDate): Boolean {
        return when (RepeatType.fromName(alarm.repeatType)) {
            RepeatType.ONCE -> {
                val anchor = alarm.scheduledDateEpochDay?.let { LocalDate.ofEpochDay(it) }
                if (anchor != null) {
                    anchor == date
                } else {
                    val triggerDate = Instant.ofEpochMilli(alarm.nextTriggerMillis)
                        .atZone(ZoneId.systemDefault()).toLocalDate()
                    triggerDate == date
                }
            }
            RepeatType.DAILY -> true
            RepeatType.WEEKDAYS -> date.dayOfWeek !in setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
            RepeatType.WEEKEND -> date.dayOfWeek in setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
            RepeatType.CUSTOM -> date.dayOfWeek in parseCustomDays(alarm.customDaysCsv)
            RepeatType.MONTHLY -> {
                val anchor = alarm.scheduledDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: return false
                val targetDay = anchor.dayOfMonth.coerceAtMost(date.lengthOfMonth())
                date.dayOfMonth == targetDay
            }
            RepeatType.YEARLY -> {
                val anchor = alarm.scheduledDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: return false
                date.monthValue == anchor.monthValue &&
                    date.dayOfMonth == anchor.dayOfMonth.coerceAtMost(date.lengthOfMonth())
            }
        }
    }

    fun formatTimeParts(hour: Int, minute: Int): Pair<String, String> {
        val time = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        return shortTimeFormatter.format(time) to amPmFormatter.format(time).uppercase(Locale.getDefault())
    }

    fun formatCountdown(triggerMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMinutes = ChronoUnit.MINUTES.between(
            Instant.ofEpochMilli(nowMillis),
            Instant.ofEpochMilli(triggerMillis)
        ).coerceAtLeast(0)
        val days = diffMinutes / (60 * 24)
        val hours = (diffMinutes % (60 * 24)) / 60
        val mins = diffMinutes % 60
        return when {
            days > 1 -> "In ${days}d ${hours}h"
            days == 1L -> "In 1d ${hours}h"
            hours > 0 -> "In ${hours}h ${mins}m"
            mins > 0 -> "In ${mins}m"
            else -> "In <1m"
        }
    }

    fun formatRepeatLabel(alarm: AlarmEntity): String {
        val repeat = RepeatType.fromName(alarm.repeatType)
        return when (repeat) {
            RepeatType.ONCE -> {
                alarm.scheduledDateEpochDay?.let {
                    dateFormatter.format(LocalDate.ofEpochDay(it))
                } ?: "One-time"
            }
            RepeatType.CUSTOM -> {
                val days = parseCustomDays(alarm.customDaysCsv)
                if (days.isEmpty()) "One-time"
                else days.sortedBy { it.value }.joinToString(" ") {
                    it.name.take(3).lowercase(Locale.getDefault())
                        .replaceFirstChar { c -> c.uppercase() }
                }
            }
            RepeatType.YEARLY -> {
                alarm.scheduledDateEpochDay?.let {
                    "Yearly · " + DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
                        .format(LocalDate.ofEpochDay(it))
                } ?: "Yearly"
            }
            RepeatType.MONTHLY -> {
                alarm.scheduledDateEpochDay?.let {
                    "Monthly · Day ${LocalDate.ofEpochDay(it).dayOfMonth}"
                } ?: "Monthly"
            }
            else -> repeat.label
        }
    }
}
