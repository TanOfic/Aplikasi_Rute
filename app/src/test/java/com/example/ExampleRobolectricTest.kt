package com.example

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.ui.auth.AuthActivity
import com.example.ui.detail.RouteDetailActivity
import com.example.ui.planner.TripPlannerActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("KANCANI", appName)
    }

    @Test
    fun `launch AuthActivity without crash`() {
        val controller = Robolectric.buildActivity(AuthActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        assertNotNull(controller.get())
    }

    @Test
    fun `launch MainActivity without crash`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        assertNotNull(controller.get())
    }

    @Test
    fun `launch TripPlannerActivity without crash`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = TripPlannerActivity.createIntent(context, null)
        val controller = Robolectric.buildActivity(TripPlannerActivity::class.java, intent).setup()
        shadowOf(Looper.getMainLooper()).idle()
        assertNotNull(controller.get())
    }

    @Test
    fun `launch RouteDetailActivity without crash`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = RouteDetailActivity.createIntent(context, "missing-id")
        val controller = Robolectric.buildActivity(RouteDetailActivity::class.java, intent).setup()
        shadowOf(Looper.getMainLooper()).idle()
        assertNotNull(controller.get())
    }
}
