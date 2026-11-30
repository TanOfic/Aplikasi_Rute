package com.example.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.TripRouteEntity
import java.util.Calendar

class ReminderScheduler(context: Context) {

    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleTripReminder(trip: TripRouteEntity) {
        if (trip.completed || trip.reminderMinutesBefore < 0) {
            cancelTripReminder(trip.id)
            return
        }
        val triggerAtMillis = trip.departureTimeMillis - (trip.reminderMinutesBefore * 60_000L)
        if (triggerAtMillis <= System.currentTimeMillis()) {
            return
        }

        val intent = Intent(appContext, TripReminderReceiver::class.java).apply {
            putExtra(TripReminderReceiver.EXTRA_TRIP_ID, trip.id)
            putExtra(TripReminderReceiver.EXTRA_TITLE, trip.title)
            putExtra(TripReminderReceiver.EXTRA_ORIGIN, trip.originName)
            putExtra(TripReminderReceiver.EXTRA_DESTINATION, trip.destinationName)
            putExtra(TripReminderReceiver.EXTRA_MINUTES_BEFORE, trip.reminderMinutesBefore)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            trip.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSafeAlarm(triggerAtMillis, pendingIntent)
    }

    fun cancelTripReminder(tripId: String) {
        val intent = Intent(appContext, TripReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            tripId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun scheduleDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        val intent = Intent(appContext, DailyReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            DAILY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        if (!enabled) return

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        scheduleSafeAlarm(cal.timeInMillis, pendingIntent)
    }

    private fun scheduleSafeAlarm(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    companion object {
        private const val DAILY_REQUEST_CODE = 88442
    }
}
