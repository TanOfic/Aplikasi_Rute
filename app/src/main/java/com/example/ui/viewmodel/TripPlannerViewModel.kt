package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesDataStore
import com.example.data.repository.TripRepository
import com.example.location.GeocodedPlace
import com.example.location.LocationAndGeocoderHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

enum class LocationTargetField {
    ORIGIN,
    DESTINATION
}

data class TripPlannerFormState(
    val editingTripId: String? = null,
    val title: String = "",
    val originName: String = "",
    val originLat: Double? = null,
    val originLng: Double? = null,
    val destinationName: String = "",
    val destinationLat: Double? = null,
    val destinationLng: Double? = null,
    val departureTimeMillis: Long = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(2),
    val reminderMinutesBefore: Int = 30,
    val distanceMeters: Long = 0L,
    val durationSeconds: Long = 0L,
    val encodedPolyline: String? = null,
    val isGoogleDirections: Boolean = false,
    val notes: String = "",
    val syncToCalendar: Boolean = true,
    val isLoadingLocation: Boolean = false,
    val isCalculatingRoute: Boolean = false,
    val isSaving: Boolean = false,
    val searchResults: List<GeocodedPlace> = emptyList(),
    val activePickerTarget: LocationTargetField = LocationTargetField.DESTINATION,
    val errorMessage: String? = null,
    val savedTripId: String? = null
)

class TripPlannerViewModel(
    private val tripId: String?,
    private val repository: TripRepository,
    private val locationHelper: LocationAndGeocoderHelper,
    private val preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    private val _state = MutableStateFlow(TripPlannerFormState(editingTripId = tripId))
    val state: StateFlow<TripPlannerFormState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = preferencesDataStore.preferencesFlow.first()
            if (tripId != null) {
                val existing = repository.getTrip(tripId)
                if (existing != null) {
                    _state.update {
                        it.copy(
                            editingTripId = existing.id,
                            title = existing.title,
                            originName = existing.originName,
                            originLat = existing.originLat,
                            originLng = existing.originLng,
                            destinationName = existing.destinationName,
                            destinationLat = existing.destinationLat,
                            destinationLng = existing.destinationLng,
                            departureTimeMillis = existing.departureTimeMillis,
                            reminderMinutesBefore = existing.reminderMinutesBefore,
                            distanceMeters = existing.distanceMeters,
                            durationSeconds = existing.durationSeconds,
                            encodedPolyline = existing.encodedPolyline,
                            isGoogleDirections = !existing.encodedPolyline.isNullOrBlank(),
                            notes = existing.notes.orEmpty(),
                            syncToCalendar = existing.calendarSynced
                        )
                    }
                    return@launch
                }
            }
            _state.update { it.copy(syncToCalendar = prefs.autoCalendarSyncEnabled) }
        }
    }

    fun updateTitle(value: String) = _state.update { it.copy(title = value, errorMessage = null) }
    fun updateOriginName(value: String) = _state.update { it.copy(originName = value, errorMessage = null) }
    fun updateDestinationName(value: String) = _state.update { it.copy(destinationName = value, errorMessage = null) }
    fun updateDepartureTime(millis: Long) = _state.update { it.copy(departureTimeMillis = millis, errorMessage = null) }
    fun updateReminderMinutes(minutes: Int) = _state.update { it.copy(reminderMinutesBefore = minutes) }
    fun updateNotes(value: String) = _state.update { it.copy(notes = value) }
    fun updateSyncToCalendar(enabled: Boolean) = _state.update { it.copy(syncToCalendar = enabled) }
    fun setPickerTarget(target: LocationTargetField) = _state.update { it.copy(activePickerTarget = target, searchResults = emptyList()) }
    fun clearSearchResults() = _state.update { it.copy(searchResults = emptyList()) }
    fun clearError() = _state.update { it.copy(errorMessage = null) }

    fun fetchCurrentGpsAsOrigin() {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingLocation = true, errorMessage = null) }
            val location = locationHelper.getCurrentLocation()
            if (location == null) {
                _state.update {
                    it.copy(
                        isLoadingLocation = false,
                        errorMessage = "Lokasi GPS tidak tersedia. Pastikan GPS aktif atau pilih titik di peta."
                    )
                }
                return@launch
            }
            val address = locationHelper.reverseGeocode(location.latitude, location.longitude)
            _state.update {
                it.copy(
                    isLoadingLocation = false,
                    originName = address,
                    originLat = location.latitude,
                    originLng = location.longitude
                )
            }
            recalculateRouteIfReady()
        }
    }

    fun geocodeOriginText() {
        val query = _state.value.originName
        if (query.isBlank()) {
            _state.update { it.copy(errorMessage = "Masukkan nama lokasi asal terlebih dahulu.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoadingLocation = true, errorMessage = null) }
            val results = locationHelper.searchAddress(query, maxResults = 1)
            val first = results.firstOrNull()
            if (first == null) {
                _state.update {
                    it.copy(
                        isLoadingLocation = false,
                        errorMessage = "Alamat asal tidak ditemukan. Coba pilih langsung di peta."
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        isLoadingLocation = false,
                        originName = first.displayName,
                        originLat = first.latitude,
                        originLng = first.longitude
                    )
                }
                recalculateRouteIfReady()
            }
        }
    }

    fun geocodeDestinationText() {
        val query = _state.value.destinationName
        if (query.isBlank()) {
            _state.update { it.copy(errorMessage = "Masukkan nama lokasi tujuan terlebih dahulu.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoadingLocation = true, errorMessage = null) }
            val results = locationHelper.searchAddress(query, maxResults = 1)
            val first = results.firstOrNull()
            if (first == null) {
                _state.update {
                    it.copy(
                        isLoadingLocation = false,
                        errorMessage = "Alamat tujuan tidak ditemukan. Coba pilih langsung di peta."
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        isLoadingLocation = false,
                        destinationName = first.displayName,
                        destinationLat = first.latitude,
                        destinationLng = first.longitude
                    )
                }
                recalculateRouteIfReady()
            }
        }
    }

    fun searchPlacesForPicker(query: String) {
        viewModelScope.launch {
            val results = locationHelper.searchAddress(query, maxResults = 5)
            _state.update { it.copy(searchResults = results) }
        }
    }

    fun applyPickedCoordinates(lat: Double, lng: Double, knownLabel: String? = null) {
        viewModelScope.launch {
            val label = knownLabel ?: locationHelper.reverseGeocode(lat, lng)
            val target = _state.value.activePickerTarget
            _state.update {
                if (target == LocationTargetField.ORIGIN) {
                    it.copy(originName = label, originLat = lat, originLng = lng, searchResults = emptyList())
                } else {
                    it.copy(destinationName = label, destinationLat = lat, destinationLng = lng, searchResults = emptyList())
                }
            }
            recalculateRouteIfReady()
        }
    }

    fun recalculateRouteIfReady() {
        val s = _state.value
        val oLat = s.originLat ?: return
        val oLng = s.originLng ?: return
        val dLat = s.destinationLat ?: return
        val dLng = s.destinationLng ?: return

        viewModelScope.launch {
            _state.update { it.copy(isCalculatingRoute = true) }
            val routeResult = repository.calculateRoute(oLat, oLng, dLat, dLng)
            _state.update {
                it.copy(
                    isCalculatingRoute = false,
                    distanceMeters = routeResult.distanceMeters,
                    durationSeconds = routeResult.durationSeconds,
                    encodedPolyline = routeResult.encodedPolyline,
                    isGoogleDirections = routeResult.isGoogleDirections
                )
            }
        }
    }

    fun saveTrip() {
        val s = _state.value
        if (s.title.isBlank()) {
            _state.update { it.copy(errorMessage = "Judul perjalanan wajib diisi.") }
            return
        }
        if (s.originName.isBlank()) {
            _state.update { it.copy(errorMessage = "Lokasi asal wajib diisi.") }
            return
        }
        if (s.destinationName.isBlank()) {
            _state.update { it.copy(errorMessage = "Lokasi tujuan wajib diisi.") }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }

            // Auto-resolve missing coordinates via Geocoder before saving if needed
            var oLat = s.originLat
            var oLng = s.originLng
            var oName = s.originName
            if (oLat == null || oLng == null) {
                val found = locationHelper.searchAddress(oName, 1).firstOrNull()
                if (found != null) {
                    oLat = found.latitude
                    oLng = found.longitude
                    oName = found.displayName
                } else {
                    // Default fallback (Jakarta center) only if geocoder fails completely offline
                    oLat = -6.175392
                    oLng = 106.827153
                }
            }

            var dLat = s.destinationLat
            var dLng = s.destinationLng
            var dName = s.destinationName
            if (dLat == null || dLng == null) {
                val found = locationHelper.searchAddress(dName, 1).firstOrNull()
                if (found != null) {
                    dLat = found.latitude
                    dLng = found.longitude
                    dName = found.displayName
                } else {
                    dLat = -6.224912
                    dLng = 106.809123
                }
            }

            val routeCalc = if (s.distanceMeters <= 0L) {
                repository.calculateRoute(oLat, oLng, dLat, dLng)
            } else null

            val saved = repository.saveOrUpdateTrip(
                existingId = s.editingTripId,
                title = s.title,
                originName = oName,
                originLat = oLat,
                originLng = oLng,
                destinationName = dName,
                destinationLat = dLat,
                destinationLng = dLng,
                departureTimeMillis = s.departureTimeMillis,
                reminderMinutesBefore = s.reminderMinutesBefore,
                distanceMeters = routeCalc?.distanceMeters ?: s.distanceMeters,
                durationSeconds = routeCalc?.durationSeconds ?: s.durationSeconds,
                encodedPolyline = routeCalc?.encodedPolyline ?: s.encodedPolyline,
                notes = s.notes,
                syncCalendarRequested = s.syncToCalendar
            )

            _state.update { it.copy(isSaving = false, savedTripId = saved.id) }
        }
    }

    class Factory(
        private val tripId: String?,
        private val repository: TripRepository,
        private val locationHelper: LocationAndGeocoderHelper,
        private val preferencesDataStore: UserPreferencesDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TripPlannerViewModel(tripId, repository, locationHelper, preferencesDataStore) as T
        }
    }
}
