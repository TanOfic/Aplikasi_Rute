package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.theme.RedOrangePrimary
import com.example.ui.theme.YellowPunk
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.LatLng
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

data class MapsSdkAvailability(
    val isGoogleMapsReady: Boolean,
    val fallbackReason: String? = null
)

object MapsAvailabilityHelper {

    fun checkAndInit(context: Context): MapsSdkAvailability {
        val apiKey = BuildConfig.MAPS_API_KEY
        if (apiKey.isBlank() || apiKey == "YOUR_GOOGLE_MAPS_API_KEY") {
            return MapsSdkAvailability(
                isGoogleMapsReady = false,
                fallbackReason = "Mode Peta Koordinat Offline aktif. Tambahkan MAPS_API_KEY di panel Secrets AI Studio untuk menampilkan peta Google Maps penuh."
            )
        }

        val playServicesStatus = try {
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context.applicationContext)
        } catch (_: Throwable) {
            ConnectionResult.SERVICE_MISSING
        }

        if (playServicesStatus != ConnectionResult.SUCCESS) {
            return MapsSdkAvailability(
                isGoogleMapsReady = false,
                fallbackReason = "Google Play Services Maps belum tersedia di perangkat ini. Mode peta koordinat offline aktif."
            )
        }

        return try {
            MapsInitializer.initialize(context.applicationContext)
            MapsSdkAvailability(isGoogleMapsReady = true)
        } catch (_: Throwable) {
            MapsSdkAvailability(
                isGoogleMapsReady = false,
                fallbackReason = "Google Maps SDK tidak dapat dimuat di perangkat ini. Mode peta koordinat offline aktif."
            )
        }
    }
}

@Composable
fun InteractiveFallbackPickerMap(
    selectedLatLng: LatLng,
    infoBannerText: String?,
    onSelectLatLng: (LatLng) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    val accentColor = RedOrangePrimary
    val highlightColor = YellowPunk

    Box(
        modifier = modifier
            .background(bgColor)
            .pointerInput(selectedLatLng) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    // Map a tap across the canvas to ~0.04 deg (~4.4 km) span around current coordinate
                    val dxFraction = (offset.x - w / 2f) / w
                    val dyFraction = (h / 2f - offset.y) / h
                    val nextLat = (selectedLatLng.latitude + dyFraction * 0.04).coerceIn(-85.0, 85.0)
                    val nextLng = (selectedLatLng.longitude + dxFraction * 0.04).coerceIn(-180.0, 180.0)
                    onSelectLatLng(LatLng(nextLat, nextLng))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 48.dp.toPx()
            var x = 0f
            while (x <= size.width) {
                drawLine(
                    color = gridColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                x += step
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
                y += step
            }

            val center = Offset(size.width / 2f, size.height / 2f)
            // Outer pulse ring
            drawCircle(
                color = accentColor.copy(alpha = 0.20f),
                radius = 34.dp.toPx(),
                center = center
            )
            // Crosshair lines
            drawLine(
                color = accentColor.copy(alpha = 0.45f),
                start = Offset(center.x - 24.dp.toPx(), center.y),
                end = Offset(center.x + 24.dp.toPx(), center.y),
                strokeWidth = 1.5.dp.toPx()
            )
            drawLine(
                color = accentColor.copy(alpha = 0.45f),
                start = Offset(center.x, center.y - 24.dp.toPx()),
                end = Offset(center.x, center.y + 24.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )
            // Pin dot
            drawCircle(
                color = Color.White,
                radius = 12.dp.toPx(),
                center = center
            )
            drawCircle(
                color = accentColor,
                radius = 9.dp.toPx(),
                center = center
            )
            drawCircle(
                color = highlightColor,
                radius = 3.5.dp.toPx(),
                center = center
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!infoBannerText.isNullOrBlank()) {
                InfoBanner(text = infoBannerText)
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Map,
                        contentDescription = "Koordinat Peta",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "Koordinat: %.5f, %.5f · Ketuk area peta untuk geser titik",
                            selectedLatLng.latitude,
                            selectedLatLng.longitude
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun InteractiveFallbackRouteMap(
    originLatLng: LatLng,
    destLatLng: LatLng,
    routePoints: List<LatLng>,
    isDashedFallback: Boolean,
    infoBannerText: String?,
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val allPoints = remember(originLatLng, destLatLng, routePoints) {
        (routePoints + originLatLng + destLatLng).distinct()
    }

    Box(modifier = modifier.background(bgColor)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 48.dp.toPx()
            var x = 0f
            while (x <= size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                x += step
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                y += step
            }

            var minLat = Double.POSITIVE_INFINITY
            var maxLat = Double.NEGATIVE_INFINITY
            var minLng = Double.POSITIVE_INFINITY
            var maxLng = Double.NEGATIVE_INFINITY
            allPoints.forEach { pt ->
                minLat = min(minLat, pt.latitude)
                maxLat = max(maxLat, pt.latitude)
                minLng = min(minLng, pt.longitude)
                maxLng = max(maxLng, pt.longitude)
            }
            val latSpan = (maxLat - minLat).coerceAtLeast(0.01)
            val lngSpan = (maxLng - minLng).coerceAtLeast(0.01)

            val padX = size.width * 0.16f
            val padTop = size.height * 0.18f
            val padBottom = size.height * 0.40f
            val drawW = (size.width - padX * 2f).coerceAtLeast(1f)
            val drawH = (size.height - padTop - padBottom).coerceAtLeast(1f)

            fun project(pt: LatLng): Offset {
                val nx = ((pt.longitude - minLng) / lngSpan).toFloat()
                val ny = ((maxLat - pt.latitude) / latSpan).toFloat()
                return Offset(padX + nx * drawW, padTop + ny * drawH)
            }

            val path = Path()
            val poly = if (routePoints.size >= 2) routePoints else listOf(originLatLng, destLatLng)
            poly.forEachIndexed { idx, pt ->
                val p = project(pt)
                if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }

            drawPath(
                path = path,
                color = RedOrangePrimary,
                style = Stroke(
                    width = 5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = if (isDashedFallback) {
                        PathEffect.dashPathEffect(floatArrayOf(20f, 14f), 0f)
                    } else null
                )
            )

            val oOffset = project(originLatLng)
            val dOffset = project(destLatLng)

            drawCircle(color = Color.White, radius = 11.dp.toPx(), center = oOffset)
            drawCircle(color = YellowPunk, radius = 8.dp.toPx(), center = oOffset)

            drawCircle(color = Color.White, radius = 12.dp.toPx(), center = dOffset)
            drawCircle(color = RedOrangePrimary, radius = 9.dp.toPx(), center = dOffset)
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!infoBannerText.isNullOrBlank()) {
                InfoBanner(text = infoBannerText)
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "● Asal",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = YellowPunk
                    )
                    Text(
                        text = "● Tujuan",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = RedOrangePrimary
                    )
                }
            }
        }
    }
}
