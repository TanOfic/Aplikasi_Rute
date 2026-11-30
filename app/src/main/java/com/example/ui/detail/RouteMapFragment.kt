package com.example.ui.detail

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.example.data.remote.PolylineDecoder
import com.example.ui.components.CountdownPill
import com.example.ui.components.InteractiveFallbackRouteMap
import com.example.ui.components.MapsAvailabilityHelper
import com.example.ui.components.createThemedComposeView
import com.example.ui.theme.RedOrangePrimary
import com.example.ui.theme.YellowPunk
import com.example.ui.viewmodel.RouteDetailContent
import com.example.ui.viewmodel.RouteDetailViewModel
import com.example.ui.viewmodel.TripFormatters
import com.example.ui.viewmodel.UiState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.Dash
import com.google.android.gms.maps.model.Gap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState

class RouteMapFragment : Fragment() {

    private val viewModel: RouteDetailViewModel by activityViewModels {
        (requireActivity() as RouteDetailActivity).detailViewModelFactory()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return createThemedComposeView(requireContext()) {
            RouteMapScreen()
        }
    }

    @Composable
    private fun RouteMapScreen() {
        val context = LocalContext.current
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val isTracking by viewModel.isLocationTracking.collectAsStateWithLifecycle()

        var hasLocationPerm by remember {
            mutableStateOf(
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context, Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
            )
        }

        val permLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { perms ->
            val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            hasLocationPerm = granted
            if (granted) {
                viewModel.startLocationUpdates()
            }
        }

        DisposableEffect(hasLocationPerm) {
            if (hasLocationPerm) {
                viewModel.startLocationUpdates()
            }
            onDispose {
                viewModel.stopLocationUpdates()
            }
        }

        when (val state = uiState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(text = state.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                RouteMapContent(
                    content = state.data,
                    isTracking = isTracking,
                    hasLocationPerm = hasLocationPerm,
                    onRequestLocationUpdates = {
                        permLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                )
            }
        }
    }

    @Composable
    private fun RouteMapContent(
        content: RouteDetailContent,
        isTracking: Boolean,
        hasLocationPerm: Boolean,
        onRequestLocationUpdates: () -> Unit
    ) {
        val context = LocalContext.current
        val trip = content.trip
        val mapsAvailability = remember(context) {
            MapsAvailabilityHelper.checkAndInit(context)
        }

        val originLatLng = remember(trip.id, trip.originLat, trip.originLng) {
            LatLng(trip.originLat, trip.originLng)
        }
        val destLatLng = remember(trip.id, trip.destinationLat, trip.destinationLng) {
            LatLng(trip.destinationLat, trip.destinationLng)
        }
        val routePoints = remember(trip.encodedPolyline, originLatLng, destLatLng) {
            val decoded = trip.encodedPolyline?.let { PolylineDecoder.decode(it) }.orEmpty()
            if (decoded.size >= 2) decoded else listOf(originLatLng, destLatLng)
        }
        val isDashedFallback = trip.encodedPolyline.isNullOrBlank()

        val cameraPositionState = rememberCameraPositionState {
            position = CameraPosition.fromLatLngZoom(originLatLng, 12f)
        }
        var mapLoaded by remember { mutableStateOf(false) }

        val originMarkerState = remember { MarkerState(position = originLatLng) }
        val destMarkerState = remember { MarkerState(position = destLatLng) }
        LaunchedEffect(originLatLng) { originMarkerState.position = originLatLng }
        LaunchedEffect(destLatLng) { destMarkerState.position = destLatLng }

        LaunchedEffect(mapLoaded, originLatLng, destLatLng) {
            if (!mapLoaded || !mapsAvailability.isGoogleMapsReady) return@LaunchedEffect
            runCatching {
                if (originLatLng == destLatLng) {
                    cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(originLatLng, 14f))
                } else {
                    val bounds = LatLngBounds.builder()
                        .include(originLatLng)
                        .include(destLatLng)
                        .build()
                    cameraPositionState.move(CameraUpdateFactory.newLatLngBounds(bounds, 130))
                }
            }
        }

        val enableMyLocation = isTracking && hasLocationPerm

        Box(modifier = Modifier.fillMaxSize()) {
            if (mapsAvailability.isGoogleMapsReady) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    properties = MapProperties(isMyLocationEnabled = enableMyLocation),
                    uiSettings = MapUiSettings(
                        zoomControlsEnabled = true,
                        myLocationButtonEnabled = enableMyLocation
                    ),
                    onMapLoaded = { mapLoaded = true }
                ) {
                    Marker(
                        state = originMarkerState,
                        title = "Asal: ${trip.originName}",
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_YELLOW)
                    )
                    Marker(
                        state = destMarkerState,
                        title = "Tujuan: ${trip.destinationName}",
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE)
                    )
                    Polyline(
                        points = routePoints,
                        color = RedOrangePrimary,
                        width = 12f,
                        pattern = if (isDashedFallback) listOf(Dash(22f), Gap(12f)) else null
                    )
                }
            } else {
                InteractiveFallbackRouteMap(
                    originLatLng = originLatLng,
                    destLatLng = destLatLng,
                    routePoints = routePoints,
                    isDashedFallback = isDashedFallback,
                    infoBannerText = mapsAvailability.fallbackReason,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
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
                        Text(
                            text = "${TripFormatters.formatDistance(trip.distanceMeters)} · ${TripFormatters.formatDuration(trip.durationSeconds)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (content.liveLocation != null) {
                        Surface(
                            color = YellowPunk.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "GPS Aktif · Jarak ke asal ${TripFormatters.formatDistance(content.distanceToOriginMeters ?: 0L)} · Ke tujuan ${TripFormatters.formatDistance(content.distanceToDestinationMeters ?: 0L)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    } else if (!isTracking) {
                        OutlinedButton(
                            onClick = onRequestLocationUpdates,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("enable_live_gps_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GpsFixed,
                                contentDescription = "Aktifkan Pelacakan GPS",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Aktifkan Pembaruan Lokasi GPS")
                        }
                    }

                    Button(
                        onClick = {
                            val uri = Uri.parse(
                                "https://www.google.com/maps/dir/?api=1&origin=${trip.originLat},${trip.originLng}&destination=${trip.destinationLat},${trip.destinationLng}&travelmode=driving"
                            )
                            val intent = Intent(Intent.ACTION_VIEW, uri)
                            runCatching { context.startActivity(intent) }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("launch_external_maps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Navigation,
                            contentDescription = "Mulai Navigasi Google Maps",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Navigasi di Google Maps")
                    }
                }
            }
        }
    }
}
