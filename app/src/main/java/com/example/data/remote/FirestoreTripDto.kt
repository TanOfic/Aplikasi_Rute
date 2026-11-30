package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.local.SyncStatus
import com.example.data.local.TripRouteEntity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class FirestoreTripDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val originName: String = "",
    val originLat: Double = 0.0,
    val originLng: Double = 0.0,
    val destinationName: String = "",
    val destinationLat: Double = 0.0,
    val destinationLng: Double = 0.0,
    val departureTimeMillis: Long = 0L,
    val reminderMinutesBefore: Long = 30L,
    val distanceMeters: Long = 0L,
    val durationSeconds: Long = 0L,
    val encodedPolyline: String? = null,
    val notes: String? = null,
    val completed: Boolean = false,
    val calendarSynced: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toEntity(existingLocal: TripRouteEntity? = null): TripRouteEntity {
        return TripRouteEntity(
            id = id,
            userId = userId,
            title = title,
            originName = originName,
            originLat = originLat,
            originLng = originLng,
            destinationName = destinationName,
            destinationLat = destinationLat,
            destinationLng = destinationLng,
            departureTimeMillis = departureTimeMillis,
            reminderMinutesBefore = reminderMinutesBefore.toInt(),
            distanceMeters = distanceMeters,
            durationSeconds = durationSeconds,
            encodedPolyline = encodedPolyline,
            notes = notes,
            calendarEventId = existingLocal?.calendarEventId,
            calendarSynced = calendarSynced,
            completed = completed,
            syncStatus = SyncStatus.SYNCED,
            createdAtMillis = createdAt?.toDate()?.time ?: existingLocal?.createdAtMillis ?: System.currentTimeMillis(),
            updatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
        )
    }

    companion object {
        fun toCreateMap(entity: TripRouteEntity, uid: String): Map<String, Any> {
            val raw = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to entity.title.trim().take(120),
                "originName" to entity.originName.trim().take(250),
                "originLat" to entity.originLat.coerceIn(-90.0, 90.0),
                "originLng" to entity.originLng.coerceIn(-180.0, 180.0),
                "destinationName" to entity.destinationName.trim().take(250),
                "destinationLat" to entity.destinationLat.coerceIn(-90.0, 90.0),
                "destinationLng" to entity.destinationLng.coerceIn(-180.0, 180.0),
                "departureTimeMillis" to entity.departureTimeMillis.coerceAtLeast(1L),
                "reminderMinutesBefore" to entity.reminderMinutesBefore.toLong().coerceIn(0L, 10080L),
                "distanceMeters" to entity.distanceMeters.coerceAtLeast(0L),
                "durationSeconds" to entity.durationSeconds.coerceAtLeast(0L),
                "encodedPolyline" to entity.encodedPolyline?.take(20000),
                "notes" to entity.notes?.takeIf { it.isNotBlank() }?.take(500),
                "completed" to entity.completed,
                "calendarSynced" to entity.calendarSynced,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            return raw.filterValues { it != null } as Map<String, Any>
        }

        fun toUpdateMap(entity: TripRouteEntity): Map<String, Any> {
            val raw = mutableMapOf<String, Any?>(
                "title" to entity.title.trim().take(120),
                "originName" to entity.originName.trim().take(250),
                "originLat" to entity.originLat.coerceIn(-90.0, 90.0),
                "originLng" to entity.originLng.coerceIn(-180.0, 180.0),
                "destinationName" to entity.destinationName.trim().take(250),
                "destinationLat" to entity.destinationLat.coerceIn(-90.0, 90.0),
                "destinationLng" to entity.destinationLng.coerceIn(-180.0, 180.0),
                "departureTimeMillis" to entity.departureTimeMillis.coerceAtLeast(1L),
                "reminderMinutesBefore" to entity.reminderMinutesBefore.toLong().coerceIn(0L, 10080L),
                "distanceMeters" to entity.distanceMeters.coerceAtLeast(0L),
                "durationSeconds" to entity.durationSeconds.coerceAtLeast(0L),
                "encodedPolyline" to entity.encodedPolyline?.take(20000),
                "notes" to entity.notes?.takeIf { it.isNotBlank() }?.take(500),
                "completed" to entity.completed,
                "calendarSynced" to entity.calendarSynced,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            return raw.filterValues { it != null } as Map<String, Any>
        }
    }
}
