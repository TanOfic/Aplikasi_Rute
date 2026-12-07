package com.example.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.data.local.TripRouteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.TimeZone

class DeviceCalendarSyncManager(context: Context) {

    private val appContext = context.applicationContext

    fun hasCalendarPermission(): Boolean {
        val readGranted = ContextCompat.checkSelfPermission(
            appContext, Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        val writeGranted = ContextCompat.checkSelfPermission(
            appContext, Manifest.permission.WRITE_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        return readGranted && writeGranted
    }

    suspend fun upsertTripToDeviceCalendar(trip: TripRouteEntity): Long? = withContext(Dispatchers.IO) {
        if (!hasCalendarPermission()) return@withContext null
        val calendarId = findPrimaryWritableCalendarId() ?: return@withContext null

        val durationMs = (trip.durationSeconds.coerceAtLeast(1800L)) * 1000L
        val endMillis = trip.departureTimeMillis + durationMs
        val description = buildString {
            append("Asal: ${trip.originName}\n")
            append("Tujuan: ${trip.destinationName}\n")
            if (trip.distanceMeters > 0) {
                append("Estimasi Jarak: ${"%.1f".format(trip.distanceMeters / 1000.0)} km\n")
            }
            if (!trip.notes.isNullOrBlank()) {
                append("Catatan: ${trip.notes}")
            }
        }

        val values = ContentValues().apply {
            put(CalendarContract.Events.DTSTART, trip.departureTimeMillis)
            put(CalendarContract.Events.DTEND, endMillis)
            put(CalendarContract.Events.TITLE, "KANCANI: ${trip.title}")
            put(CalendarContract.Events.DESCRIPTION, description)
            put(CalendarContract.Events.EVENT_LOCATION, "${trip.originName} -> ${trip.destinationName}")
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            put(CalendarContract.Events.HAS_ALARM, 1)
        }

        return@withContext try {
            val existingId = trip.calendarEventId
            if (existingId != null && existingId > 0L) {
                val updateUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existingId)
                val updated = appContext.contentResolver.update(updateUri, values, null, null)
                if (updated > 0) {
                    return@withContext existingId
                }
            }
            val insertedUri = appContext.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            val newId = insertedUri?.lastPathSegment?.toLongOrNull()
            if (newId != null && trip.reminderMinutesBefore > 0) {
                val reminderValues = ContentValues().apply {
                    put(CalendarContract.Reminders.EVENT_ID, newId)
                    put(CalendarContract.Reminders.MINUTES, trip.reminderMinutesBefore)
                    put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                }
                appContext.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, reminderValues)
            }
            newId
        } catch (_: Exception) {
            null
        }
    }

    suspend fun deleteTripFromDeviceCalendar(calendarEventId: Long?) = withContext(Dispatchers.IO) {
        if (calendarEventId == null || calendarEventId <= 0L || !hasCalendarPermission()) return@withContext
        try {
            val deleteUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, calendarEventId)
            appContext.contentResolver.delete(deleteUri, null, null)
        } catch (_: Exception) {
            // Ignore if already deleted externally
        }
    }

    fun buildCalendarInsertIntent(trip: TripRouteEntity): Intent {
        val durationMs = (trip.durationSeconds.coerceAtLeast(1800L)) * 1000L
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "KANCANI: ${trip.title}")
            putExtra(CalendarContract.Events.EVENT_LOCATION, "${trip.originName} -> ${trip.destinationName}")
            putExtra(
                CalendarContract.Events.DESCRIPTION,
                "Asal: ${trip.originName}\nTujuan: ${trip.destinationName}\n${trip.notes.orEmpty()}"
            )
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, trip.departureTimeMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, trip.departureTimeMillis + durationMs)
        }
    }

    private fun findPrimaryWritableCalendarId(): Long? {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.IS_PRIMARY
        )
        val selection = "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?"
        val selectionArgs = arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString())
        val sortOrder = "${CalendarContract.Calendars.IS_PRIMARY} DESC"
        return try {
            appContext.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
