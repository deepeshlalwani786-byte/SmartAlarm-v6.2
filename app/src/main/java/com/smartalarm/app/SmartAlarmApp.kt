package com.smartalarm.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import com.smartalarm.app.data.local.SmartAlarmDatabase
import com.smartalarm.app.data.prefs.AppPreferences

class SmartAlarmApp : Application() {

    lateinit var database: SmartAlarmDatabase
        private set

    lateinit var preferences: AppPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        database = SmartAlarmDatabase.getInstance(this)
        preferences = AppPreferences(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARMS,
            getString(R.string.notification_channel_alarm),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.notification_channel_alarm_desc)
            enableVibration(true)
            setBypassDnd(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setSound(
                null,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }

        val missedChannel = NotificationChannel(
            CHANNEL_MISSED,
            getString(R.string.notification_channel_missed),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = getString(R.string.notification_channel_missed_desc)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
        }

        manager.createNotificationChannel(alarmChannel)
        manager.createNotificationChannel(missedChannel)
    }

    companion object {
        const val CHANNEL_ALARMS = "smartalarm_ringing_channel"
        const val CHANNEL_MISSED = "smartalarm_missed_channel"
    }
}
