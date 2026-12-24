package com.ironlog.fitnesstracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private fun ironLogDarkColorScheme(useAmoledBlack: Boolean) = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = CyanOnPrimary,
    primaryContainer = CyanContainer,
    onPrimaryContainer = TextPrimary,
    secondary = EmeraldPositive,
    onSecondary = CyanOnPrimary,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = GoldPr,
    onTertiary = CyanOnPrimary,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = TextPrimary,
    background = if (useAmoledBlack) AmoledBlack else ObsidianBg,
    onBackground = TextPrimary,
    surface = if (useAmoledBlack) AmoledBlack else ObsidianBg,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextPrimary,
    surfaceContainerLowest = if (useAmoledBlack) AmoledBlack else ObsidianBg,
    surfaceContainerLow = SurfaceCard,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceElevated,
    outline = SurfaceBorder,
    outlineVariant = SurfaceBorder,
    error = CoralNegative,
    onError = CyanOnPrimary,
    errorContainer = CoralContainer,
    onErrorContainer = TextPrimary
)

@Composable
fun IronLogTheme(
    useAmoledBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ironLogDarkColorScheme(useAmoledBlack),
        typography = IronLogTypography,
        content = content
    )
}
