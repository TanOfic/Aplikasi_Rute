package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.RuteKuApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val app = context.applicationContext as? RuteKuApplication ?: run {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = app.container
                val prefs = container.preferencesDataStore.preferencesFlow.first()
                container.reminderScheduler.scheduleDailyReminder(
                    enabled = prefs.dailyReminderEnabled,
                    hour = prefs.dailyReminderHour,
                    minute = prefs.dailyReminderMinute
                )
                val upcoming = container.tripDao.getUpcomingActiveTrips(System.currentTimeMillis())
                upcoming.forEach { trip ->
                    container.reminderScheduler.scheduleTripReminder(trip)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
