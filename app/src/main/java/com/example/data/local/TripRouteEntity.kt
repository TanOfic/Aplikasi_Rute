package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trip_routes")
data class TripRouteEntity(
    @PrimaryKey
    val id: String,
    val userId: String? = null,
    val title: String,
    val originName: String,
    val originLat: Double,
    val originLng: Double,
    val destinationName: String,
    val destinationLat: Double,
    val destinationLng: Double,
    val departureTimeMillis: Long,
    val reminderMinutesBefore: Int = 30,
    val distanceMeters: Long = 0L,
    val durationSeconds: Long = 0L,
    val encodedPolyline: String? = null,
    val notes: String? = null,
    val calendarEventId: Long? = null,
    val calendarSynced: Boolean = false,
    val completed: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPSERT,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
