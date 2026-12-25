package com.ironlog.fitnesstracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private fun ironLogColorScheme(preset: AppThemePreset) = if (preset.isLight) {
    lightColorScheme(
        primary = IronLogPaletteState.primary,
        onPrimary = IronLogPaletteState.onPrimary,
        primaryContainer = IronLogPaletteState.primaryContainer,
        onPrimaryContainer = IronLogPaletteState.textPrimary,
        secondary = IronLogPaletteState.emeraldPositive,
        onSecondary = IronLogPaletteState.onPrimary,
        secondaryContainer = IronLogPaletteState.emeraldContainer,
        onSecondaryContainer = IronLogPaletteState.textPrimary,
        tertiary = IronLogPaletteState.goldPr,
        onTertiary = IronLogPaletteState.onPrimary,
        tertiaryContainer = IronLogPaletteState.goldContainer,
        onTertiaryContainer = IronLogPaletteState.textPrimary,
        background = IronLogPaletteState.background,
        onBackground = IronLogPaletteState.textPrimary,
        surface = IronLogPaletteState.background,
        onSurface = IronLogPaletteState.textPrimary,
        surfaceVariant = IronLogPaletteState.surfaceCard,
        onSurfaceVariant = IronLogPaletteState.textPrimary,
        surfaceContainerLowest = IronLogPaletteState.background,
        surfaceContainerLow = IronLogPaletteState.surfaceCard,
        surfaceContainer = IronLogPaletteState.surfaceCard,
        surfaceContainerHigh = IronLogPaletteState.surfaceElevated,
        surfaceContainerHighest = IronLogPaletteState.surfaceElevated,
        outline = IronLogPaletteState.surfaceBorder,
        outlineVariant = IronLogPaletteState.surfaceBorder,
        error = IronLogPaletteState.coralNegative,
        onError = IronLogPaletteState.onPrimary,
        errorContainer = IronLogPaletteState.coralContainer,
        onErrorContainer = IronLogPaletteState.textPrimary
    )
} else {
    darkColorScheme(
        primary = IronLogPaletteState.primary,
        onPrimary = IronLogPaletteState.onPrimary,
        primaryContainer = IronLogPaletteState.primaryContainer,
        onPrimaryContainer = IronLogPaletteState.textPrimary,
        secondary = IronLogPaletteState.emeraldPositive,
        onSecondary = IronLogPaletteState.onPrimary,
        secondaryContainer = IronLogPaletteState.emeraldContainer,
        onSecondaryContainer = IronLogPaletteState.textPrimary,
        tertiary = IronLogPaletteState.goldPr,
        onTertiary = IronLogPaletteState.onPrimary,
        tertiaryContainer = IronLogPaletteState.goldContainer,
        onTertiaryContainer = IronLogPaletteState.textPrimary,
        background = IronLogPaletteState.background,
        onBackground = IronLogPaletteState.textPrimary,
        surface = IronLogPaletteState.background,
        onSurface = IronLogPaletteState.textPrimary,
        surfaceVariant = IronLogPaletteState.surfaceCard,
        onSurfaceVariant = IronLogPaletteState.textPrimary,
        surfaceContainerLowest = IronLogPaletteState.background,
        surfaceContainerLow = IronLogPaletteState.surfaceCard,
        surfaceContainer = IronLogPaletteState.surfaceCard,
        surfaceContainerHigh = IronLogPaletteState.surfaceElevated,
        surfaceContainerHighest = IronLogPaletteState.surfaceElevated,
        outline = IronLogPaletteState.surfaceBorder,
        outlineVariant = IronLogPaletteState.surfaceBorder,
        error = IronLogPaletteState.coralNegative,
        onError = IronLogPaletteState.onPrimary,
        errorContainer = IronLogPaletteState.coralContainer,
        onErrorContainer = IronLogPaletteState.textPrimary
    )
}

@Composable
fun IronLogTheme(
    themePreset: AppThemePreset = AppThemePreset.MIDNIGHT,
    content: @Composable () -> Unit
) {
    IronLogPaletteState.apply(themePreset)
    MaterialTheme(
        colorScheme = ironLogColorScheme(themePreset),
        typography = IronLogTypography,
        content = content
    )
}
