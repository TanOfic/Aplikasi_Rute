package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.local.ThemeMode

private val RuteKuLightColorScheme = lightColorScheme(
    primary = RedOrangePrimary,
    onPrimary = PureSnow,
    primaryContainer = RedOrangeContainerLight,
    onPrimaryContainer = Color(0xFF7A1806),
    secondary = Color(0xFF1F2433),
    onSecondary = PureSnow,
    secondaryContainer = SnowyMist,
    onSecondaryContainer = InkDark,
    tertiary = YellowPunk,
    onTertiary = InkDark,
    tertiaryContainer = YellowPunkContainerLight,
    onTertiaryContainer = Color(0xFF3E3200),
    background = SnowyWhite,
    onBackground = InkDark,
    surface = PureSnow,
    onSurface = InkDark,
    surfaceVariant = SnowyMist,
    onSurfaceVariant = InkMutedLight,
    surfaceContainerLowest = PureSnow,
    surfaceContainerLow = SnowyWhite,
    surfaceContainer = SnowyMist,
    surfaceContainerHigh = Color(0xFFE7EAF2),
    outline = SnowyBorder,
    error = CrimsonError,
    onError = PureSnow
)

private val RuteKuDarkColorScheme = darkColorScheme(
    primary = RedOrangeDark,
    onPrimary = Color(0xFF1E0500),
    primaryContainer = RedOrangeContainerDark,
    onPrimaryContainer = Color(0xFFFFD8CF),
    secondary = InkLight,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianElevated,
    onSecondaryContainer = InkLight,
    tertiary = YellowPunkBright,
    onTertiary = ObsidianBg,
    tertiaryContainer = YellowPunkContainerDark,
    onTertiaryContainer = YellowPunkBright,
    background = ObsidianBg,
    onBackground = InkLight,
    surface = ObsidianSurface,
    onSurface = InkLight,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = Color(0xFF292E3F),
    outline = ObsidianBorder,
    error = CrimsonErrorDark,
    onError = Color(0xFF3B0909)
)

val RuteKuShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RuteKuTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) RuteKuDarkColorScheme else RuteKuLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RuteKuTypography,
        shapes = RuteKuShapes,
        content = content
    )
}
