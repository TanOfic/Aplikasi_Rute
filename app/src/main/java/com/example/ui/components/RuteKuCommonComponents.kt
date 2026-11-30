package com.example.ui.components

import android.content.Context
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.RuteKuApplication
import com.example.data.local.SyncStatus
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InkDark
import com.example.ui.theme.RuteKuTheme
import com.example.ui.viewmodel.CountdownStatus
import com.example.ui.viewmodel.CountdownUrgency

fun createThemedComposeView(
    context: Context,
    content: @Composable () -> Unit
): View {
    val app = context.applicationContext as RuteKuApplication
    return ComposeView(context).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            val prefs by app.container.preferencesDataStore.preferencesFlow
                .collectAsState(initial = UserPreferences())
            RuteKuTheme(themeMode = prefs.themeMode) {
                content()
            }
        }
    }
}

@Composable
fun CountdownPill(status: CountdownStatus, modifier: Modifier = Modifier) {
    val (bgColor, fgColor) = when (status.urgency) {
        CountdownUrgency.URGENT -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
        CountdownUrgency.UPCOMING -> MaterialTheme.colorScheme.tertiary to InkDark
        CountdownUrgency.OVERDUE -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        CountdownUrgency.COMPLETED -> EmeraldSuccess.copy(alpha = 0.16f) to EmeraldSuccess
    }

    Surface(
        modifier = modifier,
        color = bgColor,
        shape = RoundedCornerShape(50),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = "Status waktu",
                tint = fgColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fgColor
            )
        }
    }
}

@Composable
fun SyncBadge(syncStatus: SyncStatus, hasUser: Boolean, modifier: Modifier = Modifier) {
    val (icon, text, tint) = when {
        !hasUser -> Triple(Icons.Filled.CloudOff, "Lokal", MaterialTheme.colorScheme.onSurfaceVariant)
        syncStatus == SyncStatus.SYNCED -> Triple(Icons.Filled.CloudDone, "Tersinkron", EmeraldSuccess)
        else -> Triple(Icons.Filled.CloudUpload, "Antre Sync", MaterialTheme.colorScheme.primary)
    }

    Surface(
        modifier = modifier,
        color = Color.Transparent,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = tint
            )
        }
    }
}

@Composable
fun InfoBanner(
    text: String,
    accentColor: Color = MaterialTheme.colorScheme.tertiary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}
