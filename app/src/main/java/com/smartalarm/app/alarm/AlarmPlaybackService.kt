package com.smartalarm.app.alarm

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import com.smartalarm.app.R
import com.smartalarm.app.SmartAlarmApp
import java.util.Locale

class AlarmPlaybackService : Service(), TextToSpeech.OnInitListener {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var tts: TextToSpeech? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var pendingVoiceTitle: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopPlaybackAndSelf()
                return START_NOT_STICKY
            }
            else -> {
                val alarmId = intent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
                val title = intent?.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Alarm"
                val categoryId = intent?.getStringExtra(AlarmScheduler.EXTRA_CATEGORY_ID) ?: "personal"
                val categoryName = intent?.getStringExtra(AlarmScheduler.EXTRA_CATEGORY_NAME) ?: "Personal"
                val volumePercent = intent?.getIntExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, 80) ?: 80
                val snoozeMinutes = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10) ?: 10
                val voice = intent?.getBooleanExtra(AlarmScheduler.EXTRA_VOICE, false) ?: false
                val shouldVibrate = intent?.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true) ?: true
                val photoUri = intent?.getStringExtra(AlarmScheduler.EXTRA_PHOTO_URI)

                acquireWakeLock()

                val fullScreenIntent = Intent(this, AlarmRingingActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_TITLE, title)
                    putExtra(AlarmScheduler.EXTRA_CATEGORY_ID, categoryId)
                    putExtra(AlarmScheduler.EXTRA_CATEGORY_NAME, categoryName)
                    putExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, volumePercent)
                    putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                    putExtra(AlarmScheduler.EXTRA_VOICE, voice)
                    putExtra(AlarmScheduler.EXTRA_VIBRATE, shouldVibrate)
                    putExtra(AlarmScheduler.EXTRA_PHOTO_URI, photoUri)
                }

                val notification = buildRingingNotification(
                    alarmId = alarmId,
                    title = title,
                    categoryId = categoryId,
                    categoryName = categoryName,
                    volumePercent = volumePercent,
                    snoozeMinutes = snoozeMinutes,
                    voice = voice,
                    shouldVibrate = shouldVibrate,
                    photoUri = photoUri,
                    fullScreenIntent = fullScreenIntent
                )

                startForeground(NOTIFICATION_ID, notification)

                startRingtone(volumePercent)
                if (shouldVibrate) startVibration()
                if (voice) {
                    pendingVoiceTitle = title
                    tts = TextToSpeech(this, this)
                }

                try {
                    startActivity(fullScreenIntent)
                } catch (_: Exception) {
                    // Notification fullScreenIntent still wakes the lock screen
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun buildRingingNotification(
        alarmId: Long,
        title: String,
        categoryId: String,
        categoryName: String,
        volumePercent: Int,
        snoozeMinutes: Int,
        voice: Boolean,
        shouldVibrate: Boolean,
        photoUri: String?,
        fullScreenIntent: Intent
    ): Notification {
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            (alarmId.toInt() + 10_000),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_SNOOZE_ALARM
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_TITLE, title)
            putExtra(AlarmScheduler.EXTRA_CATEGORY_ID, categoryId)
            putExtra(AlarmScheduler.EXTRA_CATEGORY_NAME, categoryName)
            putExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, volumePercent)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(AlarmScheduler.EXTRA_VOICE, voice)
            putExtra(AlarmScheduler.EXTRA_VIBRATE, shouldVibrate)
            putExtra(AlarmScheduler.EXTRA_PHOTO_URI, photoUri)
        }
        val snoozePi = PendingIntent.getBroadcast(
            this,
            (alarmId.toInt() + 20_000),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_DISMISS_ALARM
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        }
        val dismissPi = PendingIntent.getBroadcast(
            this,
            (alarmId.toInt() + 30_000),
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, SmartAlarmApp.CHANNEL_ALARMS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText("$categoryName · ${getString(R.string.ringing_label)}")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(
                android.R.drawable.ic_popup_reminder,
                "${getString(R.string.action_snooze)} ${snoozeMinutes}m",
                snoozePi
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.action_dismiss),
                dismissPi
            )
            .build()
    }

    private fun startRingtone(volumePercent: Int) {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: return
            val clampedVolume = (volumePercent.coerceIn(0, 100) / 100f)

            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(applicationContext, uri)
                isLooping = true
                setVolume(clampedVolume, clampedVolume)
                prepare()
                start()
            }
        } catch (_: Exception) {
            // Device may restrict ringtone URI in headless/emulator builds
        }
    }

    private fun startVibration() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        val pattern = longArrayOf(0L, 600L, 400L, 600L, 800L)
        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.getDefault()
            pendingVoiceTitle?.let { title ->
                tts?.speak("Alarm: $title", TextToSpeech.QUEUE_FLUSH, null, "smartalarm_tts")
            }
        }
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "SmartAlarm:RingingWakeLock"
        ).apply {
            acquire(5 * 60_000L)
        }
    }

    private fun stopPlaybackAndSelf() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        mediaPlayer?.release()
        mediaPlayer = null

        vibrator?.cancel()
        vibrator = null

        tts?.stop()
        tts?.shutdown()
        tts = null

        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null

        val nm = getSystemService(NotificationManager::class.java)
        nm?.cancel(NOTIFICATION_ID)

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        mediaPlayer?.release()
        mediaPlayer = null
        vibrator?.cancel()
        tts?.shutdown()
        wakeLock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.smartalarm.app.ACTION_STOP_ALARM_SERVICE"
        const val NOTIFICATION_ID = 4201
    }
}
