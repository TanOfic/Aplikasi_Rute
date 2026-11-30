package com.example.ui.detail

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentContainerView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.RuteKuApplication
import com.example.data.local.UserPreferences
import com.example.ui.planner.TripPlannerActivity
import com.example.ui.theme.RuteKuTheme
import com.example.ui.viewmodel.RouteDetailViewModel
import com.example.ui.viewmodel.UiState

class RouteDetailActivity : AppCompatActivity() {

    private val tripId: String by lazy {
        intent.getStringExtra(EXTRA_TRIP_ID).orEmpty()
    }

    fun detailViewModelFactory(): RouteDetailViewModel.Factory {
        val container = (application as RuteKuApplication).container
        return RouteDetailViewModel.Factory(
            tripId = tripId,
            repository = container.tripRepository,
            locationHelper = container.locationHelper
        )
    }

    val sharedViewModel: RouteDetailViewModel by viewModels {
        detailViewModelFactory()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (tripId.isBlank()) {
            finish()
            return
        }

        val app = application as RuteKuApplication

        setContent {
            val prefs by app.container.preferencesDataStore.preferencesFlow
                .collectAsState(initial = UserPreferences())
            val detailState by sharedViewModel.uiState.collectAsStateWithLifecycle()
            var selectedTab by rememberSaveable { mutableIntStateOf(0) }

            BackHandler(enabled = selectedTab != 0) {
                selectedTab = 0
                switchDetailFragment(0, animateForward = false)
            }

            RuteKuTheme(themeMode = prefs.themeMode) {
                RouteDetailShell(
                    title = (detailState as? UiState.Success)?.data?.trip?.title ?: "Detail Rute",
                    selectedTab = selectedTab,
                    onSelectTab = { index ->
                        if (index != selectedTab) {
                            val forward = index > selectedTab
                            selectedTab = index
                            switchDetailFragment(index, animateForward = forward)
                        }
                    }
                )
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun RouteDetailShell(
        title: String,
        selectedTab: Int,
        onSelectTab: (Int) -> Unit
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = title, maxLines = 1) },
                    navigationIcon = {
                        IconButton(
                            onClick = { finish() },
                            modifier = Modifier.testTag("detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali"
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { openEditTrip() },
                            modifier = Modifier.testTag("detail_edit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Ubah Rute"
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
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { onSelectTab(0) },
                        text = { Text("Peta & GPS") },
                        icon = { Icon(Icons.Filled.Map, contentDescription = "Peta") },
                        modifier = Modifier.testTag("detail_tab_map")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { onSelectTab(1) },
                        text = { Text("Jadwal & Aksi") },
                        icon = { Icon(Icons.Filled.Timeline, contentDescription = "Jadwal") },
                        modifier = Modifier.testTag("detail_tab_timeline")
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AndroidView(
                        factory = { ctx ->
                            FragmentContainerView(ctx).apply {
                                id = R.id.detail_fragment_container
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            LaunchedEffect(Unit) {
                if (supportFragmentManager.findFragmentById(R.id.detail_fragment_container) == null) {
                    switchDetailFragment(selectedTab, animateForward = true)
                }
            }
        }
    }

    private fun switchDetailFragment(tabIndex: Int, animateForward: Boolean) {
        val tag = if (tabIndex == 0) "route_map" else "route_timeline"
        val fragment: Fragment = supportFragmentManager.findFragmentByTag(tag) ?: if (tabIndex == 0) {
            RouteMapFragment()
        } else {
            RouteTimelineFragment()
        }

        val tx = supportFragmentManager.beginTransaction()
        if (animateForward) {
            tx.setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
        } else {
            tx.setCustomAnimations(R.anim.slide_in_left, R.anim.slide_out_right)
        }
        tx.replace(R.id.detail_fragment_container, fragment, tag)
        tx.commitAllowingStateLoss()
    }

    fun openEditTrip() {
        startActivity(TripPlannerActivity.createIntent(this, tripId))
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
    }

    companion object {
        const val EXTRA_TRIP_ID = "extra_trip_id"

        fun createIntent(context: Context, tripId: String): Intent {
            return Intent(context, RouteDetailActivity::class.java).apply {
                putExtra(EXTRA_TRIP_ID, tripId)
            }
        }
    }
}
