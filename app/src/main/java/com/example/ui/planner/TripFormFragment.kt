package com.example.ui.planner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TripOrigin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import com.example.BuildConfig
import com.example.notification.NotificationHelper
import com.example.ui.components.InfoBanner
import com.example.ui.components.createThemedComposeView
import com.example.ui.viewmodel.LocationTargetField
import com.example.ui.viewmodel.TripFormatters
import com.example.ui.viewmodel.TripPlannerViewModel
import java.util.Calendar
import java.util.TimeZone

class TripFormFragment : Fragment() {

    private val viewModel: TripPlannerViewModel by activityViewModels {
        (requireActivity() as TripPlannerActivity).plannerViewModelFactory()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return createThemedComposeView(requireContext()) {
            TripFormScreen()
        }
    }

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
    @Composable
    private fun TripFormScreen() {
        val context = LocalContext.current
        val state by viewModel.state.collectAsStateWithLifecycle()

        var showDatePicker by remember { mutableStateOf(false) }
        var showTimePicker by remember { mutableStateOf(false) }

        LaunchedEffect(state.savedTripId) {
            if (state.savedTripId != null) {
                activity?.finish()
            }
        }

        val locationPermLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { perms ->
            val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (granted) {
                viewModel.fetchCurrentGpsAsOrigin()
            }
        }

        val calendarPermLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { perms ->
            val granted = perms[Manifest.permission.READ_CALENDAR] == true &&
                perms[Manifest.permission.WRITE_CALENDAR] == true
            viewModel.updateSyncToCalendar(granted)
        }

        val notifPermLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { _ ->
            viewModel.saveTrip()
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (state.editingTripId == null) "Buat Rencana Rute" else "Ubah Rencana Rute",
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { activity?.finish() },
                            modifier = Modifier.testTag("planner_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali"
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!state.errorMessage.isNullOrBlank()) {
                    item {
                        InfoBanner(
                            text = state.errorMessage!!,
                            accentColor = MaterialTheme.colorScheme.error
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = state.title,
                        onValueChange = viewModel::updateTitle,
                        label = { Text("Judul Perjalanan") },
                        placeholder = { Text("Contoh: Meeting Kantor SCBD") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trip_title_input")
                    )
                }

                // Origin Section
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = state.originName,
                                onValueChange = viewModel::updateOriginName,
                                label = { Text("Lokasi Asal") },
                                placeholder = { Text("Masukkan alamat atau titik berangkat") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.TripOrigin,
                                        contentDescription = "Asal",
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { viewModel.geocodeOriginText() },
                                        modifier = Modifier.testTag("geocode_origin_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = "Cari Alamat Asal"
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("origin_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val hasFine = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.ACCESS_FINE_LOCATION
                                        ) == PackageManager.PERMISSION_GRANTED
                                        val hasCoarse = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasFine || hasCoarse) {
                                            viewModel.fetchCurrentGpsAsOrigin()
                                        } else {
                                            locationPermLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                    },
                                    enabled = !state.isLoadingLocation,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("use_current_location_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MyLocation,
                                        contentDescription = "Lokasi Saat Ini",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Lokasi Saat Ini", style = MaterialTheme.typography.labelMedium)
                                }

                                OutlinedButton(
                                    onClick = {
                                        (activity as? TripPlannerActivity)?.openLocationPicker(LocationTargetField.ORIGIN)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pick_origin_map_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Map,
                                        contentDescription = "Pilih di Peta",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pilih di Peta", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                // Destination Section
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = state.destinationName,
                                onValueChange = viewModel::updateDestinationName,
                                label = { Text("Lokasi Tujuan") },
                                placeholder = { Text("Masukkan alamat atau tempat tujuan") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Place,
                                        contentDescription = "Tujuan",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { viewModel.geocodeDestinationText() },
                                        modifier = Modifier.testTag("geocode_destination_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = "Cari Alamat Tujuan"
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("destination_input")
                            )

                            OutlinedButton(
                                onClick = {
                                    (activity as? TripPlannerActivity)?.openLocationPicker(LocationTargetField.DESTINATION)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pick_destination_map_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Map,
                                    contentDescription = "Pilih Tujuan di Google Maps",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Pilih Titik Tujuan di Peta")
                            }
                        }
                    }
                }

                // Live Route Estimation Preview
                item {
                    AnimatedVisibility(visible = state.distanceMeters > 0L || state.isCalculatingRoute) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.DirectionsCar,
                                        contentDescription = "Estimasi Rute",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = if (state.isCalculatingRoute) {
                                                "Menghitung rute..."
                                            } else {
                                                "${TripFormatters.formatDistance(state.distanceMeters)} · ${TripFormatters.formatDuration(state.durationSeconds)}"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = if (state.isGoogleDirections) {
                                                "Rute presisi via Google Directions API"
                                            } else {
                                                "Estimasi jarak & waktu offline"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                                if (state.isCalculatingRoute) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                }

                if (BuildConfig.MAPS_API_KEY == "YOUR_GOOGLE_MAPS_API_KEY" || BuildConfig.MAPS_API_KEY.isBlank()) {
                    item {
                        InfoBanner(
                            text = "Tips: Tambahkan MAPS_API_KEY pada panel Secrets di AI Studio agar rute polilin jalan raya Google Maps aktif penuh."
                        )
                    }
                }

                // Date & Time Picker Section (Departure Deadline)
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Deadline Waktu Keberangkatan",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = TripFormatters.formatDateTime(state.departureTimeMillis),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showDatePicker = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pick_date_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CalendarToday,
                                        contentDescription = "Pilih Tanggal",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pilih Tanggal")
                                }
                                OutlinedButton(
                                    onClick = { showTimePicker = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pick_time_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = "Pilih Jam",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pilih Jam")
                                }
                            }
                        }
                    }
                }

                // Reminder Lead Time Chips
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = "Pengingat Sebelum Berangkat",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Pengingat Sebelum Berangkat",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            val options = listOf(
                                15 to "15 mnt",
                                30 to "30 mnt",
                                60 to "1 jam",
                                120 to "2 jam",
                                -1 to "Nonaktif"
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                options.forEach { (mins, label) ->
                                    FilterChip(
                                        selected = state.reminderMinutesBefore == mins,
                                        onClick = { viewModel.updateReminderMinutes(mins) },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.testTag("reminder_chip_$mins")
                                    )
                                }
                            }
                        }
                    }
                }

                // Calendar Sync Toggle & Notes
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sinkronkan ke Kalender Perangkat",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Tambahkan jadwal keberangkatan ke aplikasi Kalender",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.syncToCalendar,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        val hasRead = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.READ_CALENDAR
                                        ) == PackageManager.PERMISSION_GRANTED
                                        val hasWrite = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.WRITE_CALENDAR
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasRead && hasWrite) {
                                            viewModel.updateSyncToCalendar(true)
                                        } else {
                                            calendarPermLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.READ_CALENDAR,
                                                    Manifest.permission.WRITE_CALENDAR
                                                )
                                            )
                                        }
                                    } else {
                                        viewModel.updateSyncToCalendar(false)
                                    }
                                },
                                modifier = Modifier.testTag("trip_calendar_sync_switch")
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = state.notes,
                        onValueChange = viewModel::updateNotes,
                        label = { Text("Catatan Tambahan (Opsional)") },
                        placeholder = { Text("Contoh: Lewat tol dalam kota, bawa kartu e-toll") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trip_notes_input")
                    )
                }

                item {
                    Button(
                        onClick = {
                            val needsNotifPerm = state.reminderMinutesBefore >= 0 &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            val formLooksFilled = state.title.isNotBlank() &&
                                state.originName.isNotBlank() &&
                                state.destinationName.isNotBlank()
                            if (formLooksFilled && needsNotifPerm) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.saveTrip()
                            }
                        },
                        enabled = !state.isSaving,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_trip_button")
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Simpan Rute",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.editingTripId == null) "Simpan Rencana Rute" else "Perbarui Rencana Rute",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        if (showDatePicker) {
            val currentCal = Calendar.getInstance().apply { timeInMillis = state.departureTimeMillis }
            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(
                    currentCal.get(Calendar.YEAR),
                    currentCal.get(Calendar.MONTH),
                    currentCal.get(Calendar.DAY_OF_MONTH)
                )
            }
            val datePickerState = rememberDatePickerState(initialSelectedDateMillis = utcCal.timeInMillis)
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    Button(
                        onClick = {
                            val selectedUtc = datePickerState.selectedDateMillis
                            if (selectedUtc != null) {
                                val pickedUtcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                    timeInMillis = selectedUtc
                                }
                                val merged = Calendar.getInstance().apply {
                                    timeInMillis = state.departureTimeMillis
                                    set(Calendar.YEAR, pickedUtcCal.get(Calendar.YEAR))
                                    set(Calendar.MONTH, pickedUtcCal.get(Calendar.MONTH))
                                    set(Calendar.DAY_OF_MONTH, pickedUtcCal.get(Calendar.DAY_OF_MONTH))
                                }
                                viewModel.updateDepartureTime(merged.timeInMillis)
                            }
                            showDatePicker = false
                        },
                        modifier = Modifier.testTag("confirm_date_button")
                    ) {
                        Text("Pilih")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("Batal")
                    }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }

        if (showTimePicker) {
            val currentCal = Calendar.getInstance().apply { timeInMillis = state.departureTimeMillis }
            val timePickerState = rememberTimePickerState(
                initialHour = currentCal.get(Calendar.HOUR_OF_DAY),
                initialMinute = currentCal.get(Calendar.MINUTE),
                is24Hour = true
            )
            AlertDialog(
                onDismissRequest = { showTimePicker = false },
                title = { Text("Pilih Jam Keberangkatan") },
                text = { TimePicker(state = timePickerState) },
                confirmButton = {
                    Button(
                        onClick = {
                            val merged = Calendar.getInstance().apply {
                                timeInMillis = state.departureTimeMillis
                                set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                                set(Calendar.MINUTE, timePickerState.minute)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            viewModel.updateDepartureTime(merged.timeInMillis)
                            showTimePicker = false
                        },
                        modifier = Modifier.testTag("confirm_time_button")
                    ) {
                        Text("Simpan Jam")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showTimePicker = false }) {
                        Text("Batal")
                    }
                }
            )
        }
    }
}
