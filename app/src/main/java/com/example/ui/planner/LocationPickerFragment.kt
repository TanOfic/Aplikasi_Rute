package com.example.ui.planner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.RuteKuApplication
import com.example.ui.components.InteractiveFallbackPickerMap
import com.example.ui.components.MapsAvailabilityHelper
import com.example.ui.components.createThemedComposeView
import com.example.ui.viewmodel.LocationTargetField
import com.example.ui.viewmodel.TripPlannerViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

class LocationPickerFragment : Fragment() {

    private val viewModel: TripPlannerViewModel by activityViewModels {
        (requireActivity() as TripPlannerActivity).plannerViewModelFactory()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return createThemedComposeView(requireContext()) {
            LocationPickerScreen()
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun LocationPickerScreen() {
        val context = LocalContext.current
        val container = (context.applicationContext as RuteKuApplication).container
        val state by viewModel.state.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()

        val mapsAvailability = remember(context) {
            MapsAvailabilityHelper.checkAndInit(context)
        }

        BackHandler {
            parentFragmentManager.popBackStack()
        }

        val initialLatLng = remember(state.activePickerTarget) {
            if (state.activePickerTarget == LocationTargetField.ORIGIN) {
                LatLng(state.originLat ?: -6.175392, state.originLng ?: 106.827153)
            } else {
                LatLng(state.destinationLat ?: -6.224912, state.destinationLng ?: 106.809123)
            }
        }

        var selectedLatLng by remember { mutableStateOf(initialLatLng) }
        var selectedAddress by remember {
            mutableStateOf(
                if (state.activePickerTarget == LocationTargetField.ORIGIN) state.originName else state.destinationName
            )
        }
        var searchText by remember { mutableStateOf("") }

        val cameraPositionState = rememberCameraPositionState {
            position = CameraPosition.fromLatLngZoom(initialLatLng, 13.5f)
        }

        val markerState = remember { MarkerState(position = initialLatLng) }
        LaunchedEffect(selectedLatLng) {
            markerState.position = selectedLatLng
        }

        val gpsPermLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { perms ->
            val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (granted) {
                scope.launch {
                    val loc = container.locationHelper.getCurrentLocation()
                    if (loc != null) {
                        val latLng = LatLng(loc.latitude, loc.longitude)
                        selectedLatLng = latLng
                        selectedAddress = container.locationHelper.reverseGeocode(loc.latitude, loc.longitude)
                        if (mapsAvailability.isGoogleMapsReady) {
                            runCatching {
                                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(latLng, 15f))
                            }
                        }
                    }
                }
            }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (state.activePickerTarget == LocationTargetField.ORIGIN) {
                                "Pilih Lokasi Asal"
                            } else {
                                "Pilih Lokasi Tujuan"
                            }
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { parentFragmentManager.popBackStack() },
                            modifier = Modifier.testTag("picker_back_button")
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        placeholder = { Text("Cari alamat atau landmark...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("picker_search_input")
                    )
                    Button(
                        onClick = { viewModel.searchPlacesForPicker(searchText) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("picker_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Cari Lokasi"
                        )
                    }
                }

                if (state.searchResults.isNotEmpty()) {
                    Surface(
                        tonalElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier.height(150.dp)
                        ) {
                            items(state.searchResults) { place ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val latLng = LatLng(place.latitude, place.longitude)
                                            selectedLatLng = latLng
                                            selectedAddress = place.displayName
                                            if (mapsAvailability.isGoogleMapsReady) {
                                                scope.launch {
                                                    runCatching {
                                                        cameraPositionState.animate(
                                                            CameraUpdateFactory.newLatLngZoom(latLng, 15f)
                                                        )
                                                    }
                                                }
                                            }
                                            viewModel.clearSearchResults()
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Place,
                                        contentDescription = place.displayName,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = place.displayName,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (mapsAvailability.isGoogleMapsReady) {
                        GoogleMap(
                            modifier = Modifier.fillMaxSize(),
                            cameraPositionState = cameraPositionState,
                            uiSettings = MapUiSettings(zoomControlsEnabled = false),
                            onMapClick = { latLng ->
                                selectedLatLng = latLng
                                scope.launch {
                                    selectedAddress = container.locationHelper.reverseGeocode(
                                        latLng.latitude,
                                        latLng.longitude
                                    )
                                }
                            }
                        ) {
                            Marker(
                                state = markerState,
                                title = selectedAddress.ifBlank { "Titik Terpilih" }
                            )
                        }
                    } else {
                        InteractiveFallbackPickerMap(
                            selectedLatLng = selectedLatLng,
                            infoBannerText = mapsAvailability.fallbackReason,
                            onSelectLatLng = { latLng ->
                                selectedLatLng = latLng
                                scope.launch {
                                    selectedAddress = container.locationHelper.reverseGeocode(
                                        latLng.latitude,
                                        latLng.longitude
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    FloatingActionButton(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                scope.launch {
                                    val loc = container.locationHelper.getCurrentLocation()
                                    if (loc != null) {
                                        val latLng = LatLng(loc.latitude, loc.longitude)
                                        selectedLatLng = latLng
                                        selectedAddress = container.locationHelper.reverseGeocode(
                                            loc.latitude,
                                            loc.longitude
                                        )
                                        if (mapsAvailability.isGoogleMapsReady) {
                                            runCatching {
                                                cameraPositionState.animate(
                                                    CameraUpdateFactory.newLatLngZoom(latLng, 15f)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                gpsPermLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .testTag("picker_gps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = "Ke Lokasi Saya"
                        )
                    }
                }

                Surface(
                    tonalElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = selectedAddress.ifBlank {
                                "Ketuk peta untuk menentukan koordinat titik lokasi"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Button(
                            onClick = {
                                viewModel.applyPickedCoordinates(
                                    lat = selectedLatLng.latitude,
                                    lng = selectedLatLng.longitude,
                                    knownLabel = selectedAddress.takeIf { it.isNotBlank() }
                                )
                                parentFragmentManager.popBackStack()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("confirm_picked_location_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Konfirmasi Titik",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Gunakan Lokasi Ini")
                        }
                    }
                }
            }
        }
    }
}
