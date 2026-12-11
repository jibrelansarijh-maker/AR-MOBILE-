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

private val LightColorScheme = lightColorScheme(
    primary = RoyalBluePrimary,
    onPrimary = CrispWhite,
    primaryContainer = SoftBlueTint,
    onPrimaryContainer = RoyalBluePrimary,
    secondary = CobaltBlueMid,
    onSecondary = CrispWhite,
    secondaryContainer = IceBlueSurface,
    onSecondaryContainer = DeepNavyText,
    tertiary = ElectricBlueAccent,
    onTertiary = CrispWhite,
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF075985),
    background = IceBlueSurface,
    onBackground = DeepNavyText,
    surface = CrispWhite,
    onSurface = DeepNavyText,
    surfaceVariant = Color(0xFFEBF2FC),
    onSurfaceVariant = SlateBlueText,
    outline = BorderBlueGray,
    outlineVariant = Color(0xFFE2E8F0),
    error = ErrorCrimson,
    onError = CrispWhite,
    errorContainer = ErrorSoftContainer,
    onErrorContainer = ErrorCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkSkyPrimary,
    onPrimary = DarkNavyBackground,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = DarkIceText,
    secondary = Color(0xFF38BDF8),
    onSecondary = DarkNavyBackground,
    secondaryContainer = DarkNavySurfaceVariant,
    onSecondaryContainer = DarkIceText,
    tertiary = SkyCyanHighlight,
    onTertiary = DarkNavyBackground,
    background = DarkNavyBackground,
    onBackground = DarkIceText,
    surface = DarkNavySurface,
    onSurface = DarkIceText,
    surfaceVariant = DarkNavySurfaceVariant,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF2B416B),
    error = Color(0xFFF87171),
    onError = DarkNavyBackground,
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFCA5A5)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ARMobileTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
