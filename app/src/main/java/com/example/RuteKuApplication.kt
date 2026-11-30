package com.example

import android.app.Application
import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import com.example.calendar.DeviceCalendarSyncManager
import com.example.data.local.RuteKuDatabase
import com.example.data.local.ThemeMode
import com.example.data.local.TripRouteDao
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.DirectionsApiService
import com.example.data.remote.FirestoreTripDataSource
import com.example.data.repository.TripRepository
import com.example.location.LocationAndGeocoderHelper
import com.example.notification.NotificationHelper
import com.example.notification.ReminderScheduler
import com.example.sync.CloudSyncWorker
import com.example.sync.NetworkConnectivityObserver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: RuteKuDatabase = RuteKuDatabase.getInstance(appContext)
    val tripDao: TripRouteDao = database.tripRouteDao()
    val preferencesDataStore: UserPreferencesDataStore = UserPreferencesDataStore(appContext)
    val directionsApiService: DirectionsApiService = DirectionsApiService.create()
    val firestoreTripDataSource: FirestoreTripDataSource = FirestoreTripDataSource(appContext)
    val calendarSyncManager: DeviceCalendarSyncManager = DeviceCalendarSyncManager(appContext)
    val reminderScheduler: ReminderScheduler = ReminderScheduler(appContext)
    val locationHelper: LocationAndGeocoderHelper = LocationAndGeocoderHelper(appContext)
    val networkObserver: NetworkConnectivityObserver = NetworkConnectivityObserver(appContext)

    val tripRepository: TripRepository = TripRepository(
        appContext = appContext,
        tripDao = tripDao,
        directionsApiService = directionsApiService,
        firestoreDataSource = firestoreTripDataSource,
        calendarSyncManager = calendarSyncManager,
        reminderScheduler = reminderScheduler
    )
}

class RuteKuApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)

        // Sync AppCompat night mode with user preference
        appScope.launch {
            container.preferencesDataStore.preferencesFlow
                .map { it.themeMode }
                .distinctUntilChanged()
                .collect { mode ->
                    val nightMode = when (mode) {
                        ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                        ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                        ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
                    }
                    AppCompatDelegate.setDefaultNightMode(nightMode)
                }
        }

        // Trigger cloud auto-sync automatically whenever internet connectivity returns
        appScope.launch {
            container.networkObserver.observeIsOnline().collect { online ->
                if (online && container.firestoreTripDataSource.currentUserIdOrNull() != null) {
                    CloudSyncWorker.enqueue(this@RuteKuApplication)
                }
            }
        }
    }
}
