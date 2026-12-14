package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KronoColorScheme = darkColorScheme(
    primary = KronoPureWhite,
    onPrimary = KronoInkOnWhite,
    primaryContainer = KronoAmberGlow,
    onPrimaryContainer = KronoPlumDeep,
    secondary = KronoMauveSpotlight,
    onSecondary = KronoTextPrimary,
    secondaryContainer = KronoGlassDark,
    onSecondaryContainer = KronoTextPrimary,
    tertiary = KronoOrangeRim,
    onTertiary = KronoPureWhite,
    background = KronoPlumDeep,
    onBackground = KronoTextPrimary,
    surface = KronoPlumBase,
    onSurface = KronoTextPrimary,
    surfaceVariant = KronoPlumMid,
    onSurfaceVariant = KronoTextSecondary,
    outline = KronoGlassBorder,
    outlineVariant = KronoGlassBorderSubtle,
    error = KronoError,
    onError = KronoPlumDeep
)

val KronoShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun KronoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KronoColorScheme,
        typography = KronoTypography,
        shapes = KronoShapes,
        content = content
    )
}
