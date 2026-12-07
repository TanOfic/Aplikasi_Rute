package com.example.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import com.example.R
import com.example.RuteKuApplication
import com.example.auth.GoogleAuthHelper
import com.example.sync.CloudSyncWorker
import com.example.ui.components.InfoBanner
import com.example.ui.components.createThemedComposeView
import com.example.ui.theme.InkDark
import com.example.ui.theme.RedOrangePrimary
import com.example.ui.theme.YellowPunk
import kotlinx.coroutines.launch

class WelcomeAuthFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return createThemedComposeView(requireContext()) {
            WelcomeAuthScreen(
                onGoogleSignInSuccess = {
                    val app = requireContext().applicationContext as RuteKuApplication
                    CloudSyncWorker.enqueue(requireContext())
                    kotlinx.coroutines.MainScope().launch {
                        app.container.preferencesDataStore.setOnboardingCompleted(true)
                        (activity as? AuthActivity)?.navigateToMain()
                    }
                },
                onContinueOffline = {
                    val app = requireContext().applicationContext as RuteKuApplication
                    kotlinx.coroutines.MainScope().launch {
                        app.container.preferencesDataStore.setOnboardingCompleted(true)
                        (activity as? AuthActivity)?.navigateToMain()
                    }
                }
            )
        }
    }

    @Composable
    private fun WelcomeAuthScreen(
        onGoogleSignInSuccess: () -> Unit,
        onContinueOffline: () -> Unit
    ) {
        val scope = rememberCoroutineScope()
        var isLoading by remember { mutableStateOf(false) }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var visible by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) { visible = true }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Hero Banner Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(24.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_route_hero),
                            contentDescription = "Ilustrasi Rute Perjalanan KANCANI",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.78f)
                                        )
                                    )
                                )
                        )
                        Surface(
                            color = YellowPunk,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "OFFLINE-FIRST · CLOUD READY",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp)
                        ) {
                            Text(
                                text = "KANCANI",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                            Text(
                                text = "Atur rute, deadline keberangkatan, pengingat harian & sinkronisasi kalender.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = visible,
                        enter = fadeIn() + slideInVertically { it / 4 }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FeatureHighlightRow(
                                icon = Icons.Filled.Route,
                                title = "Peta Google Maps & GPS Real-Time",
                                subtitle = "Lacak rute asal-tujuan, jarak tempuh, dan lokasi terkini."
                            )
                            FeatureHighlightRow(
                                icon = Icons.Filled.NotificationsActive,
                                title = "Deadline & Pengingat Harian",
                                subtitle = "Notifikasi otomatis sebelum berangkat dan jadwal harian."
                            )
                            FeatureHighlightRow(
                                icon = Icons.Filled.CalendarMonth,
                                title = "Kalender In-App & Kalender Perangkat",
                                subtitle = "Pantau jadwal perjalanan langsung dari kalender Anda."
                            )
                            FeatureHighlightRow(
                                icon = Icons.Filled.CloudSync,
                                title = "Room Offline + Sinkron Cloud Otomatis",
                                subtitle = "Tetap akses offline, otomatis backup saat masuk Google."
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        InfoBanner(
                            text = errorMessage!!,
                            accentColor = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            val act = activity ?: return@Button
                            isLoading = true
                            errorMessage = null
                            scope.launch {
                                when (val result = GoogleAuthHelper.signInWithGoogleInteractive(act)) {
                                    is GoogleAuthHelper.AuthResult.Success -> {
                                        isLoading = false
                                        onGoogleSignInSuccess()
                                    }
                                    is GoogleAuthHelper.AuthResult.Cancelled -> {
                                        isLoading = false
                                    }
                                    is GoogleAuthHelper.AuthResult.Error -> {
                                        isLoading = false
                                        errorMessage = result.message
                                    }
                                }
                            }
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RedOrangePrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Login,
                                contentDescription = "Masuk dengan Google",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Masuk dengan Google (Cloud Sync)",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onContinueOffline,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("continue_offline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WifiOff,
                            contentDescription = "Lanjutkan Offline",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Lanjutkan Offline (Room Database)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun FeatureHighlightRow(
        icon: ImageVector,
        title: String,
        subtitle: String
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
