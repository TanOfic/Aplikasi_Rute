package com.example.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ui.detail.RouteDetailActivity

object NotificationHelper {

    const val CHANNEL_DEPARTURE = "ruteku_departure_reminders"
    const val CHANNEL_DAILY = "ruteku_daily_reminders"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val departureChannel = NotificationChannel(
                CHANNEL_DEPARTURE,
                context.getString(R.string.notif_channel_departure_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_departure_desc)
            }
            val dailyChannel = NotificationChannel(
                CHANNEL_DAILY,
                context.getString(R.string.notif_channel_daily_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_daily_desc)
            }
            manager.createNotificationChannel(departureChannel)
            manager.createNotificationChannel(dailyChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showDepartureReminder(
        context: Context,
        tripId: String,
        title: String,
        originName: String,
        destinationName: String,
        minutesBefore: Int
    ) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)

        val detailIntent = RouteDetailActivity.createIntent(context, tripId).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            tripId.hashCode(),
            detailIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = if (minutesBefore > 0) {
            "Berangkat dalam $minutesBefore menit: $originName → $destinationName"
        } else {
            "Waktunya berangkat: $originName → $destinationName"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_DEPARTURE)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Pengingat Keberangkatan: $title")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(tripId.hashCode(), notification)
    }

    fun showDailyReminder(context: Context, upcomingCount: Int, nextTripSummary: String?) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)

        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            9001,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = when {
            upcomingCount > 0 && !nextTripSummary.isNullOrBlank() ->
                "Ada $upcomingCount perjalanan terjadwal. Berikutnya: $nextTripSummary"
            upcomingCount > 0 ->
                "Anda memiliki $upcomingCount rencana rute perjalanan aktif."
            else ->
                "Belum ada perjalanan hari ini. Rencanakan rute perjalanan Anda di KANCANI!"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Ringkasan Rute Harian")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(9001, notification)
    }
}
