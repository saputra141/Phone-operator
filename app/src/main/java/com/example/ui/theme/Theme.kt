package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorBridgeHighest = androidx.compose.ui.graphics.Color(0xFF232F46)

private val NovaDarkColorScheme = darkColorScheme(
    primary = CyanMint,
    onPrimary = ObsidianVoid,
    primaryContainer = CyanMintDim,
    onPrimaryContainer = CyanMintBright,
    secondary = CobaltPulse,
    onSecondary = ObsidianVoid,
    secondaryContainer = CobaltDim,
    onSecondaryContainer = TextPrimary,
    tertiary = IrisGlow,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = SlateCard,
    surfaceContainerHigh = SlateElevated,
    surfaceContainerHighest = ColorBridgeHighest,
    outline = SlateOutline,
    outlineVariant = SlateOutlineSubtle,
    error = CrimsonStop,
    onError = ObsidianVoid,
    errorContainer = CrimsonDim,
    onErrorContainer = TextPrimary
)

val NovaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NovaOperatorTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NovaDarkColorScheme,
        typography = AppTypography,
        shapes = NovaShapes,
        content = content
    )
}
