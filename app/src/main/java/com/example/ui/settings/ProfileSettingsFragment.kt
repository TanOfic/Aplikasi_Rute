package com.example.ui.settings

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.RuteKuApplication
import com.example.auth.GoogleAuthHelper
import com.example.data.local.ThemeMode
import com.example.notification.NotificationHelper
import com.example.sync.CloudSyncWorker
import com.example.ui.components.createThemedComposeView
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

class ProfileSettingsFragment : Fragment() {

    private val viewModel: SettingsViewModel by viewModels {
        val container = (requireContext().applicationContext as RuteKuApplication).container
        SettingsViewModel.Factory(
            container.preferencesDataStore,
            container.reminderScheduler,
            container.tripRepository,
            container.networkObserver
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return createThemedComposeView(requireContext()) {
            ProfileSettingsScreen()
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ProfileSettingsScreen() {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
        val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }

        var isSigningIn by remember { mutableStateOf(false) }
        var showDailyTimeDialog by remember { mutableStateOf(false) }

        val notificationPermLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                viewModel.updateDailyReminder(
                    enabled = true,
                    hour = state.preferences.dailyReminderHour,
                    minute = state.preferences.dailyReminderMinute
                )
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar("Izin notifikasi diperlukan untuk pengingat harian")
                }
            }
        }

        LaunchedEffect(statusMsg) {
            if (!statusMsg.isNullOrBlank()) {
                snackbarHostState.showSnackbar(statusMsg!!)
                viewModel.clearMessage()
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = "Akun & Pengaturan",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                // Account & Cloud Sync Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = "Akun Google",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    val user = state.currentUser
                                    Text(
                                        text = user?.displayName ?: "Mode Offline (Room)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = user?.email ?: "Masuk dengan Google untuk sinkronisasi otomatis ke Cloud Firestore",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (state.currentUser == null) {
                                Button(
                                    onClick = {
                                        val act = activity ?: return@Button
                                        isSigningIn = true
                                        scope.launch {
                                            when (val res = GoogleAuthHelper.signInWithGoogleInteractive(act)) {
                                                is GoogleAuthHelper.AuthResult.Success -> {
                                                    isSigningIn = false
                                                    CloudSyncWorker.enqueue(context)
                                                    snackbarHostState.showSnackbar("Berhasil masuk. Sinkronisasi cloud dimulai.")
                                                }
                                                is GoogleAuthHelper.AuthResult.Cancelled -> {
                                                    isSigningIn = false
                                                }
                                                is GoogleAuthHelper.AuthResult.Error -> {
                                                    isSigningIn = false
                                                    snackbarHostState.showSnackbar(res.message)
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isSigningIn,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_google_sign_in_button")
                                ) {
                                    if (isSigningIn) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Login,
                                            contentDescription = "Masuk dengan Google",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Masuk dengan Google")
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.CloudSync,
                                            contentDescription = "Status Cloud Sync",
                                            tint = if (state.isOnline) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (state.isOnline) "Online · Sinkronisasi Otomatis" else "Offline · Menunggu Koneksi",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Sinkronisasi Otomatis Saat Online",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Switch(
                                        checked = state.preferences.autoCloudSyncEnabled,
                                        onCheckedChange = { viewModel.setAutoCloudSync(it) },
                                        modifier = Modifier.testTag("auto_cloud_sync_switch")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.syncCloudNow() },
                                        enabled = !isSyncing,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("settings_sync_now_button")
                                    ) {
                                        if (isSyncing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.Sync,
                                                contentDescription = "Sinkronkan Sekarang",
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Sinkronkan")
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.signOut(context) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("settings_sign_out_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Logout,
                                            contentDescription = "Keluar",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Keluar")
                                    }
                                }
                            }
                        }
                    }
                }

                // Dark Mode Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.DarkMode,
                                    contentDescription = "Mode Gelap",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Mode Tampilan (Siang / Malam)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    ThemeMode.SYSTEM to "Sistem",
                                    ThemeMode.LIGHT to "Terang",
                                    ThemeMode.DARK to "Gelap"
                                ).forEach { (mode, label) ->
                                    FilterChip(
                                        selected = state.preferences.themeMode == mode,
                                        onClick = { viewModel.setThemeMode(mode) },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("theme_chip_${mode.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Daily Reminder Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = "Pengingat Harian",
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Notifikasi Pengingat Harian",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Ringkasan jadwal harian otomatis",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = state.preferences.dailyReminderEnabled,
                                    onCheckedChange = { enabled ->
                                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !NotificationHelper.hasNotificationPermission(context)
                                        ) {
                                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            viewModel.updateDailyReminder(
                                                enabled = enabled,
                                                hour = state.preferences.dailyReminderHour,
                                                minute = state.preferences.dailyReminderMinute
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("daily_reminder_switch")
                                )
                            }

                            OutlinedButton(
                                onClick = { showDailyTimeDialog = true },
                                enabled = state.preferences.dailyReminderEnabled,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pick_daily_reminder_time_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = "Atur Jam Pengingat",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Atur Jam Pengingat: %02d:%02d".format(
                                        state.preferences.dailyReminderHour,
                                        state.preferences.dailyReminderMinute
                                    )
                                )
                            }
                        }
                    }
                }

                // Auto Calendar Sync Default Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = "Sinkron Kalender",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Otomatis Sinkron ke Kalender",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Aktifkan opsi kalender saat membuat rute baru",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = state.preferences.autoCalendarSyncEnabled,
                                onCheckedChange = { viewModel.setAutoCalendarSync(it) },
                                modifier = Modifier.testTag("auto_calendar_sync_switch")
                            )
                        }
                    }
                }
            }
        }

        if (showDailyTimeDialog) {
            val timeState = rememberTimePickerState(
                initialHour = state.preferences.dailyReminderHour,
                initialMinute = state.preferences.dailyReminderMinute,
                is24Hour = true
            )
            AlertDialog(
                onDismissRequest = { showDailyTimeDialog = false },
                title = { Text("Atur Jam Pengingat Harian") },
                text = { TimePicker(state = timeState) },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.updateDailyReminder(
                                enabled = true,
                                hour = timeState.hour,
                                minute = timeState.minute
                            )
                            showDailyTimeDialog = false
                        },
                        modifier = Modifier.testTag("confirm_daily_time_button")
                    ) {
                        Text("Simpan")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDailyTimeDialog = false }) {
                        Text("Batal")
                    }
                }
            )
        }
    }
}
