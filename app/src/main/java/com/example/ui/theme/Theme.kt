package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val MegaFusionColorScheme = darkColorScheme(
    primary = FusionSunGold,
    onPrimary = FusionDeepViolet,
    primaryContainer = FusionPurple,
    onPrimaryContainer = Color.White,
    secondary = FusionCyan,
    onSecondary = FusionMidnight,
    secondaryContainer = Color(0xFF1A3A6E),
    onSecondaryContainer = Color.White,
    tertiary = FusionMagenta,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF6B1248),
    onTertiaryContainer = Color.White,
    background = FusionMidnight,
    onBackground = Color.White,
    surface = FusionDeepViolet,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF331B66),
    onSurfaceVariant = FusionLavender,
    error = DangerRed,
    onError = Color.White,
    outline = GlassBorderLight
)

val MegaFusionShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun MegaFusionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MegaFusionColorScheme,
        typography = Typography,
        shapes = MegaFusionShapes,
        content = content
    )
}
