package com.smartalarm.app.alarm

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartalarm.app.SmartAlarmApp
import com.smartalarm.app.data.model.ThemeMode
import com.smartalarm.app.data.model.ThemePalette
import com.smartalarm.app.ui.components.rememberUriBitmap
import com.smartalarm.app.ui.theme.SmartAlarmTheme
import com.smartalarm.app.ui.theme.TabularStyle
import com.smartalarm.app.util.HapticsHelper
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class AlarmRingingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        configureLockScreenWindow()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Alarm"
        val categoryId = intent.getStringExtra(AlarmScheduler.EXTRA_CATEGORY_ID) ?: "personal"
        val categoryName = intent.getStringExtra(AlarmScheduler.EXTRA_CATEGORY_NAME) ?: "Personal"
        val volumePercent = intent.getIntExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, 80)
        val snoozeMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10)
        val voice = intent.getBooleanExtra(AlarmScheduler.EXTRA_VOICE, false)
        val vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true)
        val photoUri = intent.getStringExtra(AlarmScheduler.EXTRA_PHOTO_URI)

        val app = application as SmartAlarmApp

        setContent {
            var hapticsEnabled by remember { mutableStateOf(true) }
            var themePalette by remember { mutableStateOf(ThemePalette.OCEAN_INDIGO) }

            LaunchedEffect(Unit) {
                val settings = app.preferences.current()
                hapticsEnabled = settings.hapticsEnabled
                themePalette = settings.themePalette
            }

            SmartAlarmTheme(
                themeMode = ThemeMode.DARK,
                palette = themePalette
            ) {
                RingingScreenHalfPhoto(
                    title = title,
                    categoryName = categoryName,
                    volumePercent = volumePercent,
                    snoozeMinutes = snoozeMinutes,
                    voiceAnnouncement = voice,
                    photoUri = photoUri,
                    hapticsEnabled = hapticsEnabled,
                    onSnooze = {
                        AlarmScheduler.scheduleSnooze(
                            context = this,
                            alarmId = alarmId,
                            title = title,
                            categoryId = categoryId,
                            categoryName = categoryName,
                            volumePercent = volumePercent,
                            snoozeMinutes = snoozeMinutes,
                            voice = voice,
                            vibrate = vibrate,
                            photoUri = photoUri
                        )
                        stopServiceAndFinish()
                    },
                    onDismiss = {
                        stopServiceAndFinish()
                    }
                )
            }
        }
    }

    private fun configureLockScreenWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )
    }

    private fun stopServiceAndFinish() {
        val stopIntent = Intent(this, AlarmPlaybackService::class.java).apply {
            action = AlarmPlaybackService.ACTION_STOP
        }
        startService(stopIntent)
        finishAndRemoveTask()
    }
}

@Composable
private fun RingingScreenHalfPhoto(
    title: String,
    categoryName: String,
    volumePercent: Int,
    snoozeMinutes: Int,
    voiceAnnouncement: Boolean,
    photoUri: String?,
    hapticsEnabled: Boolean,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalTime.now()
            delay(1000L)
        }
    }

    val timeStr = remember(currentTime) {
        currentTime.format(DateTimeFormatter.ofPattern("h:mm", Locale.getDefault()))
    }
    val amPmStr = remember(currentTime) {
        currentTime.format(DateTimeFormatter.ofPattern("a", Locale.getDefault())).uppercase(Locale.getDefault())
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ring")
    val bellRotation by infiniteTransition.animateFloat(
        initialValue = -16f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(220, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bellRotation"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    val photoBitmap = rememberUriBitmap(photoUri)
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1020))
    ) {
        // TOP HALF (50%): Ringing Animation + Live Tabular Clock + Alarm Details
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF0E152B), primary.copy(alpha = 0.30f), Color(0xFF0B1020))
                    )
                )
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(116.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .scale(pulseScale)
                            .alpha(pulseAlpha)
                            .background(primary.copy(alpha = 0.5f), CircleShape)
                    )
                    Surface(
                        shape = CircleShape,
                        color = primary.copy(alpha = 0.22f),
                        modifier = Modifier.size(84.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Alarm ringing",
                                tint = Color.White,
                                modifier = Modifier
                                    .size(44.dp)
                                    .rotate(bellRotation)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeStr,
                        style = TabularStyle.copy(
                            fontSize = 62.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Text(
                        text = " $amPmStr",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.78f)
                        ),
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        lineHeight = 29.sp
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 3
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = categoryName,
                        style = MaterialTheme.typography.labelLarge.copy(color = Color.White.copy(alpha = 0.85f))
                    )
                    Text(
                        text = "·",
                        color = Color.White.copy(alpha = 0.45f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = " $volumePercent%" + if (voiceAnnouncement) " · Voice" else "",
                            style = TabularStyle.copy(
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        )
                    }
                }
            }
        }

        // BOTTOM HALF (50%): Photo (if attached) + Frosted Control Dock (Snooze & Dismiss)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF19223B), Color(0xFF0D1323))
                    )
                )
        ) {
            if (photoBitmap != null) {
                Image(
                    bitmap = photoBitmap,
                    contentDescription = "Alarm photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.12f),
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = 0.28f), Color(0xFF0D1323))
                            )
                        )
                )
            }

            // Frosted High-Contrast Control Dock (operates directly on lock screen)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xCC0D1323),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 28.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (photoBitmap != null) "Tap below to stop or snooze (works on lock screen)"
                        else "Snooze or dismiss directly from your lock screen",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.78f)
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                HapticsHelper.click(view, hapticsEnabled)
                                onSnooze()
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                Color.White.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Snooze,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "  Snooze ${snoozeMinutes}m",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = {
                                HapticsHelper.confirm(view, hapticsEnabled)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AlarmOff,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "  Dismiss",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
