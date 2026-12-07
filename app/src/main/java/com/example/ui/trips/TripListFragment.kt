package com.example.ui.trips

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TripOrigin
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.R
import com.example.RuteKuApplication
import com.example.data.local.TripRouteEntity
import com.example.ui.components.CountdownPill
import com.example.ui.components.SyncBadge
import com.example.ui.components.createThemedComposeView
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InkDark
import com.example.ui.viewmodel.TripFilter
import com.example.ui.viewmodel.TripFormatters
import com.example.ui.viewmodel.TripListUiContent
import com.example.ui.viewmodel.TripListViewModel
import com.example.ui.viewmodel.UiState

class TripListFragment : Fragment() {

    private val viewModel: TripListViewModel by viewModels {
        val container = (requireContext().applicationContext as RuteKuApplication).container
        TripListViewModel.Factory(container.tripRepository, container.networkObserver)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return createThemedComposeView(requireContext()) {
            TripListScreen()
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun TripListScreen() {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
        val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }
        var tripPendingDelete by remember { mutableStateOf<TripRouteEntity?>(null) }

        LaunchedEffect(snackbarMsg) {
            if (!snackbarMsg.isNullOrBlank()) {
                snackbarHostState.showSnackbar(snackbarMsg!!)
                viewModel.clearMessage()
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { (activity as? MainActivity)?.openTripPlanner(null) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_trip_fab")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Buat Rencana Rute"
                    )
                }
            }
        ) { innerPadding ->
            when (val state = uiState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                is UiState.Success -> {
                    TripListContent(
                        content = state.data,
                        isSyncing = isSyncing,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        onDeleteRequest = { tripPendingDelete = it }
                    )
                }
            }
        }

        val toDelete = tripPendingDelete
        if (toDelete != null) {
            AlertDialog(
                onDismissRequest = { tripPendingDelete = null },
                title = { Text("Hapus Rute?") },
                text = { Text("Rute \"${toDelete.title}\" dan pengingatnya akan dihapus.") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteTrip(toDelete)
                            tripPendingDelete = null
                        },
                        modifier = Modifier.testTag("confirm_delete_trip_button")
                    ) {
                        Text("Hapus")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { tripPendingDelete = null }) {
                        Text("Batal")
                    }
                }
            )
        }
    }

    @Composable
    private fun TripListContent(
        content: TripListUiContent,
        isSyncing: Boolean,
        modifier: Modifier = Modifier,
        onDeleteRequest: (TripRouteEntity) -> Unit
    ) {
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                // Header Summary Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Rencana Rute",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiary,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "${content.upcomingCount} aktif",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = InkDark,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = when {
                                    content.signedInEmail != null && content.isOnline ->
                                        "Cloud Sync aktif · ${content.signedInEmail}"
                                    content.signedInEmail != null ->
                                        "Mode Offline · Menunggu koneksi untuk sync"
                                    else ->
                                        "Mode Offline Room · Ketuk Pengaturan untuk login"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (content.signedInEmail != null) {
                            IconButton(
                                onClick = { viewModel.syncNow() },
                                enabled = !isSyncing,
                                modifier = Modifier.testTag("sync_now_button")
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Sync,
                                        contentDescription = "Sinkronkan Sekarang",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = content.searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = { Text("Cari rute, asal, atau tujuan...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Cari"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_trips_input")
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TripFilter.entries) { filterOption ->
                        val selected = content.filter == filterOption
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setFilter(filterOption) },
                            label = { Text(filterOption.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("filter_chip_${filterOption.name.lowercase()}")
                        )
                    }
                }
            }

            if (content.trips.isEmpty()) {
                item {
                    EmptyTripsState(
                        hasAnyTrips = content.totalCount > 0,
                        onCreateTrip = { (activity as? MainActivity)?.openTripPlanner(null) }
                    )
                }
            } else {
                items(
                    items = content.trips,
                    key = { it.id }
                ) { trip ->
                    TripRouteCard(
                        trip = trip,
                        hasUser = content.signedInEmail != null,
                        onClick = { (activity as? MainActivity)?.openRouteDetail(trip.id) },
                        onToggleComplete = { viewModel.toggleCompleted(trip) },
                        onDelete = { onDeleteRequest(trip) }
                    )
                }
            }
        }
    }

    @Composable
    private fun TripRouteCard(
        trip: TripRouteEntity,
        hasUser: Boolean,
        onClick: () -> Unit,
        onToggleComplete: () -> Unit,
        onDelete: () -> Unit
    ) {
        val countdown = remember(trip.departureTimeMillis, trip.completed) {
            TripFormatters.formatDeadlineCountdown(trip.departureTimeMillis, trip.completed)
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onClick)
                .testTag("trip_card_${trip.id}"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(
                width = 1.dp,
                color = if (trip.completed) {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                }
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                    CountdownPill(status = countdown)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SyncBadge(syncStatus = trip.syncStatus, hasUser = hasUser)
                        IconButton(
                            onClick = onToggleComplete,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("toggle_complete_${trip.id}")
                        ) {
                            Icon(
                                imageVector = if (trip.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = if (trip.completed) "Tandai Aktif" else "Tandai Selesai",
                                tint = if (trip.completed) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("delete_trip_${trip.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Hapus Rute",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Text(
                    text = trip.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        textDecoration = if (trip.completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.TripOrigin,
                            contentDescription = "Asal",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = trip.originName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Place,
                            contentDescription = "Tujuan",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = trip.destinationName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = TripFormatters.formatDateTime(trip.departureTimeMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (trip.distanceMeters > 0L) {
                            Text(
                                text = "${TripFormatters.formatDistance(trip.distanceMeters)} · ${TripFormatters.formatDuration(trip.durationSeconds)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (trip.reminderMinutesBefore > 0) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Pengingat aktif",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (trip.calendarSynced) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = "Tersinkron ke kalender",
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun EmptyTripsState(
        hasAnyTrips: Boolean,
        onCreateTrip: () -> Unit
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_trips),
                    contentDescription = "Belum ada rute perjalanan",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Text(
                    text = if (hasAnyTrips) "Tidak ada rute yang cocok" else "Belum ada rencana rute",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (hasAnyTrips) {
                        "Ubah kata kunci pencarian atau pilih filter lain."
                    } else {
                        "Tambahkan rute asal ke tujuan beserta deadline keberangkatan agar KANCANI mengingatkan Anda tepat waktu."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!hasAnyTrips) {
                    Button(
                        onClick = onCreateTrip,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("empty_state_create_trip_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Buat Rute Pertama",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buat Rute Pertama")
                    }
                }
            }
        }
    }
}
