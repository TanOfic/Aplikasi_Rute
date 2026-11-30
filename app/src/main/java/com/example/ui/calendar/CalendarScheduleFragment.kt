package com.example.ui.calendar

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.RuteKuApplication
import com.example.data.local.TripRouteEntity
import com.example.ui.components.CountdownPill
import com.example.ui.components.createThemedComposeView
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InkDark
import com.example.ui.viewmodel.TripFormatters
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CalendarScheduleFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return createThemedComposeView(requireContext()) {
            CalendarScheduleScreen()
        }
    }

    @Composable
    private fun CalendarScheduleScreen() {
        val context = LocalContext.current
        val container = (context.applicationContext as RuteKuApplication).container
        val trips by container.tripRepository.observeTrips()
            .collectAsStateWithLifecycle(initialValue = emptyList())

        val scope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }

        val todayCal = remember { Calendar.getInstance() }
        var displayYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
        var displayMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
        var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

        var pendingSyncTrip by remember { mutableIntStateOf(0) }
        val calendarPermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { perms ->
            val granted = perms[Manifest.permission.READ_CALENDAR] == true &&
                perms[Manifest.permission.WRITE_CALENDAR] == true
            scope.launch {
                if (granted) {
                    var count = 0
                    trips.filter { !it.completed }.forEach { t ->
                        if (container.tripRepository.syncSingleTripToDeviceCalendar(t)) count++
                    }
                    snackbarHostState.showSnackbar("Berhasil menyinkronkan $count jadwal ke Kalender perangkat")
                } else {
                    snackbarHostState.showSnackbar("Izin kalender ditolak. Gunakan tombol Buka Kalender untuk ekspor manual.")
                }
            }
        }

        val monthCal = remember(displayYear, displayMonth) {
            Calendar.getInstance().apply {
                set(Calendar.YEAR, displayYear)
                set(Calendar.MONTH, displayMonth)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }
        val monthTitle = remember(displayYear, displayMonth) {
            SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(monthCal.time)
                .replaceFirstChar { it.uppercase() }
        }
        val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOffset = (monthCal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7

        val tripsOnSelectedDay = remember(trips, selectedDateMillis) {
            trips.filter { TripFormatters.isSameDay(it.departureTimeMillis, selectedDateMillis) }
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Kalender Perjalanan",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Pantau deadline jadwal & sinkronkan ke perangkat",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            val hasRead = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.READ_CALENDAR
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasWrite = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.WRITE_CALENDAR
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasRead && hasWrite) {
                                scope.launch {
                                    var syncedCount = 0
                                    trips.filter { !it.completed }.forEach { t ->
                                        if (container.tripRepository.syncSingleTripToDeviceCalendar(t)) {
                                            syncedCount++
                                        }
                                    }
                                    snackbarHostState.showSnackbar(
                                        "$syncedCount jadwal aktif disinkronkan ke Kalender perangkat"
                                    )
                                }
                            } else {
                                calendarPermissionLauncher.launch(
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
                            .height(48.dp)
                            .testTag("sync_all_calendar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EventAvailable,
                            contentDescription = "Sinkron ke Kalender Perangkat",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sinkronkan Semua ke Kalender Perangkat")
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (displayMonth == 0) {
                                            displayMonth = 11
                                            displayYear -= 1
                                        } else {
                                            displayMonth -= 1
                                        }
                                    },
                                    modifier = Modifier.testTag("prev_month_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Bulan Sebelumnya"
                                    )
                                }
                                Text(
                                    text = monthTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(
                                    onClick = {
                                        if (displayMonth == 11) {
                                            displayMonth = 0
                                            displayYear += 1
                                        } else {
                                            displayMonth += 1
                                        }
                                    },
                                    modifier = Modifier.testTag("next_month_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Bulan Berikutnya"
                                    )
                                }
                            }

                            val dayHeaders = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
                            Row(modifier = Modifier.fillMaxWidth()) {
                                dayHeaders.forEach { d ->
                                    Text(
                                        text = d,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            val totalCells = firstDayOffset + daysInMonth
                            val rows = (totalCells + 6) / 7
                            for (row in 0 until rows) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    for (col in 0 until 7) {
                                        val cellIndex = row * 7 + col
                                        val dayNum = cellIndex - firstDayOffset + 1
                                        if (dayNum in 1..daysInMonth) {
                                            val cellCal = Calendar.getInstance().apply {
                                                set(displayYear, displayMonth, dayNum, 12, 0, 0)
                                                set(Calendar.MILLISECOND, 0)
                                            }
                                            val cellMillis = cellCal.timeInMillis
                                            val isSelected = TripFormatters.isSameDay(cellMillis, selectedDateMillis)
                                            val isToday = TripFormatters.isSameDay(cellMillis, System.currentTimeMillis())
                                            val dayTrips = trips.filter { TripFormatters.isSameDay(it.departureTimeMillis, cellMillis) }
                                            val hasActive = dayTrips.any { !it.completed }
                                            val hasCompleted = dayTrips.isNotEmpty() && dayTrips.all { it.completed }

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .padding(2.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            isSelected -> MaterialTheme.colorScheme.primary
                                                            isToday -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
                                                            else -> Color.Transparent
                                                        }
                                                    )
                                                    .clickable { selectedDateMillis = cellMillis }
                                                    .testTag("calendar_day_$dayNum"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = dayNum.toString(),
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                                        ),
                                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (hasActive || hasCompleted) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(6.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    when {
                                                                        isSelected -> MaterialTheme.colorScheme.tertiary
                                                                        hasActive -> MaterialTheme.colorScheme.primary
                                                                        else -> EmeraldSuccess
                                                                    }
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            Spacer(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Jadwal ${TripFormatters.formatDateOnly(selectedDateMillis)}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (tripsOnSelectedDay.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = "Tidak ada jadwal",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "Tidak ada rencana keberangkatan pada tanggal ini.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(tripsOnSelectedDay, key = { it.id }) { trip ->
                        CalendarTripCard(
                            trip = trip,
                            onOpenDetail = { (activity as? MainActivity)?.openRouteDetail(trip.id) },
                            onExportViaIntent = {
                                val intent = container.calendarSyncManager.buildCalendarInsertIntent(trip)
                                runCatching { context.startActivity(intent) }
                            }
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun CalendarTripCard(
        trip: TripRouteEntity,
        onOpenDetail: () -> Unit,
        onExportViaIntent: () -> Unit
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onOpenDetail)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = TripFormatters.formatTimeOnly(trip.departureTimeMillis),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    CountdownPill(
                        status = TripFormatters.formatDeadlineCountdown(
                            trip.departureTimeMillis,
                            trip.completed
                        )
                    )
                }

                Text(
                    text = trip.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${trip.originName} → ${trip.destinationName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Status kalender",
                            tint = if (trip.calendarSynced) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (trip.calendarSynced) "Tersinkron Kalender" else "Kalender In-App",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (trip.calendarSynced) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = onExportViaIntent,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInNew,
                            contentDescription = "Buka di Kalender",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Buka Kalender", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
