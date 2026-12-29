package com.smartalarm.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smartalarm.app.SmartAlarmApp
import com.smartalarm.app.util.AlarmTimeCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED
            )
        ) return

        val pendingResult = goAsync()
        val app = context.applicationContext as SmartAlarmApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val categories = app.database.dao().getAllCategories().associateBy { it.id }
                val enabledAlarms = app.database.dao().getEnabledAlarms()
                enabledAlarms.forEach { alarm ->
                    val nextMillis = AlarmTimeCalculator.computeNextTriggerMillis(alarm)
                    app.database.dao().updateAlarm(alarm.copy(nextTriggerMillis = nextMillis))
                    val category = categories[alarm.categoryId]
                    val volume = alarm.volumePercent ?: category?.defaultVolumePercent ?: 80
                    AlarmScheduler.schedule(
                        context = context,
                        alarm = alarm,
                        triggerAtMillis = nextMillis,
                        categoryName = category?.name ?: "Personal",
                        effectiveVolumePercent = volume
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
