package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val TodayDarkColorScheme = darkColorScheme(
    primary = SkyCyanDark,
    onPrimary = DarkBackground,
    primaryContainer = SkyCyanContainerDark,
    onPrimaryContainer = DarkTextPrimary,
    secondary = SolarAmberDark,
    onSecondary = DarkBackground,
    secondaryContainer = SolarAmberContainerDark,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = EmeraldSafeDark,
    onTertiary = DarkBackground,
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = DarkTextPrimary,
    error = CrimsonAlertDark,
    onError = DarkTextPrimary,
    errorContainer = CrimsonContainerDark,
    onErrorContainer = DarkTextPrimary,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline
)

private val TodayLightColorScheme = lightColorScheme(
    primary = SkyCyanLight,
    onPrimary = LightSurface,
    primaryContainer = SkyCyanContainerLight,
    onPrimaryContainer = LightTextPrimary,
    secondary = SolarAmberLight,
    onSecondary = LightSurface,
    secondaryContainer = SolarAmberContainerLight,
    onSecondaryContainer = LightTextPrimary,
    tertiary = EmeraldSafeLight,
    onTertiary = LightSurface,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = LightTextPrimary,
    error = CrimsonAlertLight,
    onError = LightSurface,
    errorContainer = CrimsonContainerLight,
    onErrorContainer = LightTextPrimary,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerHigh = LightSurfaceHigh,
    outline = LightOutline
)

val TodayShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun TodayTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TodayDarkColorScheme else TodayLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TodayTypography,
        shapes = TodayShapes,
        content = content
    )
}
