package com.example.data.repository

import android.content.Context
import com.example.BuildConfig
import com.example.calendar.DeviceCalendarSyncManager
import com.example.data.local.SyncStatus
import com.example.data.local.TripRouteDao
import com.example.data.local.TripRouteEntity
import com.example.data.remote.DirectionsApiService
import com.example.data.remote.FirestoreTripDataSource
import com.example.data.remote.PolylineDecoder
import com.example.notification.ReminderScheduler
import com.example.sync.CloudSyncWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.util.UUID

data class RouteCalculationResult(
    val distanceMeters: Long,
    val durationSeconds: Long,
    val encodedPolyline: String?,
    val isGoogleDirections: Boolean
)

data class CloudSyncSummary(
    val pushedCount: Int,
    val pulledCount: Int,
    val deletedCount: Int
)

class TripRepository(
    private val appContext: Context,
    private val tripDao: TripRouteDao,
    private val directionsApiService: DirectionsApiService,
    private val firestoreDataSource: FirestoreTripDataSource,
    private val calendarSyncManager: DeviceCalendarSyncManager,
    private val reminderScheduler: ReminderScheduler
) {

    fun observeTrips(): Flow<List<TripRouteEntity>> = tripDao.observeAllVisibleTrips()

    fun observeTrip(tripId: String): Flow<TripRouteEntity?> = tripDao.observeTripById(tripId)

    suspend fun getTrip(tripId: String): TripRouteEntity? = tripDao.getTripById(tripId)

    suspend fun calculateRoute(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double
    ): RouteCalculationResult {
        val apiKey = BuildConfig.MAPS_API_KEY
        if (apiKey.isNotBlank() && apiKey != "YOUR_GOOGLE_MAPS_API_KEY") {
            try {
                val response = directionsApiService.getDirections(
                    origin = "$originLat,$originLng",
                    destination = "$destLat,$destLng",
                    apiKey = apiKey
                )
                val route = response.routes.firstOrNull()
                val leg = route?.legs?.firstOrNull()
                if (response.status == "OK" && route != null && leg != null) {
                    return RouteCalculationResult(
                        distanceMeters = leg.distance?.value ?: PolylineDecoder.haversineMeters(originLat, originLng, destLat, destLng),
                        durationSeconds = leg.duration?.value ?: 600L,
                        encodedPolyline = route.overviewPolyline?.points?.takeIf { it.isNotBlank() },
                        isGoogleDirections = true
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Fall back to offline Haversine calculation
            }
        }
        val dist = PolylineDecoder.haversineMeters(originLat, originLng, destLat, destLng)
        val dur = PolylineDecoder.estimateDurationSeconds(dist)
        return RouteCalculationResult(
            distanceMeters = dist,
            durationSeconds = dur,
            encodedPolyline = null,
            isGoogleDirections = false
        )
    }

    suspend fun saveOrUpdateTrip(
        existingId: String?,
        title: String,
        originName: String,
        originLat: Double,
        originLng: Double,
        destinationName: String,
        destinationLat: Double,
        destinationLng: Double,
        departureTimeMillis: Long,
        reminderMinutesBefore: Int,
        distanceMeters: Long,
        durationSeconds: Long,
        encodedPolyline: String?,
        notes: String?,
        syncCalendarRequested: Boolean
    ): TripRouteEntity {
        val now = System.currentTimeMillis()
        val existing = existingId?.let { tripDao.getTripById(it) }
        val tripId = existing?.id ?: UUID.randomUUID().toString()
        val uid = firestoreDataSource.currentUserIdOrNull()

        var entity = TripRouteEntity(
            id = tripId,
            userId = uid ?: existing?.userId,
            title = title.trim(),
            originName = originName.trim(),
            originLat = originLat,
            originLng = originLng,
            destinationName = destinationName.trim(),
            destinationLat = destinationLat,
            destinationLng = destinationLng,
            departureTimeMillis = departureTimeMillis,
            reminderMinutesBefore = reminderMinutesBefore,
            distanceMeters = distanceMeters,
            durationSeconds = durationSeconds,
            encodedPolyline = encodedPolyline,
            notes = notes?.trim()?.takeIf { it.isNotBlank() },
            calendarEventId = existing?.calendarEventId,
            calendarSynced = syncCalendarRequested && calendarSyncManager.hasCalendarPermission(),
            completed = existing?.completed ?: false,
            syncStatus = SyncStatus.PENDING_UPSERT,
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now
        )

        if (syncCalendarRequested && calendarSyncManager.hasCalendarPermission()) {
            val eventId = calendarSyncManager.upsertTripToDeviceCalendar(entity)
            if (eventId != null) {
                entity = entity.copy(calendarEventId = eventId, calendarSynced = true)
            }
        } else if (!syncCalendarRequested && entity.calendarEventId != null) {
            calendarSyncManager.deleteTripFromDeviceCalendar(entity.calendarEventId)
            entity = entity.copy(calendarEventId = null, calendarSynced = false)
        }

        tripDao.upsertTrip(entity)
        reminderScheduler.scheduleTripReminder(entity)

        if (uid != null) {
            CloudSyncWorker.enqueue(appContext)
        }
        return entity
    }

    suspend fun toggleCompleted(trip: TripRouteEntity) {
        val newCompleted = !trip.completed
        val now = System.currentTimeMillis()
        tripDao.updateCompleted(
            tripId = trip.id,
            completed = newCompleted,
            syncStatus = SyncStatus.PENDING_UPSERT,
            updatedAtMillis = now
        )
        if (newCompleted) {
            reminderScheduler.cancelTripReminder(trip.id)
        } else {
            reminderScheduler.scheduleTripReminder(trip.copy(completed = false))
        }
        if (firestoreDataSource.currentUserIdOrNull() != null) {
            CloudSyncWorker.enqueue(appContext)
        }
    }

    suspend fun syncSingleTripToDeviceCalendar(trip: TripRouteEntity): Boolean {
        val eventId = calendarSyncManager.upsertTripToDeviceCalendar(trip) ?: return false
        tripDao.updateCalendarSync(
            tripId = trip.id,
            calendarEventId = eventId,
            calendarSynced = true,
            syncStatus = SyncStatus.PENDING_UPSERT,
            updatedAtMillis = System.currentTimeMillis()
        )
        if (firestoreDataSource.currentUserIdOrNull() != null) {
            CloudSyncWorker.enqueue(appContext)
        }
        return true
    }

    suspend fun deleteTrip(trip: TripRouteEntity) {
        reminderScheduler.cancelTripReminder(trip.id)
        if (trip.calendarEventId != null) {
            calendarSyncManager.deleteTripFromDeviceCalendar(trip.calendarEventId)
        }
        val uid = firestoreDataSource.currentUserIdOrNull()
        if (uid == null && trip.userId == null) {
            tripDao.hardDeleteById(trip.id)
        } else {
            tripDao.markPendingDelete(trip.id, System.currentTimeMillis())
            if (uid != null) {
                CloudSyncWorker.enqueue(appContext)
            }
        }
    }

    suspend fun syncWithCloud(): Result<CloudSyncSummary> {
        val uid = firestoreDataSource.currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Belum masuk akun Google"))

        var pushed = 0
        var deleted = 0
        var pulled = 0

        try {
            val pending = tripDao.getPendingSyncTrips()
            for (item in pending) {
                when (item.syncStatus) {
                    SyncStatus.PENDING_DELETE -> {
                        val res = firestoreDataSource.deleteRemoteTrip(item.id)
                        if (res.isSuccess) {
                            tripDao.hardDeleteById(item.id)
                            deleted++
                        }
                    }
                    SyncStatus.PENDING_UPSERT -> {
                        val res = firestoreDataSource.upsertRemoteTrip(item)
                        if (res.isSuccess) {
                            tripDao.updateSyncStatus(item.id, SyncStatus.SYNCED, uid)
                            pushed++
                        }
                    }
                    SyncStatus.SYNCED -> Unit
                }
            }

            val remoteResult = firestoreDataSource.fetchAllUserTrips()
            if (remoteResult.isFailure) {
                return Result.failure(remoteResult.exceptionOrNull() ?: Exception("Gagal sinkronisasi cloud"))
            }

            val remoteTrips = remoteResult.getOrDefault(emptyList())
            val toUpsert = mutableListOf<TripRouteEntity>()
            for (dto in remoteTrips) {
                if (dto.id.isBlank()) continue
                val local = tripDao.getTripById(dto.id)
                if (local == null) {
                    val entity = dto.toEntity(null)
                    toUpsert.add(entity)
                    reminderScheduler.scheduleTripReminder(entity)
                    pulled++
                } else if (local.syncStatus == SyncStatus.SYNCED) {
                    val remoteUpdated = dto.updatedAt?.toDate()?.time ?: 0L
                    if (remoteUpdated >= local.updatedAtMillis) {
                        val entity = dto.toEntity(local)
                        toUpsert.add(entity)
                        reminderScheduler.scheduleTripReminder(entity)
                        pulled++
                    }
                }
            }
            if (toUpsert.isNotEmpty()) {
                tripDao.upsertTrips(toUpsert)
            }

            return Result.success(CloudSyncSummary(pushedCount = pushed, pulledCount = pulled, deletedCount = deleted))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }
}
