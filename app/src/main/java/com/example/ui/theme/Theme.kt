package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorTokenHighest = androidx.compose.ui.graphics.Color(0xFF2B334F)

private val KlipDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = TextOnAccent,
    primaryContainer = ElectricCyanDim,
    onPrimaryContainer = ElectricCyanBright,
    secondary = NeonCoral,
    onSecondary = TextPrimary,
    secondaryContainer = NeonCoralDim,
    onSecondaryContainer = NeonCoralBright,
    tertiary = SolarAmber,
    onTertiary = TextOnAccent,
    tertiaryContainer = SolarAmberDim,
    onTertiaryContainer = SolarAmber,
    background = ObsidianBase,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianDeep,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceHigh,
    surfaceContainerHighest = ColorTokenHighest,
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle,
    error = CrimsonError,
    onError = TextPrimary
)

val KlipShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KlipAITheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KlipDarkColorScheme,
        typography = KlipTypography,
        shapes = KlipShapes,
        content = content
    )
}
