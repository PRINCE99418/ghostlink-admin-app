package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GhostDarkColorScheme = darkColorScheme(
    primary = GhostEmerald,
    onPrimary = OnGhostEmerald,
    primaryContainer = GhostEmeraldContainer,
    onPrimaryContainer = OnGhostEmeraldContainer,
    secondary = StatusInfo,
    onSecondary = ObsidianBg,
    secondaryContainer = StatusInfoContainer,
    onSecondaryContainer = StatusInfo,
    tertiary = StatusPro,
    onTertiary = ObsidianBg,
    tertiaryContainer = StatusProContainer,
    onTertiaryContainer = StatusPro,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ForestCard,
    onSurface = TextPrimary,
    surfaceVariant = ForestCardElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ForestCard,
    surfaceContainer = ForestCard,
    surfaceContainerHigh = ForestCardElevated,
    surfaceContainerHighest = ForestSurfaceHigh,
    outline = ForestHairlineStrong,
    outlineVariant = ForestHairline,
    error = StatusDanger,
    onError = TextPrimary,
    errorContainer = StatusDangerContainer,
    onErrorContainer = StatusDanger,
)

val GhostShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun GhostLinkAdminTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = GhostDarkColorScheme,
        typography = GhostTypography,
        shapes = GhostShapes,
        content = content,
    )
}
