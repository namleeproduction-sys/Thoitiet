package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AtmosphericDarkColorScheme = darkColorScheme(
    primary = SkyCyan,
    onPrimary = SkyMidnight,
    primaryContainer = SkySurfaceElevated,
    onPrimaryContainer = TextPrimary,
    secondary = SolarAmber,
    onSecondary = SkyMidnight,
    secondaryContainer = Color(0xFF3A2B12),
    onSecondaryContainer = SolarAmber,
    tertiary = MintDew,
    onTertiary = SkyMidnight,
    background = SkyMidnight,
    onBackground = TextPrimary,
    surface = SpatialGlassDialogSurface,
    onSurface = TextPrimary,
    surfaceVariant = SkySurfaceCard,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    outlineVariant = Color(0x28FFFFFF),
    error = CoralHeat,
    onError = SkyMidnight
)

val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun ThoiTietVNTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AtmosphericDarkColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
