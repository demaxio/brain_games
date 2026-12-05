package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NeuroDarkColorScheme = darkColorScheme(
    primary = NeuroIndigoLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2B2F6E),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = NeuroCyan,
    onSecondary = Color(0xFF001F26),
    secondaryContainer = Color(0xFF0F3947),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = NeuroEmerald,
    onTertiary = Color(0xFF002116),
    tertiaryContainer = Color(0xFF0C3B2E),
    onTertiaryContainer = Color(0xFFD1FAE5),
    background = DeepNavy,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceElevatedDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = Color(0xFF070B18),
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceElevatedDark,
    surfaceContainerHigh = SurfaceBrightDark,
    outline = BorderDark,
    error = NeuroRose,
    onError = Color.White
)

private val NeuroLightColorScheme = lightColorScheme(
    primary = NeuroIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF083344),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    background = LightCanvas,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceElevatedLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFF),
    surfaceContainer = SurfaceElevatedLight,
    surfaceContainerHigh = Color(0xFFDCE4F7),
    outline = BorderLight,
    error = Color(0xFFE11D48),
    onError = Color.White
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NeuroChallengeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NeuroDarkColorScheme else NeuroLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
