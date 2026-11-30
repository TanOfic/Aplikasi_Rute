package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TripReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val tripId = intent.getStringExtra(EXTRA_TRIP_ID) ?: return
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Jadwal Perjalanan"
        val origin = intent.getStringExtra(EXTRA_ORIGIN) ?: ""
        val destination = intent.getStringExtra(EXTRA_DESTINATION) ?: ""
        val minutesBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 30)

        NotificationHelper.showDepartureReminder(
            context = context,
            tripId = tripId,
            title = title,
            originName = origin,
            destinationName = destination,
            minutesBefore = minutesBefore
        )
    }

    companion object {
        const val EXTRA_TRIP_ID = "extra_trip_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_ORIGIN = "extra_origin"
        const val EXTRA_DESTINATION = "extra_destination"
        const val EXTRA_MINUTES_BEFORE = "extra_minutes_before"
    }
}
