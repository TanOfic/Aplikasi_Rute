package com.example.ui.detail

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TripOrigin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.RuteKuApplication
import com.example.data.local.TripRouteEntity
import com.example.ui.components.CountdownPill
import com.example.ui.components.SyncBadge
import com.example.ui.components.createThemedComposeView
import com.example.ui.viewmodel.RouteDetailViewModel
import com.example.ui.viewmodel.TripFormatters
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class RouteTimelineFragment : Fragment() {

    private val viewModel: RouteDetailViewModel by activityViewModels {
        (requireActivity() as RouteDetailActivity).detailViewModelFactory()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return createThemedComposeView(requireContext()) {
            RouteTimelineScreen()
        }
    }

    @Composable
    private fun RouteTimelineScreen() {
        val context = LocalContext.current
        val container = (context.applicationContext as RuteKuApplication).container
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val msg by viewModel.message.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }
        var showDeleteConfirm by remember { mutableStateOf(false) }

        LaunchedEffect(msg) {
            if (!msg.isNullOrBlank()) {
                snackbarHostState.showSnackbar(msg!!)
                viewModel.clearMessage()
            }
        }

        val currentTrip: TripRouteEntity? = (uiState as? UiState.Success)?.data?.trip

        val calendarPermLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { perms ->
            val granted = perms[Manifest.permission.READ_CALENDAR] == true &&
                perms[Manifest.permission.WRITE_CALENDAR] == true
            val trip = currentTrip ?: return@rememberLauncherForActivityResult
            if (granted) {
                viewModel.syncToDeviceCalendar(trip)
            } else {
                val intent = container.calendarSyncManager.buildCalendarInsertIntent(trip)
                runCatching { context.startActivity(intent) }
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            when (val state = uiState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(text = state.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    val trip = state.data.trip
                    val hasUser = Firebase.auth.currentUser != null

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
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
                                        CountdownPill(
                                            status = TripFormatters.formatDeadlineCountdown(
                                                trip.departureTimeMillis,
                                                trip.completed
                                            )
                                        )
                                        SyncBadge(syncStatus = trip.syncStatus, hasUser = hasUser)
                                    }

                                    Text(
                                        text = trip.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = "Deadline Keberangkatan",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Berangkat: ${TripFormatters.formatDateTime(trip.departureTimeMillis)}",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.NotificationsActive,
                                            contentDescription = "Pengingat",
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (trip.reminderMinutesBefore > 0) {
                                                "Pengingat: ${trip.reminderMinutesBefore} menit sebelum berangkat"
                                            } else {
                                                "Pengingat tidak aktif"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Origin -> Destination Details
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
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Filled.TripOrigin,
                                            contentDescription = "Lokasi Asal",
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.padding(top = 2.dp).size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text("Titik Asal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(trip.originName, style = MaterialTheme.typography.bodyLarge)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Filled.Place,
                                            contentDescription = "Lokasi Tujuan",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(top = 2.dp).size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text("Titik Tujuan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(trip.destinationName, style = MaterialTheme.typography.bodyLarge)
                                        }
                                    }
                                    if (!trip.notes.isNullOrBlank()) {
                                        Text(
                                            text = "Catatan: ${trip.notes}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Action Buttons
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { viewModel.toggleCompleted(trip) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("detail_toggle_complete_button")
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = "Status Selesai", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (trip.completed) "Aktifkan Kembali Perjalanan" else "Tandai Perjalanan Selesai")
                                }

                                OutlinedButton(
                                    onClick = {
                                        val hasRead = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.READ_CALENDAR
                                        ) == PackageManager.PERMISSION_GRANTED
                                        val hasWrite = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.WRITE_CALENDAR
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasRead && hasWrite) {
                                            viewModel.syncToDeviceCalendar(trip)
                                        } else {
                                            calendarPermLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.READ_CALENDAR,
                                                    Manifest.permission.WRITE_CALENDAR
                                                )
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("detail_sync_calendar_button")
                                ) {
                                    Icon(Icons.Filled.CalendarMonth, contentDescription = "Sinkron Kalender", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (trip.calendarSynced) "Perbarui di Kalender Perangkat" else "Sinkronkan ke Kalender Perangkat")
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { (activity as? RouteDetailActivity)?.openEditTrip() },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("detail_edit_trip_button")
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Ubah", modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ubah Rute")
                                    }

                                    Button(
                                        onClick = { showDeleteConfirm = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("detail_delete_trip_button")
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Hapus", modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Hapus")
                                    }
                                }
                            }
                        }
                    }

                    if (showDeleteConfirm) {
                        AlertDialog(
                            onDismissRequest = { showDeleteConfirm = false },
                            title = { Text("Hapus Rute Ini?") },
                            text = { Text("Rute \"${trip.title}\" akan dihapus secara permanen.") },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showDeleteConfirm = false
                                        viewModel.deleteTrip(trip) {
                                            activity?.finish()
                                        }
                                    },
                                    modifier = Modifier.testTag("detail_confirm_delete_button")
                                ) {
                                    Text("Hapus")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showDeleteConfirm = false }) {
                                    Text("Batal")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
