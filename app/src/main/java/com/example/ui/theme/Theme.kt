package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RacingDarkColorScheme = darkColorScheme(
    primary = RedlinePrimary,
    onPrimary = IceWhite,
    primaryContainer = RedlineDark,
    onPrimaryContainer = IceWhite,
    secondary = NitroCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = CarbonElevated,
    onSecondaryContainer = NitroCyan,
    tertiary = ApexGold,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = IceWhite,
    surface = CarbonSurface,
    onSurface = IceWhite,
    surfaceVariant = CarbonElevated,
    onSurfaceVariant = SteelMuted,
    outline = CarbonStroke,
    error = RedlinePrimary,
    onError = IceWhite,
)

private val RacingShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ApexVelocityTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = RacingDarkColorScheme,
        typography = Typography,
        shapes = RacingShapes,
        content = content,
    )
}
