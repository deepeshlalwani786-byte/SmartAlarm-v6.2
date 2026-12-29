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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartalarm.app.data.model.TaskEntity
import com.smartalarm.app.data.model.WaterLogEntity
import com.smartalarm.app.ui.theme.TabularStyle
import com.smartalarm.app.util.HapticsHelper
import kotlinx.coroutines.delay

@Composable
fun WaterScreen(
    logs: List<WaterLogEntity>,
    dailyGoalMl: Int,
    cupSizeMl: Int,
    hapticsEnabled: Boolean,
    onLogWater: (Int) -> Unit,
    onDeleteLog: (WaterLogEntity) -> Unit
) {
    val view = LocalView.current
    val totalMl = remember(logs) { logs.sumOf { it.amountMl } }
    val progress = (totalMl.toFloat() / dailyGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Today's Hydration",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$totalMl / $dailyGoalMl ml",
                        style = TabularStyle.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                HapticsHelper.confirm(view, hapticsEnabled)
                                onLogWater(cupSizeMl)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+${cupSizeMl} ml")
                        }
                        OutlinedButton(
                            onClick = {
                                HapticsHelper.click(view, hapticsEnabled)
                                onLogWater(500)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+500 ml")
                        }
                    }
                }
            }
        }

        items(logs, key = { it.id }) { log ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${log.amountMl} ml",
                        style = TabularStyle.copy(fontWeight = FontWeight.SemiBold)
                    )
                    IconButton(onClick = {
                        HapticsHelper.click(view, hapticsEnabled)
                        onDeleteLog(log)
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove water log")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerStopwatchScreen(hapticsEnabled: Boolean) {
    val view = LocalView.current
    var mode by remember { mutableIntStateOf(0) } // 0=Timer, 1=Stopwatch

    // Timer state
    var timerTotalSec by remember { mutableIntStateOf(300) }
    var timerRemainingSec by remember { mutableIntStateOf(300) }
    var timerRunning by remember { mutableStateOf(false) }

    // Stopwatch state
    var swElapsedMs by remember { mutableLongStateOf(0L) }
    var swRunning by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerRemainingSec > 0) {
            delay(1000L)
            timerRemainingSec -= 1
            if (timerRemainingSec == 0) timerRunning = false
        }
    }

    LaunchedEffect(swRunning) {
        while (swRunning) {
            delay(100L)
            swElapsedMs += 100L
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = mode == 0,
                onClick = {
                    HapticsHelper.click(view, hapticsEnabled)
                    mode = 0
                },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                label = { Text("Timer") }
            )
            SegmentedButton(
                selected = mode == 1,
                onClick = {
                    HapticsHelper.click(view, hapticsEnabled)
                    mode = 1
                },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                label = { Text("Stopwatch") }
            )
        }

        if (mode == 0) {
            val mins = timerRemainingSec / 60
            val secs = timerRemainingSec % 60
            Text(
                text = "%02d:%02d".format(mins, secs),
                style = TabularStyle.copy(fontSize = 64.sp, fontWeight = FontWeight.Bold)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(60, 300, 600, 900).forEach { preset ->
                    OutlinedButton(onClick = {
                        HapticsHelper.tick(view, hapticsEnabled)
                        timerRunning = false
                        timerTotalSec = preset
                        timerRemainingSec = preset
                    }) {
                        Text("${preset / 60}m")
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = {
                    HapticsHelper.confirm(view, hapticsEnabled)
                    if (timerRemainingSec == 0) timerRemainingSec = timerTotalSec
                    timerRunning = !timerRunning
                }) {
                    Icon(
                        if (timerRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Text(if (timerRunning) " Pause" else " Start")
                }
                OutlinedButton(onClick = {
                    HapticsHelper.click(view, hapticsEnabled)
                    timerRunning = false
                    timerRemainingSec = timerTotalSec
                }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Text(" Reset")
                }
            }
        } else {
            val totalSec = swElapsedMs / 1000
            val mins = totalSec / 60
            val secs = totalSec % 60
            val tenths = (swElapsedMs % 1000) / 100
            Text(
                text = "%02d:%02d.%d".format(mins, secs, tenths),
                style = TabularStyle.copy(fontSize = 58.sp, fontWeight = FontWeight.Bold)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = {
                    HapticsHelper.confirm(view, hapticsEnabled)
                    swRunning = !swRunning
                }) {
                    Icon(
                        if (swRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Text(if (swRunning) " Pause" else " Start")
                }
                OutlinedButton(onClick = {
                    HapticsHelper.click(view, hapticsEnabled)
                    swRunning = false
                    swElapsedMs = 0L
                }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Text(" Reset")
                }
            }
        }
    }
}

@Composable
fun TasksScreen(
    tasks: List<TaskEntity>,
    hapticsEnabled: Boolean,
    onAddTask: (String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit
) {
    val view = LocalView.current
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Add a task or reminder") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    if (draft.isNotBlank()) {
                        HapticsHelper.confirm(view, hapticsEnabled)
                        onAddTask(draft)
                        draft = ""
                    }
                },
                modifier = Modifier.height(54.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add task")
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            items(tasks, key = { it.id }) { task ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.isCompleted,
                            onCheckedChange = {
                                HapticsHelper.tick(view, hapticsEnabled)
                                onToggleTask(task)
                            }
                        )
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            HapticsHelper.click(view, hapticsEnabled)
                            onDeleteTask(task)
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task")
                        }
                    }
                }
            }
        }
    }
}
