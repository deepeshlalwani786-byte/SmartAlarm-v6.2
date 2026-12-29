package com.smartalarm.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartalarm.app.data.model.AlarmEntity
import com.smartalarm.app.data.model.CategoryEntity
import com.smartalarm.app.data.model.MissedAlarmEntity
import com.smartalarm.app.ui.components.AlarmCard
import com.smartalarm.app.ui.components.DashboardStatTile
import com.smartalarm.app.ui.components.NextFiveCarousel
import com.smartalarm.app.ui.viewmodel.AlarmFilter
import com.smartalarm.app.util.AlarmTimeCalculator
import com.smartalarm.app.util.HapticsHelper
import java.time.LocalDate

@Composable
fun AlarmsScreen(
    alarms: List<AlarmEntity>,
    categories: List<CategoryEntity>,
    missedAlarms: List<MissedAlarmEntity>,
    activeFilter: AlarmFilter,
    selectedCategoryId: String?,
    hapticsEnabled: Boolean,
    onFilterChange: (AlarmFilter) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onOpenMissed: () -> Unit,
    onEditAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onSkipNext: (AlarmEntity) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit
) {
    val view = LocalView.current
    val catMap = remember(categories) { categories.associateBy { it.id } }
    val today = remember { LocalDate.now() }
    val tomorrow = remember(today) { today.plusDays(1) }

    val todayCount = remember(alarms, today) {
        alarms.count { it.isEnabled && AlarmTimeCalculator.occursOnDate(it, today) }
    }
    val tomorrowCount = remember(alarms, tomorrow) {
        alarms.count { it.isEnabled && AlarmTimeCalculator.occursOnDate(it, tomorrow) }
    }
    val weekCount = remember(alarms, today) {
        alarms.count { alarm ->
            alarm.isEnabled && (0L..6L).any { AlarmTimeCalculator.occursOnDate(alarm, today.plusDays(it)) }
        }
    }
    val skippedCount = remember(alarms) { alarms.count { it.isSkippedNext } }

    val upcoming = remember(alarms) {
        alarms.filter { it.isEnabled && it.nextTriggerMillis > System.currentTimeMillis() }
            .sortedBy { it.nextTriggerMillis }
            .take(5)
    }

    val filteredAlarms = remember(alarms, activeFilter, selectedCategoryId, today, tomorrow) {
        alarms.filter { alarm ->
            val catMatch = selectedCategoryId == null || alarm.categoryId == selectedCategoryId
            val filterMatch = when (activeFilter) {
                AlarmFilter.ALL -> true
                AlarmFilter.TODAY -> AlarmTimeCalculator.occursOnDate(alarm, today)
                AlarmFilter.TOMORROW -> AlarmTimeCalculator.occursOnDate(alarm, tomorrow)
                AlarmFilter.THIS_WEEK -> (0L..6L).any { AlarmTimeCalculator.occursOnDate(alarm, today.plusDays(it)) }
                AlarmFilter.SKIPPED -> alarm.isSkippedNext
            }
            catMatch && filterMatch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (upcoming.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                NextFiveCarousel(
                    upcoming = upcoming,
                    categoriesMap = catMap,
                    hapticsEnabled = hapticsEnabled,
                    onAlarmClick = onEditAlarm
                )
            }
        }

        // Balanced 2x2 Dashboard
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardStatTile(
                        label = "Today",
                        count = todayCount,
                        icon = Icons.Rounded.Today,
                        iconTint = MaterialTheme.colorScheme.primary,
                        isSelected = activeFilter == AlarmFilter.TODAY,
                        hapticsEnabled = hapticsEnabled,
                        onClick = { onFilterChange(AlarmFilter.TODAY) },
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatTile(
                        label = "Tomorrow",
                        count = tomorrowCount,
                        icon = Icons.Rounded.WbSunny,
                        iconTint = Color(0xFFD97706),
                        isSelected = activeFilter == AlarmFilter.TOMORROW,
                        hapticsEnabled = hapticsEnabled,
                        onClick = { onFilterChange(AlarmFilter.TOMORROW) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardStatTile(
                        label = "All",
                        count = alarms.size,
                        icon = Icons.Rounded.Alarm,
                        iconTint = Color(0xFF0F766E),
                        isSelected = activeFilter == AlarmFilter.ALL,
                        hapticsEnabled = hapticsEnabled,
                        onClick = { onFilterChange(AlarmFilter.ALL) },
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatTile(
                        label = "Missed",
                        count = missedAlarms.count { !it.acknowledged },
                        icon = Icons.Rounded.NotificationsOff,
                        iconTint = Color(0xFFDC2626),
                        isSelected = false,
                        hapticsEnabled = hapticsEnabled,
                        onClick = onOpenMissed,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 2-pill bar: This Week & Skipped
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (activeFilter == AlarmFilter.THIS_WEEK)
                            MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        onClick = {
                            HapticsHelper.click(view, hapticsEnabled)
                            onFilterChange(AlarmFilter.THIS_WEEK)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "This Week ($weekCount)",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Medium,
                                color = if (activeFilter == AlarmFilter.THIS_WEEK)
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (activeFilter == AlarmFilter.SKIPPED)
                            Color(0xFFFEF3C7)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        onClick = {
                            HapticsHelper.click(view, hapticsEnabled)
                            onFilterChange(AlarmFilter.SKIPPED)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Skipped ($skippedCount)",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Medium,
                                color = if (activeFilter == AlarmFilter.SKIPPED) Color(0xFF92400E)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // Category Filter Chips (tapping + FAB auto-selects this active category!)
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = {
                            HapticsHelper.click(view, hapticsEnabled)
                            onCategorySelected(null)
                        },
                        label = { Text("All Categories") }
                    )
                }
                items(categories, key = { it.id }) { category ->
                    FilterChip(
                        selected = selectedCategoryId == category.id,
                        onClick = {
                            HapticsHelper.click(view, hapticsEnabled)
                            onCategorySelected(
                                if (selectedCategoryId == category.id) null else category.id
                            )
                        },
                        label = { Text(category.name) }
                    )
                }
            }
        }

        if (filteredAlarms.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (selectedCategoryId != null) {
                            "No alarms in ${catMap[selectedCategoryId]?.name ?: "this category"} yet"
                        } else {
                            "No matching alarms"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (selectedCategoryId != null) {
                            "Tap + to create one directly in ${catMap[selectedCategoryId]?.name}."
                        } else {
                            "Tap + to schedule your first alarm."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredAlarms, key = { it.id }) { alarm ->
                val cat = catMap[alarm.categoryId] ?: categories.first()
                AlarmCard(
                    alarm = alarm,
                    category = cat,
                    effectiveVolume = alarm.volumePercent ?: cat.defaultVolumePercent,
                    hapticsEnabled = hapticsEnabled,
                    onToggle = { onToggleAlarm(alarm, it) },
                    onSkipNext = { onSkipNext(alarm) },
                    onEdit = { onEditAlarm(alarm) },
                    onDelete = { onDeleteAlarm(alarm) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}
