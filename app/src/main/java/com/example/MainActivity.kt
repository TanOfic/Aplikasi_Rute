package com.example

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentContainerView
import com.example.data.local.UserPreferences
import com.example.ui.calendar.CalendarScheduleFragment
import com.example.ui.detail.RouteDetailActivity
import com.example.ui.planner.TripPlannerActivity
import com.example.ui.settings.ProfileSettingsFragment
import com.example.ui.theme.RuteKuTheme
import com.example.ui.trips.TripListFragment

private data class MainTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

class MainActivity : AppCompatActivity() {

    private val tabs = listOf(
        MainTab("Rute Saya", Icons.Filled.Route, Icons.Outlined.Route, "trips"),
        MainTab("Kalender", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "calendar"),
        MainTab("Pengaturan", Icons.Filled.Settings, Icons.Outlined.Settings, "settings")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val app = application as RuteKuApplication

        setContent {
            val prefs by app.container.preferencesDataStore.preferencesFlow
                .collectAsState(initial = UserPreferences())

            var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }

            BackHandler(enabled = selectedTabIndex != 0) {
                selectedTabIndex = 0
                switchFragment(0, animateForward = false)
            }

            RuteKuTheme(themeMode = prefs.themeMode) {
                MainShell(
                    selectedTabIndex = selectedTabIndex,
                    onSelectTab = { newIndex ->
                        if (newIndex != selectedTabIndex) {
                            val forward = newIndex > selectedTabIndex
                            selectedTabIndex = newIndex
                            switchFragment(newIndex, animateForward = forward)
                        }
                    }
                )
            }
        }
    }

    @Composable
    private fun MainShell(
        selectedTabIndex: Int,
        onSelectTab: (Int) -> Unit
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            tabs.forEachIndexed { index, tab ->
                                val selected = index == selectedTabIndex
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectTab(index) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.title
                                        )
                                    },
                                    label = { Text(tab.title) },
                                    modifier = Modifier.testTag("nav_tab_${tab.tag}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            tabs.forEachIndexed { index, tab ->
                                val selected = index == selectedTabIndex
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { onSelectTab(index) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.title
                                        )
                                    },
                                    label = { Text(tab.title) },
                                    modifier = Modifier.testTag("nav_rail_${tab.tag}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        AndroidView(
                            factory = { ctx ->
                                FragmentContainerView(ctx).apply {
                                    id = R.id.main_fragment_container
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            LaunchedEffect(Unit) {
                if (supportFragmentManager.findFragmentById(R.id.main_fragment_container) == null) {
                    switchFragment(selectedTabIndex, animateForward = true)
                }
            }
        }
    }

    private fun switchFragment(tabIndex: Int, animateForward: Boolean) {
        val tag = tabs[tabIndex].tag
        val fragment: Fragment = supportFragmentManager.findFragmentByTag(tag) ?: when (tabIndex) {
            0 -> TripListFragment()
            1 -> CalendarScheduleFragment()
            else -> ProfileSettingsFragment()
        }

        val tx = supportFragmentManager.beginTransaction()
        if (animateForward) {
            tx.setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
        } else {
            tx.setCustomAnimations(R.anim.slide_in_left, R.anim.slide_out_right)
        }
        tx.replace(R.id.main_fragment_container, fragment, tag)
        tx.commitAllowingStateLoss()
    }

    fun openTripPlanner(tripId: String?) {
        startActivity(TripPlannerActivity.createIntent(this, tripId))
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
    }

    fun openRouteDetail(tripId: String) {
        startActivity(RouteDetailActivity.createIntent(this, tripId))
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
    }
}
