package com.example.ui.planner

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.FragmentContainerView
import com.example.R
import com.example.RuteKuApplication
import com.example.ui.viewmodel.LocationTargetField
import com.example.ui.viewmodel.TripPlannerViewModel

class TripPlannerActivity : AppCompatActivity() {

    fun plannerViewModelFactory(): TripPlannerViewModel.Factory {
        val container = (application as RuteKuApplication).container
        return TripPlannerViewModel.Factory(
            tripId = intent.getStringExtra(EXTRA_TRIP_ID),
            repository = container.tripRepository,
            locationHelper = container.locationHelper,
            preferencesDataStore = container.preferencesDataStore
        )
    }

    val sharedViewModel: TripPlannerViewModel by viewModels {
        plannerViewModelFactory()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Ensure shared ViewModel is registered in the Activity ViewModelStore before Fragments attach
        sharedViewModel

        val containerView = FragmentContainerView(this).apply {
            id = R.id.planner_fragment_container
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        setContentView(containerView)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.planner_fragment_container, TripFormFragment())
                .commit()
        }
    }

    fun openLocationPicker(target: LocationTargetField) {
        sharedViewModel.setPickerTarget(target)
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(
                R.anim.slide_in_right,
                R.anim.slide_out_left,
                R.anim.slide_in_left,
                R.anim.slide_out_right
            )
            .replace(R.id.planner_fragment_container, LocationPickerFragment())
            .addToBackStack("location_picker")
            .commit()
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
    }

    companion object {
        const val EXTRA_TRIP_ID = "extra_trip_id"

        fun createIntent(context: Context, tripId: String? = null): Intent {
            return Intent(context, TripPlannerActivity::class.java).apply {
                if (!tripId.isNullOrBlank()) {
                    putExtra(EXTRA_TRIP_ID, tripId)
                }
            }
        }
    }
}
