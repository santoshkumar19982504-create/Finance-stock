package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PulseTradeDarkColors = darkColorScheme(
    primary = BullEmerald,
    onPrimary = Color(0xFF022C22),
    primaryContainer = BullEmeraldContainer,
    onPrimaryContainer = BullEmeraldBright,
    secondary = InfoSky,
    onSecondary = Color(0xFF082F49),
    secondaryContainer = InfoSkyContainer,
    onSecondaryContainer = InfoSky,
    tertiary = HoldAmber,
    onTertiary = Color(0xFF2B1A02),
    tertiaryContainer = HoldAmberContainer,
    onTertiaryContainer = HoldAmberBright,
    error = BearCoral,
    onError = Color(0xFF3A0714),
    errorContainer = BearCoralContainer,
    onErrorContainer = BearCoralBright,
    background = ObsidianCanvas,
    onBackground = InkPrimary,
    surface = ObsidianSurface,
    onSurface = InkPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = Color(0xFF26334B),
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorderSubtle
)

private val PulseTradeLightColors = lightColorScheme(
    primary = Color(0xFF059669),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF065F46),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    error = Color(0xFFE11D48),
    onError = Color.White,
    background = LightCanvas,
    onBackground = LightInkPrimary,
    surface = LightSurface,
    onSurface = LightInkPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightInkSecondary,
    outline = LightBorder,
    outlineVariant = Color(0xFFE2E8F0)
)

val PulseTradeShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PulseTradeTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PulseTradeDarkColors else PulseTradeLightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = PulseTradeTypography,
        shapes = PulseTradeShapes,
        content = content
    )
}
