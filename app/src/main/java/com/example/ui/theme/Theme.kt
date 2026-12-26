package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AlphaBoothDarkColorScheme = darkColorScheme(
    primary = AlphaAmber,
    onPrimary = IvoryText,
    primaryContainer = AlphaAmberMuted,
    onPrimaryContainer = AlphaAmberBright,
    secondary = InfoSky,
    onSecondary = ObsidianBg,
    secondaryContainer = InfoSkyContainer,
    onSecondaryContainer = InfoSky,
    tertiary = LiveEmerald,
    onTertiary = ObsidianBg,
    tertiaryContainer = LiveEmeraldContainer,
    onTertiaryContainer = LiveEmerald,
    background = ObsidianBg,
    onBackground = IvoryText,
    surface = StudioSurface,
    onSurface = IvoryText,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceHigh,
    surfaceContainerHighest = StudioBorder,
    outline = StudioBorder,
    outlineVariant = StudioBorderSubtle,
    error = TallyRed,
    onError = IvoryText,
    errorContainer = TallyRedContainer,
    onErrorContainer = TallyRed
)

val AlphaBoothShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AlphaBoothTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AlphaBoothDarkColorScheme,
        typography = AlphaBoothTypography,
        shapes = AlphaBoothShapes,
        content = content
    )
}
