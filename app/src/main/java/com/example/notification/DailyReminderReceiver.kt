package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.RuteKuApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as? RuteKuApplication ?: run {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = app.container
                val prefs = container.preferencesDataStore.preferencesFlow.first()
                if (prefs.dailyReminderEnabled) {
                    val upcoming = container.tripDao.getUpcomingActiveTrips(System.currentTimeMillis())
                    val firstTrip = upcoming.firstOrNull()
                    val summary = firstTrip?.let {
                        val fmt = SimpleDateFormat("HH:mm", Locale("id", "ID"))
                        "${it.title} (${fmt.format(Date(it.departureTimeMillis))})"
                    }
                    NotificationHelper.showDailyReminder(
                        context = context,
                        upcomingCount = upcoming.size,
                        nextTripSummary = summary
                    )
                    container.reminderScheduler.scheduleDailyReminder(
                        enabled = true,
                        hour = prefs.dailyReminderHour,
                        minute = prefs.dailyReminderMinute
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
