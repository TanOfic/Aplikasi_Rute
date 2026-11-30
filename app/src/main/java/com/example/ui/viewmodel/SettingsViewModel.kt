package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.auth.GoogleAuthHelper
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesDataStore
import com.example.data.repository.TripRepository
import com.example.notification.ReminderScheduler
import com.example.sync.NetworkConnectivityObserver
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val currentUser: FirebaseUser? = null,
    val isOnline: Boolean = false
)

class SettingsViewModel(
    private val preferencesDataStore: UserPreferencesDataStore,
    private val reminderScheduler: ReminderScheduler,
    private val repository: TripRepository,
    networkObserver: NetworkConnectivityObserver
) : ViewModel() {

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesDataStore.preferencesFlow,
        GoogleAuthHelper.authStateFlow(),
        networkObserver.observeIsOnline()
    ) { prefs, user, online ->
        SettingsUiState(
            preferences = prefs,
            currentUser = user,
            isOnline = online
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SettingsUiState()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesDataStore.setThemeMode(mode)
        }
    }

    fun updateDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesDataStore.setDailyReminder(enabled, hour, minute)
            reminderScheduler.scheduleDailyReminder(enabled, hour, minute)
            _statusMessage.value = if (enabled) {
                "Pengingat harian diatur pukul %02d:%02d".format(hour, minute)
            } else {
                "Pengingat harian dinonaktifkan"
            }
        }
    }

    fun setAutoCloudSync(enabled: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.setAutoCloudSync(enabled)
        }
    }

    fun setAutoCalendarSync(enabled: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.setAutoCalendarSync(enabled)
        }
    }

    fun syncCloudNow() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.syncWithCloud()
            _isSyncing.value = false
            res.onSuccess { summary ->
                _statusMessage.value =
                    "Cloud tersinkron: ${summary.pushedCount} unggah, ${summary.pulledCount} unduh"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Gagal sinkronisasi cloud"
            }
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            GoogleAuthHelper.signOut(context)
            _statusMessage.value = "Berhasil keluar. Data lokal Room tetap aman."
        }
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    class Factory(
        private val preferencesDataStore: UserPreferencesDataStore,
        private val reminderScheduler: ReminderScheduler,
        private val repository: TripRepository,
        private val networkObserver: NetworkConnectivityObserver
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                preferencesDataStore,
                reminderScheduler,
                repository,
                networkObserver
            ) as T
        }
    }
}
