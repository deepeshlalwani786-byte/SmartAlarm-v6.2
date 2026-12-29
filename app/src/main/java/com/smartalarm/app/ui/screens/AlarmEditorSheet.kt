package com.smartalarm.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartalarm.app.data.model.AlarmEntity
import com.smartalarm.app.data.model.CategoryEntity
import com.smartalarm.app.data.model.RepeatType
import com.smartalarm.app.ui.components.VolumeSliderRow
import com.smartalarm.app.ui.components.rememberUriBitmap
import com.smartalarm.app.ui.theme.TabularStyle
import com.smartalarm.app.util.AlarmTimeCalculator
import com.smartalarm.app.util.HapticsHelper
import java.time.DayOfWeek
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorSheet(
    existingAlarm: AlarmEntity?,
    initialCategoryId: String,
    initialDate: LocalDate?,
    categories: List<CategoryEntity>,
    autoEnableOneTime: Boolean,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity, Boolean) -> Unit,
    onTestRing: (AlarmEntity) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isNew = existingAlarm == null

    val initialHour24 = existingAlarm?.hour ?: 7
    var isPm by remember { mutableStateOf(initialHour24 >= 12) }
    var hour12 by remember {
        mutableIntStateOf(
            when (val h = initialHour24 % 12) {
                0 -> 12
                else -> h
            }
        )
    }
    var minute by remember { mutableIntStateOf(existingAlarm?.minute ?: 0) }
    var title by remember { mutableStateOf(existingAlarm?.title ?: "") }
    var notes by remember { mutableStateOf(existingAlarm?.notes ?: "") }
    var selectedCategoryId by remember {
        mutableStateOf(existingAlarm?.categoryId ?: initialCategoryId.ifBlank { "personal" })
    }
    var repeatType by remember {
        mutableStateOf(RepeatType.fromName(existingAlarm?.repeatType))
    }
    var customDays by remember {
        mutableStateOf(AlarmTimeCalculator.parseCustomDays(existingAlarm?.customDaysCsv ?: ""))
    }
    var snoozeMinutes by remember { mutableIntStateOf(existingAlarm?.snoozeMinutes ?: 10) }
    var voiceAnnouncement by remember { mutableStateOf(existingAlarm?.voiceAnnouncement ?: false) }
    var vibrate by remember { mutableStateOf(existingAlarm?.vibrate ?: true) }
    var photoUri by remember { mutableStateOf(existingAlarm?.photoUri) }
    var isEnabled by remember {
        mutableStateOf(
            existingAlarm?.isEnabled ?: if (repeatType == RepeatType.ONCE) autoEnableOneTime else true
        )
    }

    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
        ?: categories.first()

    var useCustomVolume by remember { mutableStateOf(existingAlarm?.volumePercent != null) }
    var customVolume by remember {
        mutableIntStateOf(existingAlarm?.volumePercent ?: selectedCategory.defaultVolumePercent)
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            photoUri = uri.toString()
        }
    }

    val hour24 = remember(hour12, isPm) {
        when {
            !isPm && hour12 == 12 -> 0
            !isPm -> hour12
            isPm && hour12 == 12 -> 12
            else -> hour12 + 12
        }
    }

    val previewBitmap = rememberUriBitmap(photoUri)

    fun buildAlarmDraft(): AlarmEntity = AlarmEntity(
        id = existingAlarm?.id ?: 0L,
        title = title.trim().ifBlank { selectedCategory.name },
        hour = hour24,
        minute = minute,
        categoryId = selectedCategoryId,
        repeatType = repeatType.name,
        customDaysCsv = AlarmTimeCalculator.formatCustomDaysCsv(customDays),
        scheduledDateEpochDay = existingAlarm?.scheduledDateEpochDay ?: initialDate?.toEpochDay(),
        isEnabled = isEnabled,
        isSkippedNext = existingAlarm?.isSkippedNext ?: false,
        snoozeMinutes = snoozeMinutes,
        voiceAnnouncement = voiceAnnouncement,
        vibrate = vibrate,
        volumePercent = if (useCustomVolume) customVolume else null,
        photoUri = photoUri,
        notes = notes.trim()
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isNew) "New Alarm" else "Edit Alarm",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    TextButton(onClick = {
                        HapticsHelper.click(view, hapticsEnabled)
                        onTestRing(buildAlarmDraft())
                    }) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Preview Ring")
                    }
                }
            }

            // Hero Time Picker Card (- / + steppers + full-width AM | PM switch)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StepperColumn(
                                value = hour12.toString().padStart(2, '0'),
                                label = "Hour",
                                onMinus = {
                                    HapticsHelper.tick(view, hapticsEnabled)
                                    hour12 = if (hour12 <= 1) 12 else hour12 - 1
                                },
                                onPlus = {
                                    HapticsHelper.tick(view, hapticsEnabled)
                                    hour12 = if (hour12 >= 12) 1 else hour12 + 1
                                }
                            )
                            Text(
                                text = ":",
                                style = TabularStyle.copy(fontSize = 44.sp, fontWeight = FontWeight.Bold)
                            )
                            StepperColumn(
                                value = minute.toString().padStart(2, '0'),
                                label = "Minute",
                                onMinus = {
                                    HapticsHelper.tick(view, hapticsEnabled)
                                    minute = if (minute <= 0) 59 else minute - 1
                                },
                                onPlus = {
                                    HapticsHelper.tick(view, hapticsEnabled)
                                    minute = if (minute >= 59) 0 else minute + 1
                                }
                            )
                        }

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = !isPm,
                                onClick = {
                                    HapticsHelper.tick(view, hapticsEnabled)
                                    isPm = false
                                },
                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                                label = { Text("AM") }
                            )
                            SegmentedButton(
                                selected = isPm,
                                onClick = {
                                    HapticsHelper.tick(view, hapticsEnabled)
                                    isPm = true
                                },
                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                                label = { Text("PM") }
                            )
                        }
                    }
                }
            }

            // Title & Auto-selected Category
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Alarm name (supports 2–3 lines)") },
                    placeholder = { Text("e.g., Dr appointment for Mom") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Category (auto-selected from active view)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = {
                                    HapticsHelper.click(view, hapticsEnabled)
                                    selectedCategoryId = cat.id
                                    if (!useCustomVolume) {
                                        customVolume = cat.defaultVolumePercent
                                    }
                                },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }
            }

            // Schedule Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Schedule",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(RepeatType.entries) { item ->
                                FilterChip(
                                    selected = repeatType == item,
                                    onClick = {
                                        HapticsHelper.click(view, hapticsEnabled)
                                        repeatType = item
                                    },
                                    label = { Text(item.label) }
                                )
                            }
                        }

                        if (repeatType == RepeatType.CUSTOM) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                DayOfWeek.entries.forEach { day ->
                                    val selected = day in customDays
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            HapticsHelper.tick(view, hapticsEnabled)
                                            customDays = if (selected) customDays - day else customDays + day
                                        },
                                        label = { Text(day.name.take(1)) }
                                    )
                                }
                            }
                        }

                        if (repeatType == RepeatType.ONCE && isNew) {
                            Text(
                                text = if (autoEnableOneTime)
                                    "One-time alarm auto-enable is ON in Settings."
                                else
                                    "One-time alarm will save paused unless enabled in Settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Sound, Volume & Voice Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Alarm Volume",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            TextButton(onClick = {
                                HapticsHelper.tick(view, hapticsEnabled)
                                useCustomVolume = false
                                customVolume = selectedCategory.defaultVolumePercent
                            }) {
                                Text(
                                    if (useCustomVolume) "Reset to ${selectedCategory.name} (${selectedCategory.defaultVolumePercent}%)"
                                    else "Using ${selectedCategory.name} default"
                                )
                            }
                        }

                        VolumeSliderRow(
                            label = if (useCustomVolume) "Custom alarm volume" else "${selectedCategory.name} category volume",
                            volumePercent = if (useCustomVolume) customVolume else selectedCategory.defaultVolumePercent,
                            accentColor = Color(selectedCategory.colorHex),
                            hapticsEnabled = hapticsEnabled,
                            onVolumeChange = {
                                useCustomVolume = true
                                customVolume = it
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Voice announcement")
                            Switch(
                                checked = voiceAnnouncement,
                                onCheckedChange = {
                                    HapticsHelper.tick(view, hapticsEnabled)
                                    voiceAnnouncement = it
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Vibrate while ringing")
                            Switch(
                                checked = vibrate,
                                onCheckedChange = {
                                    HapticsHelper.tick(view, hapticsEnabled)
                                    vibrate = it
                                }
                            )
                        }
                    }
                }
            }

            // Snooze & Bottom-Half Ringing Photo Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Snooze & Ringing Photo",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 20).forEach { mins ->
                                FilterChip(
                                    selected = snoozeMinutes == mins,
                                    onClick = {
                                        HapticsHelper.tick(view, hapticsEnabled)
                                        snoozeMinutes = mins
                                    },
                                    label = { Text("${mins}m") }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    HapticsHelper.click(view, hapticsEnabled)
                                    imagePicker.launch(arrayOf("image/*"))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(if (photoUri == null) " Attach bottom-half photo" else " Change photo")
                            }
                            if (photoUri != null) {
                                IconButton(onClick = {
                                    HapticsHelper.click(view, hapticsEnabled)
                                    photoUri = null
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove photo")
                                }
                            }
                        }

                        if (previewBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            ) {
                                Image(
                                    bitmap = previewBitmap,
                                    contentDescription = "Ringing photo preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(110.dp)
                                )
                                Text(
                                    text = "Shown in bottom half while ringing",
                                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .background(Color.Black.copy(alpha = 0.6f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Save Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            HapticsHelper.confirm(view, hapticsEnabled)
                            onSave(buildAlarmDraft(), isNew)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Text(if (isNew) "Save Alarm" else "Update")
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperColumn(
    value: String,
    label: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onPlus) {
            Icon(Icons.Rounded.Add, contentDescription = "Increase $label")
        }
        Text(
            text = value,
            style = TabularStyle.copy(fontSize = 44.sp, fontWeight = FontWeight.Bold)
        )
        IconButton(onClick = onMinus) {
            Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label")
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
