package com.smartalarm.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.smartalarm.app.MainActivity
import com.smartalarm.app.data.model.AlarmEntity

object AlarmScheduler {

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_TITLE = "extra_alarm_title"
    const val EXTRA_CATEGORY_ID = "extra_category_id"
    const val EXTRA_CATEGORY_NAME = "extra_category_name"
    const val EXTRA_VOLUME_PERCENT = "extra_volume_percent"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    const val EXTRA_VOICE = "extra_voice"
    const val EXTRA_VIBRATE = "extra_vibrate"
    const val EXTRA_PHOTO_URI = "extra_photo_uri"

    fun schedule(
        context: Context,
        alarm: AlarmEntity,
        triggerAtMillis: Long,
        categoryName: String,
        effectiveVolumePercent: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildTriggerPendingIntent(
            context = context,
            alarm = alarm,
            categoryName = categoryName,
            effectiveVolumePercent = effectiveVolumePercent
        )

        val showIntent = PendingIntent.getActivity(
            context,
            alarm.id.toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        if (canExact) {
            val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
            alarmManager.setAlarmClock(info, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun scheduleSnooze(
        context: Context,
        alarmId: Long,
        title: String,
        categoryId: String,
        categoryName: String,
        volumePercent: Int,
        snoozeMinutes: Int,
        voice: Boolean,
        vibrate: Boolean,
        photoUri: String?
    ) {
        val triggerAt = System.currentTimeMillis() + snoozeMinutes * 60_000L
        val temp = AlarmEntity(
            id = alarmId,
            title = title,
            hour = 0,
            minute = 0,
            categoryId = categoryId,
            snoozeMinutes = snoozeMinutes,
            voiceAnnouncement = voice,
            vibrate = vibrate,
            volumePercent = volumePercent,
            photoUri = photoUri
        )
        schedule(context, temp, triggerAt, categoryName, volumePercent)
    }

    fun cancel(context: Context, alarmId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun buildTriggerPendingIntent(
        context: Context,
        alarm: AlarmEntity,
        categoryName: String,
        effectiveVolumePercent: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_TITLE, alarm.title)
            putExtra(EXTRA_CATEGORY_ID, alarm.categoryId)
            putExtra(EXTRA_CATEGORY_NAME, categoryName)
            putExtra(EXTRA_VOLUME_PERCENT, effectiveVolumePercent.coerceIn(0, 100))
            putExtra(EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
            putExtra(EXTRA_VOICE, alarm.voiceAnnouncement)
            putExtra(EXTRA_VIBRATE, alarm.vibrate)
            putExtra(EXTRA_PHOTO_URI, alarm.photoUri)
        }
        return PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
