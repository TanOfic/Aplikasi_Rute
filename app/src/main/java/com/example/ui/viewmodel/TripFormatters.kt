package com.example.ui.viewmodel

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object TripFormatters {
    private val indonesianLocale = Locale("id", "ID")

    fun formatDateTime(millis: Long): String {
        val fmt = SimpleDateFormat("EEE, dd MMM yyyy · HH:mm", indonesianLocale)
        return fmt.format(Date(millis))
    }

    fun formatTimeOnly(millis: Long): String {
        val fmt = SimpleDateFormat("HH:mm", indonesianLocale)
        return fmt.format(Date(millis))
    }

    fun formatDateOnly(millis: Long): String {
        val fmt = SimpleDateFormat("dd MMM yyyy", indonesianLocale)
        return fmt.format(Date(millis))
    }

    fun formatDistance(meters: Long): String {
        return if (meters >= 1000L) {
            String.format(indonesianLocale, "%.1f km", meters / 1000.0)
        } else {
            "$meters m"
        }
    }

    fun formatDuration(seconds: Long): String {
        val totalMin = (seconds / 60L).coerceAtLeast(1L)
        val hours = totalMin / 60L
        val mins = totalMin % 60L
        return when {
            hours > 0L && mins > 0L -> "${hours}j ${mins}m"
            hours > 0L -> "${hours} jam"
            else -> "$mins mnt"
        }
    }

    fun formatDeadlineCountdown(departureMillis: Long, completed: Boolean, nowMillis: Long = System.currentTimeMillis()): CountdownStatus {
        if (completed) {
            return CountdownStatus(label = "Selesai", urgency = CountdownUrgency.COMPLETED)
        }
        val diff = departureMillis - nowMillis
        if (diff <= 0L) {
            val pastMins = abs(diff) / 60_000L
            val label = when {
                pastMins < 60L -> "Terlewat ${pastMins.coerceAtLeast(1)}m"
                pastMins < 1440L -> "Terlewat ${pastMins / 60L}j"
                else -> "Terlewat ${pastMins / 1440L}h"
            }
            return CountdownStatus(label = label, urgency = CountdownUrgency.OVERDUE)
        }
        val totalMins = diff / 60_000L
        val days = totalMins / 1440L
        val hours = (totalMins % 1440L) / 60L
        val mins = totalMins % 60L
        val label = when {
            days > 0L -> "${days}h ${hours}j lagi"
            hours > 0L -> "${hours}j ${mins}m lagi"
            else -> "${mins.coerceAtLeast(1)} mnt lagi"
        }
        val urgency = if (totalMins <= 60L) CountdownUrgency.URGENT else CountdownUrgency.UPCOMING
        return CountdownStatus(label = label, urgency = urgency)
    }

    fun isSameDay(millisA: Long, millisB: Long): Boolean {
        val calA = Calendar.getInstance().apply { timeInMillis = millisA }
        val calB = Calendar.getInstance().apply { timeInMillis = millisB }
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
    }
}

enum class CountdownUrgency {
    URGENT,
    UPCOMING,
    OVERDUE,
    COMPLETED
}

data class CountdownStatus(
    val label: String,
    val urgency: CountdownUrgency
)
