package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.auth.GoogleAuthHelper
import com.example.data.local.TripRouteEntity
import com.example.data.repository.CloudSyncSummary
import com.example.data.repository.TripRepository
import com.example.sync.NetworkConnectivityObserver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TripFilter(val label: String) {
    ALL("Semua"),
    UPCOMING("Mendatang"),
    TODAY("Hari Ini"),
    COMPLETED("Selesai")
}

data class TripListUiContent(
    val trips: List<TripRouteEntity>,
    val totalCount: Int,
    val upcomingCount: Int,
    val filter: TripFilter,
    val searchQuery: String,
    val isOnline: Boolean,
    val signedInEmail: String?
)

class TripListViewModel(
    private val repository: TripRepository,
    networkObserver: NetworkConnectivityObserver
) : ViewModel() {

    private val _filter = MutableStateFlow(TripFilter.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val uiState: StateFlow<UiState<TripListUiContent>> = combine(
        repository.observeTrips(),
        _filter,
        _searchQuery,
        networkObserver.observeIsOnline(),
        GoogleAuthHelper.authStateFlow()
    ) { allTrips, filter, query, online, firebaseUser ->
        val now = System.currentTimeMillis()
        val filtered = allTrips.filter { trip ->
            val matchesQuery = query.isBlank() ||
                trip.title.contains(query, ignoreCase = true) ||
                trip.originName.contains(query, ignoreCase = true) ||
                trip.destinationName.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                TripFilter.ALL -> true
                TripFilter.UPCOMING -> !trip.completed && trip.departureTimeMillis >= now
                TripFilter.TODAY -> TripFormatters.isSameDay(trip.departureTimeMillis, now)
                TripFilter.COMPLETED -> trip.completed
            }
            matchesQuery && matchesFilter
        }

        val upcomingCount = allTrips.count { !it.completed && it.departureTimeMillis >= now }

        UiState.Success(
            TripListUiContent(
                trips = filtered,
                totalCount = allTrips.size,
                upcomingCount = upcomingCount,
                filter = filter,
                searchQuery = query,
                isOnline = online,
                signedInEmail = firebaseUser?.email
            )
        ) as UiState<TripListUiContent>
    }.catch { err ->
        emit(UiState.Error(err.localizedMessage ?: "Gagal memuat daftar rute"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    fun setFilter(filter: TripFilter) {
        _filter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleCompleted(trip: TripRouteEntity) {
        viewModelScope.launch {
            repository.toggleCompleted(trip)
        }
    }

    fun deleteTrip(trip: TripRouteEntity) {
        viewModelScope.launch {
            repository.deleteTrip(trip)
            _snackbarMessage.value = "Rute \"${trip.title}\" dihapus"
        }
    }

    fun syncNow() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val result: Result<CloudSyncSummary> = repository.syncWithCloud()
            _isSyncing.value = false
            result.onSuccess { summary ->
                _snackbarMessage.value =
                    "Sinkronisasi selesai: ${summary.pushedCount} diunggah, ${summary.pulledCount} diunduh"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Sinkronisasi gagal"
            }
        }
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    class Factory(
        private val repository: TripRepository,
        private val networkObserver: NetworkConnectivityObserver
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TripListViewModel(repository, networkObserver) as T
        }
    }
}
