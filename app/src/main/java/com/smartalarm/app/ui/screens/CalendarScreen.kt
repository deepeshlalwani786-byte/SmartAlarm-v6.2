package com.smartalarm.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartalarm.app.data.model.AlarmEntity
import com.smartalarm.app.data.model.CalendarViewMode
import com.smartalarm.app.data.model.CategoryEntity
import com.smartalarm.app.ui.theme.TabularStyle
import com.smartalarm.app.util.AlarmTimeCalculator
import com.smartalarm.app.util.HapticsHelper
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    alarms: List<AlarmEntity>,
    categories: List<CategoryEntity>,
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    onAddAlarmOnDate: (LocalDate) -> Unit,
    onEditAlarm: (AlarmEntity) -> Unit
) {
    val view = LocalView.current
    var mode by remember { mutableStateOf(CalendarViewMode.WEEK) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var displayedMonth by remember { mutableStateOf(YearMonth.now()) }
    val catMap = remember(categories) { categories.associateBy { it.id } }

    val weekStart = remember(selectedDate) {
        selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val weekDays = remember(weekStart) { (0L..6L).map { weekStart.plusDays(it) } }
    val today = remember { LocalDate.now() }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                HapticsHelper.click(view, hapticsEnabled)
                onBack()
            }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Calendar",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = {
                HapticsHelper.click(view, hapticsEnabled)
                selectedDate = today
                displayedMonth = YearMonth.from(today)
            }) {
                Text("Today")
            }
            IconButton(onClick = {
                HapticsHelper.click(view, hapticsEnabled)
                onAddAlarmOnDate(selectedDate)
            }) {
                Icon(Icons.Rounded.Add, contentDescription = "Add alarm for selected date")
            }
        }

        // View Mode Switcher: Month | Week | Agenda
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            CalendarViewMode.entries.forEachIndexed { index, item ->
                SegmentedButton(
                    selected = mode == item,
                    onClick = {
                        HapticsHelper.click(view, hapticsEnabled)
                        mode = item
                    },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = CalendarViewMode.entries.size
                    ),
                    label = { Text(item.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (mode) {
            CalendarViewMode.MONTH -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = {
                        HapticsHelper.tick(view, hapticsEnabled)
                        displayedMonth = displayedMonth.minusMonths(1)
                    }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                    }
                    Text(
                        text = displayedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    IconButton(onClick = {
                        HapticsHelper.tick(view, hapticsEnabled)
                        displayedMonth = displayedMonth.plusMonths(1)
                    }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                    }
                }

                // Weekday headers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val firstDay = displayedMonth.atDay(1)
                val offset = (firstDay.dayOfWeek.value - 1)
                val totalCells = offset + displayedMonth.lengthOfMonth()
                val rows = (totalCells + 6) / 7

                Column(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (c in 0..6) {
                                val cellIdx = r * 7 + c
                                val dayNum = cellIdx - offset + 1
                                if (dayNum in 1..displayedMonth.lengthOfMonth()) {
                                    val date = displayedMonth.atDay(dayNum)
                                    val dayAlarms = alarms.filter { AlarmTimeCalculator.occursOnDate(it, date) }
                                    val isSelected = date == selectedDate
                                    val isToday = date == today

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable {
                                                HapticsHelper.tick(view, hapticsEnabled)
                                                selectedDate = date
                                            }
                                            .padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = TabularStyle.copy(
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            dayAlarms.take(3).forEach { a ->
                                                val dotColor = if (isSelected) Color.White
                                                else Color(catMap[a.categoryId]?.colorHex ?: 0xFF3F51B5)
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .background(dotColor, CircleShape)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                DayAlarmList(
                    date = selectedDate,
                    alarms = alarms.filter { AlarmTimeCalculator.occursOnDate(it, selectedDate) },
                    catMap = catMap,
                    hapticsEnabled = hapticsEnabled,
                    onEditAlarm = onEditAlarm,
                    onAddAlarm = { onAddAlarmOnDate(selectedDate) }
                )
            }

            CalendarViewMode.WEEK -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = {
                        HapticsHelper.tick(view, hapticsEnabled)
                        selectedDate = selectedDate.minusWeeks(1)
                    }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous week")
                    }
                    Text(
                        text = "${weekDays.first().format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))} – ${weekDays.last().format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    IconButton(onClick = {
                        HapticsHelper.tick(view, hapticsEnabled)
                        selectedDate = selectedDate.plusWeeks(1)
                    }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next week")
                    }
                }

                // 7-day Horizontal Week Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    weekDays.forEach { day ->
                        val count = alarms.count { AlarmTimeCalculator.occursOnDate(it, day) }
                        val isSelected = day == selectedDate
                        val isToday = day == today

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isToday -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                )
                                .clickable {
                                    HapticsHelper.tick(view, hapticsEnabled)
                                    selectedDate = day
                                }
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = day.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = day.dayOfMonth.toString(),
                                style = TabularStyle.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(
                                        when {
                                            count == 0 -> Color.Transparent
                                            isSelected -> Color.White
                                            else -> MaterialTheme.colorScheme.primary
                                        },
                                        CircleShape
                                    )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Week Timeline Breakdown (all 7 days visible)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(weekDays, key = { it.toEpochDay() }) { day ->
                        val dayAlarms = alarms.filter { AlarmTimeCalculator.occursOnDate(it, day) }
                            .sortedWith(compareBy({ it.hour }, { it.minute }))
                        val isToday = day == today
                        val isSelected = day == selectedDate

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = day.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())) +
                                            if (isToday) " · Today" else "",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (isToday) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    Text(
                                        text = "${dayAlarms.size} alarm${if (dayAlarms.size == 1) "" else "s"}",
                                        style = TabularStyle.copy(
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }

                                if (dayAlarms.isEmpty()) {
                                    Text(
                                        text = "No alarms scheduled",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    dayAlarms.forEach { alarm ->
                                        val cat = catMap[alarm.categoryId]
                                        val (t, ap) = AlarmTimeCalculator.formatTimeParts(alarm.hour, alarm.minute)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    HapticsHelper.click(view, hapticsEnabled)
                                                    onEditAlarm(alarm)
                                                }
                                                .padding(vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 3.dp, height = 22.dp)
                                                    .background(Color(cat?.colorHex ?: 0xFF3F51B5), RoundedCornerShape(2.dp))
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "$t $ap",
                                                style = TabularStyle.copy(
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                modifier = Modifier.width(68.dp)
                                            )
                                            Text(
                                                text = alarm.title.ifBlank { cat?.name ?: "Alarm" },
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            CalendarViewMode.AGENDA -> {
                val upcomingDates = remember(today) { (0L..13L).map { today.plusDays(it) } }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    upcomingDates.forEach { day ->
                        val dayAlarms = alarms.filter { AlarmTimeCalculator.occursOnDate(it, day) }
                            .sortedWith(compareBy({ it.hour }, { it.minute }))
                        if (dayAlarms.isNotEmpty()) {
                            item(key = "hdr_${day.toEpochDay()}") {
                                Text(
                                    text = day.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                            items(dayAlarms, key = { "${day.toEpochDay()}_${it.id}" }) { alarm ->
                                val cat = catMap[alarm.categoryId]
                                val (t, ap) = AlarmTimeCalculator.formatTimeParts(alarm.hour, alarm.minute)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            HapticsHelper.click(view, hapticsEnabled)
                                            onEditAlarm(alarm)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$t $ap",
                                            style = TabularStyle.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.width(72.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = alarm.title.ifBlank { cat?.name ?: "Alarm" },
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = cat?.name ?: "Personal",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(cat?.colorHex ?: 0xFF3F51B5)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayAlarmList(
    date: LocalDate,
    alarms: List<AlarmEntity>,
    catMap: Map<String, CategoryEntity>,
    hapticsEnabled: Boolean,
    onEditAlarm: (AlarmEntity) -> Unit,
    onAddAlarm: () -> Unit
) {
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Button(onClick = {
            HapticsHelper.click(view, hapticsEnabled)
            onAddAlarm()
        }) {
            Text("+ Add alarm")
        }
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (alarms.isEmpty()) {
            item {
                Text(
                    text = "No alarms scheduled on this date.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(alarms, key = { it.id }) { alarm ->
                val cat = catMap[alarm.categoryId]
                val (t, ap) = AlarmTimeCalculator.formatTimeParts(alarm.hour, alarm.minute)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            HapticsHelper.click(view, hapticsEnabled)
                            onEditAlarm(alarm)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 4.dp, height = 28.dp)
                                .background(Color(cat?.colorHex ?: 0xFF3F51B5), RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "$t $ap",
                            style = TabularStyle.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.width(72.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = alarm.title.ifBlank { cat?.name ?: "Alarm" },
                                fontWeight = FontWeight.Medium,
                                maxLines = 2
                            )
                            Text(
                                text = cat?.name ?: "Personal",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(cat?.colorHex ?: 0xFF3F51B5)
                            )
                        }
                    }
                }
            }
        }
    }
}
