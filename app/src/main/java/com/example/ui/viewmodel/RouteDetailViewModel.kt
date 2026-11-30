package com.example.ui.viewmodel

import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.TripRouteEntity
import com.example.data.remote.PolylineDecoder
import com.example.data.repository.TripRepository
import com.example.location.LocationAndGeocoderHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RouteDetailContent(
    val trip: TripRouteEntity,
    val liveLocation: Location?,
    val distanceToOriginMeters: Long?,
    val distanceToDestinationMeters: Long?
)

class RouteDetailViewModel(
    private val tripId: String,
    private val repository: TripRepository,
    private val locationHelper: LocationAndGeocoderHelper
) : ViewModel() {

    private val _liveLocation = MutableStateFlow<Location?>(null)
    private val _isLocationTracking = MutableStateFlow(false)
    val isLocationTracking: StateFlow<Boolean> = _isLocationTracking.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val uiState: StateFlow<UiState<RouteDetailContent>> = combine(
        repository.observeTrip(tripId),
        _liveLocation
    ) { trip, loc ->
        if (trip == null) {
            UiState.Error("Rute tidak ditemukan atau telah dihapus.")
        } else {
            val distOrigin = loc?.let {
                PolylineDecoder.haversineMeters(it.latitude, it.longitude, trip.originLat, trip.originLng)
            }
            val distDest = loc?.let {
                PolylineDecoder.haversineMeters(it.latitude, it.longitude, trip.destinationLat, trip.destinationLng)
            }
            UiState.Success(
                RouteDetailContent(
                    trip = trip,
                    liveLocation = loc,
                    distanceToOriginMeters = distOrigin,
                    distanceToDestinationMeters = distDest
                )
            )
        }
    }.catch { err ->
        emit(UiState.Error(err.localizedMessage ?: "Gagal memuat detail rute"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    private var locationJob: kotlinx.coroutines.Job? = null

    fun startLocationUpdates() {
        if (locationJob?.isActive == true) return
        _isLocationTracking.value = true
        locationJob = viewModelScope.launch {
            locationHelper.observeLocationUpdates(4000L)
                .catch { _isLocationTracking.value = false }
                .collect { loc -> _liveLocation.value = loc }
        }
    }

    fun stopLocationUpdates() {
        locationJob?.cancel()
        locationJob = null
        _isLocationTracking.value = false
    }

    fun toggleCompleted(trip: TripRouteEntity) {
        viewModelScope.launch {
            repository.toggleCompleted(trip)
            _message.value = if (!trip.completed) "Perjalanan ditandai selesai" else "Perjalanan diaktifkan kembali"
        }
    }

    fun syncToDeviceCalendar(trip: TripRouteEntity) {
        viewModelScope.launch {
            val ok = repository.syncSingleTripToDeviceCalendar(trip)
            _message.value = if (ok) {
                "Jadwal berhasil disinkronkan ke Kalender perangkat"
            } else {
                "Gagal sinkronisasi ke Kalender perangkat"
            }
        }
    }

    fun deleteTrip(trip: TripRouteEntity, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteTrip(trip)
            onDeleted()
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    override fun onCleared() {
        super.onCleared()
        stopLocationUpdates()
    }

    class Factory(
        private val tripId: String,
        private val repository: TripRepository,
        private val locationHelper: LocationAndGeocoderHelper
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RouteDetailViewModel(tripId, repository, locationHelper) as T
        }
    }
}
