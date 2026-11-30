package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TripRouteDao {
    @Query("SELECT * FROM trip_routes WHERE syncStatus != 'PENDING_DELETE' ORDER BY completed ASC, departureTimeMillis ASC")
    fun observeAllVisibleTrips(): Flow<List<TripRouteEntity>>

    @Query("SELECT * FROM trip_routes WHERE id = :tripId AND syncStatus != 'PENDING_DELETE' LIMIT 1")
    fun observeTripById(tripId: String): Flow<TripRouteEntity?>

    @Query("SELECT * FROM trip_routes WHERE id = :tripId LIMIT 1")
    suspend fun getTripById(tripId: String): TripRouteEntity?

    @Query("SELECT * FROM trip_routes WHERE syncStatus != 'PENDING_DELETE' AND completed = 0 AND departureTimeMillis > :nowMillis ORDER BY departureTimeMillis ASC")
    suspend fun getUpcomingActiveTrips(nowMillis: Long): List<TripRouteEntity>

    @Query("SELECT * FROM trip_routes WHERE syncStatus != 'SYNCED'")
    suspend fun getPendingSyncTrips(): List<TripRouteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrip(trip: TripRouteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrips(trips: List<TripRouteEntity>)

    @Query("UPDATE trip_routes SET completed = :completed, syncStatus = :syncStatus, updatedAtMillis = :updatedAtMillis WHERE id = :tripId")
    suspend fun updateCompleted(
        tripId: String,
        completed: Boolean,
        syncStatus: SyncStatus,
        updatedAtMillis: Long
    )

    @Query("UPDATE trip_routes SET calendarEventId = :calendarEventId, calendarSynced = :calendarSynced, syncStatus = :syncStatus, updatedAtMillis = :updatedAtMillis WHERE id = :tripId")
    suspend fun updateCalendarSync(
        tripId: String,
        calendarEventId: Long?,
        calendarSynced: Boolean,
        syncStatus: SyncStatus,
        updatedAtMillis: Long
    )

    @Query("UPDATE trip_routes SET syncStatus = :syncStatus, userId = :userId WHERE id = :tripId")
    suspend fun updateSyncStatus(tripId: String, syncStatus: SyncStatus, userId: String?)

    @Query("UPDATE trip_routes SET syncStatus = 'PENDING_DELETE', updatedAtMillis = :updatedAtMillis WHERE id = :tripId")
    suspend fun markPendingDelete(tripId: String, updatedAtMillis: Long)

    @Query("DELETE FROM trip_routes WHERE id = :tripId")
    suspend fun hardDeleteById(tripId: String)
}
