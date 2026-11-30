package com.example

import com.example.data.remote.PolylineDecoder
import com.example.ui.viewmodel.CountdownUrgency
import com.example.ui.viewmodel.TripFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun polylineDecoder_decodesAndComputesHaversine() {
        val points = PolylineDecoder.decode("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, points.size)
        val meters = PolylineDecoder.haversineMeters(-6.175392, 106.827153, -6.224912, 106.809123)
        assertTrue(meters in 5000L..7000L)
        assertTrue(PolylineDecoder.estimateDurationSeconds(meters) >= 60L)
    }

    @Test
    fun tripFormatters_formatsDistanceAndCountdown() {
        assertEquals("850 m", TripFormatters.formatDistance(850))
        assertEquals("12,5 km", TripFormatters.formatDistance(12_500))
        assertEquals("1j 15m", TripFormatters.formatDuration(4500))
        val completed = TripFormatters.formatDeadlineCountdown(0L, completed = true)
        assertEquals(CountdownUrgency.COMPLETED, completed.urgency)
    }
}
