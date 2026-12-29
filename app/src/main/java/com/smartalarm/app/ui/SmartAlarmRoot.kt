package com.smartalarm.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartalarm.app.data.model.AlarmEntity
import com.smartalarm.app.ui.screens.AlarmEditorSheet
import com.smartalarm.app.ui.screens.AlarmsScreen
import com.smartalarm.app.ui.screens.CalendarScreen
import com.smartalarm.app.ui.screens.EventsScreen
import com.smartalarm.app.ui.screens.MissedAlarmsScreen
import com.smartalarm.app.ui.screens.SettingsScreen
import com.smartalarm.app.ui.screens.TasksScreen
import com.smartalarm.app.ui.screens.TimerStopwatchScreen
import com.smartalarm.app.ui.screens.WaterScreen
import com.smartalarm.app.ui.viewmodel.AlarmFilter
import com.smartalarm.app.ui.viewmodel.SmartAlarmViewModel
import com.smartalarm.app.util.HapticsHelper
import java.time.LocalDate

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ALARMS("Alarms", Icons.Rounded.Alarm, Icons.Outlined.Alarm),
    EVENTS("Events", Icons.Rounded.Event, Icons.Outlined.Event),
    WATER("Water", Icons.Rounded.WaterDrop, Icons.Outlined.WaterDrop),
    TIMER("Timer", Icons.Rounded.Timer, Icons.Outlined.Timer),
    TASKS("Tasks", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle)
}

private enum class SubScreen { NONE, CALENDAR, MISSED, SETTINGS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartAlarmRoot(viewModel: SmartAlarmViewModel) {
    val view = LocalView.current
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val missedAlarms by viewModel.missedAlarms.collectAsStateWithLifecycle()
    val waterLogs by viewModel.waterLogsToday.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.ALARMS) }
    var subScreen by remember { mutableStateOf(SubScreen.NONE) }
    var activeFilter by remember { mutableStateOf(AlarmFilter.ALL) }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }

    var showEditor by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var editorInitialCategory by remember { mutableStateOf("personal") }
    var editorInitialDate by remember { mutableStateOf<LocalDate?>(null) }

    val unreadMissed = missedAlarms.count { !it.acknowledged }

    fun openNewAlarm(categoryId: String? = null, date: LocalDate? = null) {
        editingAlarm = null
        editorInitialCategory = categoryId ?: selectedCategoryId ?: "personal"
        editorInitialDate = date
        showEditor = true
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (subScreen == SubScreen.NONE) {
                TopAppBar(
                    title = {
                        Text(
                            text = when (currentTab) {
                                MainTab.ALARMS -> "SmartAlarm"
                                MainTab.EVENTS -> "Events"
                                MainTab.WATER -> "Drink Water"
                                MainTab.TIMER -> "Timer & Stopwatch"
                                MainTab.TASKS -> "Tasks"
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    actions = {
                        IconButton(onClick = {
                            HapticsHelper.click(view, settings.hapticsEnabled)
                            subScreen = SubScreen.CALENDAR
                        }) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = "Calendar")
                        }
                        IconButton(onClick = {
                            HapticsHelper.click(view, settings.hapticsEnabled)
                            subScreen = SubScreen.MISSED
                        }) {
                            BadgedBox(
                                badge = {
                                    if (unreadMissed > 0) {
                                        Badge { Text(unreadMissed.toString()) }
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = "Missed alarms")
                            }
                        }
                        IconButton(onClick = {
                            HapticsHelper.click(view, settings.hapticsEnabled)
                            subScreen = SubScreen.SETTINGS
                        }) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (subScreen == SubScreen.NONE) {
                NavigationBar {
                    MainTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                HapticsHelper.tick(view, settings.hapticsEnabled)
                                currentTab = tab
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, maxLines = 1) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (subScreen == SubScreen.NONE && (currentTab == MainTab.ALARMS || currentTab == MainTab.EVENTS)) {
                FloatingActionButton(
                    onClick = {
                        HapticsHelper.confirm(view, settings.hapticsEnabled)
                        openNewAlarm(categoryId = selectedCategoryId)
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create new alarm")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (subScreen) {
                SubScreen.CALENDAR -> CalendarScreen(
                    alarms = alarms,
                    categories = categories,
                    hapticsEnabled = settings.hapticsEnabled,
                    onBack = { subScreen = SubScreen.NONE },
                    onAddAlarmOnDate = { date -> openNewAlarm(selectedCategoryId, date) },
                    onEditAlarm = { alarm ->
                        editingAlarm = alarm
                        editorInitialCategory = alarm.categoryId
                        editorInitialDate = null
                        showEditor = true
                    }
                )

                SubScreen.MISSED -> MissedAlarmsScreen(
                    missedAlarms = missedAlarms,
                    hapticsEnabled = settings.hapticsEnabled,
                    onBack = { subScreen = SubScreen.NONE },
                    onAcknowledgeAll = { viewModel.acknowledgeAllMissed() },
                    onClearAll = { viewModel.clearAllMissed() }
                )

                SubScreen.SETTINGS -> SettingsScreen(
                    settings = settings,
                    categories = categories,
                    onBack = { subScreen = SubScreen.NONE },
                    onAutoEnableOneTimeChange = { viewModel.setAutoEnableOneTime(it) },
                    onThemeModeChange = { viewModel.setThemeMode(it) },
                    onThemePaletteChange = { viewModel.setThemePalette(it) },
                    onHapticsChange = { viewModel.setHapticsEnabled(it) },
                    onCategoryVolumeChange = { catId, vol -> viewModel.updateCategoryVolume(catId, vol) },
                    onBuildBackupJson = { viewModel.buildBackupJson() },
                    onImportBackupJson = { json, replace ->
                        viewModel.importBackupJson(json, replace) {}
                    }
                )

                SubScreen.NONE -> when (currentTab) {
                    MainTab.ALARMS -> AlarmsScreen(
                        alarms = alarms,
                        categories = categories,
                        missedAlarms = missedAlarms,
                        activeFilter = activeFilter,
                        selectedCategoryId = selectedCategoryId,
                        hapticsEnabled = settings.hapticsEnabled,
                        onFilterChange = { activeFilter = it },
                        onCategorySelected = { selectedCategoryId = it },
                        onOpenMissed = { subScreen = SubScreen.MISSED },
                        onEditAlarm = { alarm ->
                            editingAlarm = alarm
                            editorInitialCategory = alarm.categoryId
                            editorInitialDate = null
                            showEditor = true
                        },
                        onToggleAlarm = { alarm, enabled -> viewModel.toggleAlarm(alarm, enabled) },
                        onSkipNext = { alarm -> viewModel.toggleSkipNext(alarm) },
                        onDeleteAlarm = { alarm -> viewModel.deleteAlarm(alarm) }
                    )

                    MainTab.EVENTS -> EventsScreen(
                        alarms = alarms,
                        categories = categories,
                        hapticsEnabled = settings.hapticsEnabled,
                        onToggleCategoryInEvents = { catId, show ->
                            viewModel.updateCategoryEventVisibility(catId, show)
                        },
                        onAddAlarmForCategory = { catId -> openNewAlarm(categoryId = catId) },
                        onEditAlarm = { alarm ->
                            editingAlarm = alarm
                            editorInitialCategory = alarm.categoryId
                            editorInitialDate = null
                            showEditor = true
                        },
                        onToggleAlarm = { alarm, enabled -> viewModel.toggleAlarm(alarm, enabled) }
                    )

                    MainTab.WATER -> WaterScreen(
                        logs = waterLogs,
                        dailyGoalMl = settings.waterDailyGoalMl,
                        cupSizeMl = settings.waterCupSizeMl,
                        hapticsEnabled = settings.hapticsEnabled,
                        onLogWater = { viewModel.logWater(it) },
                        onDeleteLog = { viewModel.deleteWaterLog(it) }
                    )

                    MainTab.TIMER -> TimerStopwatchScreen(hapticsEnabled = settings.hapticsEnabled)

                    MainTab.TASKS -> TasksScreen(
                        tasks = tasks,
                        hapticsEnabled = settings.hapticsEnabled,
                        onAddTask = { viewModel.addTask(it, "personal") },
                        onToggleTask = { viewModel.toggleTask(it) },
                        onDeleteTask = { viewModel.deleteTask(it) }
                    )
                }
            }
        }
    }

    if (showEditor) {
        AlarmEditorSheet(
            existingAlarm = editingAlarm,
            initialCategoryId = editorInitialCategory,
            initialDate = editorInitialDate,
            categories = categories,
            autoEnableOneTime = settings.autoEnableOneTimeAlarm,
            hapticsEnabled = settings.hapticsEnabled,
            onDismiss = { showEditor = false },
            onSave = { alarm, isNew -> viewModel.saveAlarm(alarm, isNew) },
            onTestRing = { alarm -> viewModel.testRingAlarm(alarm) }
        )
    }
}
