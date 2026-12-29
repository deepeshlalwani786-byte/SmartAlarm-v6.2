package com.smartalarm.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.smartalarm.app.SmartAlarmApp
import com.smartalarm.app.data.model.MissedAlarmEntity
import com.smartalarm.app.data.model.RepeatType
import com.smartalarm.app.util.AlarmTimeCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as SmartAlarmApp

        when (intent.action) {
            ACTION_TRIGGER_ALARM -> {
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
                val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Alarm"
                val categoryId = intent.getStringExtra(AlarmScheduler.EXTRA_CATEGORY_ID) ?: "personal"
                val categoryName = intent.getStringExtra(AlarmScheduler.EXTRA_CATEGORY_NAME) ?: "Personal"
                val volume = intent.getIntExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, 80)
                val snoozeMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10)
                val voice = intent.getBooleanExtra(AlarmScheduler.EXTRA_VOICE, false)
                val vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true)
                val photoUri = intent.getStringExtra(AlarmScheduler.EXTRA_PHOTO_URI)

                val serviceIntent = Intent(context, AlarmPlaybackService::class.java).apply {
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_TITLE, title)
                    putExtra(AlarmScheduler.EXTRA_CATEGORY_ID, categoryId)
                    putExtra(AlarmScheduler.EXTRA_CATEGORY_NAME, categoryName)
                    putExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, volume)
                    putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                    putExtra(AlarmScheduler.EXTRA_VOICE, voice)
                    putExtra(AlarmScheduler.EXTRA_VIBRATE, vibrate)
                    putExtra(AlarmScheduler.EXTRA_PHOTO_URI, photoUri)
                }
                ContextCompat.startForegroundService(context, serviceIntent)

                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val alarm = app.database.dao().getAlarmById(alarmId)
                        if (alarm != null) {
                            val repeat = RepeatType.fromName(alarm.repeatType)
                            if (repeat == RepeatType.ONCE) {
                                app.database.dao().updateAlarm(
                                    alarm.copy(isEnabled = false, isSkippedNext = false)
                                )
                            } else {
                                val cleared = alarm.copy(isSkippedNext = false)
                                val nextMillis = AlarmTimeCalculator.computeNextTriggerMillis(
                                    cleared,
                                    System.currentTimeMillis() + 65_000L
                                )
                                val category = app.database.dao().getCategoryById(alarm.categoryId)
                                val effVolume = alarm.volumePercent ?: category?.defaultVolumePercent ?: 80
                                app.database.dao().updateAlarm(
                                    cleared.copy(nextTriggerMillis = nextMillis)
                                )
                                AlarmScheduler.schedule(
                                    context,
                                    cleared,
                                    nextMillis,
                                    category?.name ?: "Personal",
                                    effVolume
                                )
                            }
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_SNOOZE_ALARM -> {
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
                val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Alarm"
                val categoryId = intent.getStringExtra(AlarmScheduler.EXTRA_CATEGORY_ID) ?: "personal"
                val categoryName = intent.getStringExtra(AlarmScheduler.EXTRA_CATEGORY_NAME) ?: "Personal"
                val volume = intent.getIntExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, 80)
                val snoozeMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10)
                val voice = intent.getBooleanExtra(AlarmScheduler.EXTRA_VOICE, false)
                val vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true)
                val photoUri = intent.getStringExtra(AlarmScheduler.EXTRA_PHOTO_URI)

                AlarmScheduler.scheduleSnooze(
                    context = context,
                    alarmId = alarmId,
                    title = title,
                    categoryId = categoryId,
                    categoryName = categoryName,
                    volumePercent = volume,
                    snoozeMinutes = snoozeMinutes,
                    voice = voice,
                    vibrate = vibrate,
                    photoUri = photoUri
                )
                stopRingingService(context)
                pendingResult.finish()
            }

            ACTION_DISMISS_ALARM -> {
                stopRingingService(context)
                pendingResult.finish()
            }

            ACTION_LOG_MISSED -> {
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
                val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Alarm"
                val categoryId = intent.getStringExtra(AlarmScheduler.EXTRA_CATEGORY_ID) ?: "personal"
                stopRingingService(context)
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        app.database.dao().insertMissedAlarm(
                            MissedAlarmEntity(
                                alarmId = alarmId,
                                title = title,
                                categoryId = categoryId,
                                scheduledTimeMillis = System.currentTimeMillis()
                            )
                        )
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            else -> pendingResult.finish()
        }
    }

    private fun stopRingingService(context: Context) {
        val stopIntent = Intent(context, AlarmPlaybackService::class.java).apply {
            action = AlarmPlaybackService.ACTION_STOP
        }
        context.startService(stopIntent)
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.smartalarm.app.ACTION_TRIGGER_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.smartalarm.app.ACTION_SNOOZE_ALARM"
        const val ACTION_DISMISS_ALARM = "com.smartalarm.app.ACTION_DISMISS_ALARM"
        const val ACTION_LOG_MISSED = "com.smartalarm.app.ACTION_LOG_MISSED"
    }
}
