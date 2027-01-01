package com.ironlog.fitnesstracker.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory

enum class AppThemePreset(
    val displayName: String,
    val description: String,
    val isLight: Boolean,
    val previewBg: Color,
    val previewAccent: Color
) {
    MIDNIGHT(
        displayName = "Midnight",
        description = "Dark slate & cyan",
        isLight = false,
        previewBg = Color(0xFF0B0F17),
        previewAccent = Color(0xFF22D3EE)
    ),
    AMOLED(
        displayName = "AMOLED Black",
        description = "Pure #000000 OLED",
        isLight = false,
        previewBg = Color(0xFF000000),
        previewAccent = Color(0xFF22D3EE)
    ),
    CRIMSON(
        displayName = "Crimson Iron",
        description = "Obsidian & crimson red",
        isLight = false,
        previewBg = Color(0xFF110A0D),
        previewAccent = Color(0xFFF43F5E)
    ),
    EMERALD(
        displayName = "Emerald Pulse",
        description = "Charcoal & emerald",
        isLight = false,
        previewBg = Color(0xFF07110D),
        previewAccent = Color(0xFF10B981)
    ),
    LIGHT(
        displayName = "Clean Light",
        description = "Bright daytime mode",
        isLight = true,
        previewBg = Color(0xFFF1F5F9),
        previewAccent = Color(0xFF0284C7)
    );

    companion object {
        fun fromKey(key: String?): AppThemePreset =
            entries.firstOrNull { it.name == key } ?: MIDNIGHT
    }
}

internal object IronLogPaletteState {
    var background by mutableStateOf(Color(0xFF0B0F17))
    var surfaceCard by mutableStateOf(Color(0xFF131A26))
    var surfaceElevated by mutableStateOf(Color(0xFF1A2333))
    var surfaceBorder by mutableStateOf(Color(0xFF263247))

    var primary by mutableStateOf(Color(0xFF22D3EE))
    var onPrimary by mutableStateOf(Color(0xFF052029))
    var primaryContainer by mutableStateOf(Color(0xFF0E3A47))

    var textPrimary by mutableStateOf(Color(0xFFF8FAFC))
    var textSecondary by mutableStateOf(Color(0xFF94A3B8))
    var textMuted by mutableStateOf(Color(0xFF64748B))

    var emeraldPositive by mutableStateOf(Color(0xFF34D399))
    var emeraldContainer by mutableStateOf(Color(0xFF0D3327))

    var goldPr by mutableStateOf(Color(0xFFFBBF24))
    var goldContainer by mutableStateOf(Color(0xFF3B2A0A))

    var violetDropSet by mutableStateOf(Color(0xFFA78BFA))
    var violetContainer by mutableStateOf(Color(0xFF2B1F4A))

    var coralNegative by mutableStateOf(Color(0xFFFB7185))
    var coralContainer by mutableStateOf(Color(0xFF3F1520))

    fun apply(preset: AppThemePreset) {
        when (preset) {
            AppThemePreset.MIDNIGHT -> {
                background = Color(0xFF0B0F17)
                surfaceCard = Color(0xFF131A26)
                surfaceElevated = Color(0xFF1A2333)
                surfaceBorder = Color(0xFF263247)
                primary = Color(0xFF22D3EE)
                onPrimary = Color(0xFF052029)
                primaryContainer = Color(0xFF0E3A47)
                textPrimary = Color(0xFFF8FAFC)
                textSecondary = Color(0xFF94A3B8)
                textMuted = Color(0xFF64748B)
                emeraldPositive = Color(0xFF34D399)
                emeraldContainer = Color(0xFF0D3327)
                goldPr = Color(0xFFFBBF24)
                goldContainer = Color(0xFF3B2A0A)
                violetDropSet = Color(0xFFA78BFA)
                violetContainer = Color(0xFF2B1F4A)
                coralNegative = Color(0xFFFB7185)
                coralContainer = Color(0xFF3F1520)
            }
            AppThemePreset.AMOLED -> {
                background = Color(0xFF000000)
                surfaceCard = Color(0xFF0B0D12)
                surfaceElevated = Color(0xFF141821)
                surfaceBorder = Color(0xFF232B3A)
                primary = Color(0xFF22D3EE)
                onPrimary = Color(0xFF052029)
                primaryContainer = Color(0xFF0B323D)
                textPrimary = Color(0xFFF8FAFC)
                textSecondary = Color(0xFF94A3B8)
                textMuted = Color(0xFF64748B)
                emeraldPositive = Color(0xFF34D399)
                emeraldContainer = Color(0xFF0B2B21)
                goldPr = Color(0xFFFBBF24)
                goldContainer = Color(0xFF332408)
                violetDropSet = Color(0xFFA78BFA)
                violetContainer = Color(0xFF24193E)
                coralNegative = Color(0xFFFB7185)
                coralContainer = Color(0xFF38121C)
            }
            AppThemePreset.CRIMSON -> {
                background = Color(0xFF110A0D)
                surfaceCard = Color(0xFF1C1116)
                surfaceElevated = Color(0xFF26171E)
                surfaceBorder = Color(0xFF3D2430)
                primary = Color(0xFFF43F5E)
                onPrimary = Color(0xFFFFFFFF)
                primaryContainer = Color(0xFF4C1322)
                textPrimary = Color(0xFFFFF5F7)
                textSecondary = Color(0xFFC4A0AC)
                textMuted = Color(0xFF8C6B77)
                emeraldPositive = Color(0xFF34D399)
                emeraldContainer = Color(0xFF0D3327)
                goldPr = Color(0xFFFBBF24)
                goldContainer = Color(0xFF3B2A0A)
                violetDropSet = Color(0xFFC084FC)
                violetContainer = Color(0xFF2F1D47)
                coralNegative = Color(0xFFFB7185)
                coralContainer = Color(0xFF471522)
            }
            AppThemePreset.EMERALD -> {
                background = Color(0xFF07110D)
                surfaceCard = Color(0xFF0E1D17)
                surfaceElevated = Color(0xFF152921)
                surfaceBorder = Color(0xFF214034)
                primary = Color(0xFF10B981)
                onPrimary = Color(0xFF022016)
                primaryContainer = Color(0xFF0B3B2B)
                textPrimary = Color(0xFFF2FBF7)
                textSecondary = Color(0xFF94B8A8)
                textMuted = Color(0xFF5F8574)
                emeraldPositive = Color(0xFF34D399)
                emeraldContainer = Color(0xFF0D3829)
                goldPr = Color(0xFFFBBF24)
                goldContainer = Color(0xFF3B2A0A)
                violetDropSet = Color(0xFFA78BFA)
                violetContainer = Color(0xFF2B1F4A)
                coralNegative = Color(0xFFFB7185)
                coralContainer = Color(0xFF3F1520)
            }
            AppThemePreset.LIGHT -> {
                background = Color(0xFFF1F5F9)
                surfaceCard = Color(0xFFFFFFFF)
                surfaceElevated = Color(0xFFE2E8F0)
                surfaceBorder = Color(0xFFCBD5E1)
                primary = Color(0xFF0284C7)
                onPrimary = Color(0xFFFFFFFF)
                primaryContainer = Color(0xFFE0F2FE)
                textPrimary = Color(0xFF0F172A)
                textSecondary = Color(0xFF475569)
                textMuted = Color(0xFF64748B)
                emeraldPositive = Color(0xFF059669)
                emeraldContainer = Color(0xFFD1FAE5)
                goldPr = Color(0xFFD97706)
                goldContainer = Color(0xFFFEF3C7)
                violetDropSet = Color(0xFF7C3AED)
                violetContainer = Color(0xFFEDE9FE)
                coralNegative = Color(0xFFE11D48)
                coralContainer = Color(0xFFFFE4E6)
            }
        }
    }
}

val ObsidianBg: Color get() = IronLogPaletteState.background
val AmoledBlack = Color(0xFF000000)
val SurfaceCard: Color get() = IronLogPaletteState.surfaceCard
val SurfaceElevated: Color get() = IronLogPaletteState.surfaceElevated
val SurfaceBorder: Color get() = IronLogPaletteState.surfaceBorder

val CyanPrimary: Color get() = IronLogPaletteState.primary
val CyanOnPrimary: Color get() = IronLogPaletteState.onPrimary
val CyanContainer: Color get() = IronLogPaletteState.primaryContainer

val EmeraldPositive: Color get() = IronLogPaletteState.emeraldPositive
val EmeraldContainer: Color get() = IronLogPaletteState.emeraldContainer

val GoldPr: Color get() = IronLogPaletteState.goldPr
val GoldContainer: Color get() = IronLogPaletteState.goldContainer

val VioletDropSet: Color get() = IronLogPaletteState.violetDropSet
val VioletContainer: Color get() = IronLogPaletteState.violetContainer

val CoralNegative: Color get() = IronLogPaletteState.coralNegative
val CoralContainer: Color get() = IronLogPaletteState.coralContainer

val TextPrimary: Color get() = IronLogPaletteState.textPrimary
val TextSecondary: Color get() = IronLogPaletteState.textSecondary
val TextMuted: Color get() = IronLogPaletteState.textMuted

val PushAccent = Color(0xFF38BDF8)
val PullAccent = Color(0xFF10B981)
val LegAbsAccent = Color(0xFFF59E0B)
val CardioAccent = Color(0xFFF43F5E)

fun WorkoutCategory.accentColor(): Color = when (this) {
    WorkoutCategory.PUSH -> PushAccent
    WorkoutCategory.PULL -> PullAccent
    WorkoutCategory.LEG_ABS -> LegAbsAccent
    WorkoutCategory.CARDIO -> CardioAccent
}
