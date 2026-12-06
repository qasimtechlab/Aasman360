package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.core.preferences.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = CosmicBlack,
    primaryContainer = ElevatedNavy,
    onPrimaryContainer = ElectricCyan,
    secondary = OrbitalTeal,
    onSecondary = CosmicBlack,
    secondaryContainer = PanelNavy,
    onSecondaryContainer = OrbitalTeal,
    tertiary = AerospaceBlue,
    onTertiary = StarWhite,
    background = CosmicBlack,
    onBackground = StarWhite,
    surface = DeepNavy,
    onSurface = StarWhite,
    surfaceVariant = PanelNavy,
    onSurfaceVariant = MutedSlate,
    outline = BorderCyanGlow,
    error = AlertCoral,
    onError = CosmicBlack
)

private val LightColorScheme = lightColorScheme(
    primary = LightCyanPrimary,
    onPrimary = LightSurface,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = LightCyanPrimary,
    secondary = LightTeal,
    onSecondary = LightSurface,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightTeal,
    tertiary = LightAerospaceBlue,
    onTertiary = LightSurface,
    background = LightSkyBg,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightMutedInk,
    outline = LightCyanPrimary.copy(alpha = 0.28f),
    error = AlertCoral,
    onError = LightSurface
)

private val AasmanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun Aasman360Theme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = AasmanTypography,
        shapes = AasmanShapes,
        content = content
    )
}
