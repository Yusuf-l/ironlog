package com.ironlog.fitnesstracker.ui.theme

import androidx.compose.ui.graphics.Color
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory

val ObsidianBg = Color(0xFF0B0F17)
val AmoledBlack = Color(0xFF000000)
val SurfaceCard = Color(0xFF131A26)
val SurfaceElevated = Color(0xFF1A2333)
val SurfaceBorder = Color(0xFF263247)

val CyanPrimary = Color(0xFF22D3EE)
val CyanOnPrimary = Color(0xFF052029)
val CyanContainer = Color(0xFF0E3A47)

val EmeraldPositive = Color(0xFF34D399)
val EmeraldContainer = Color(0xFF0D3327)

val GoldPr = Color(0xFFFBBF24)
val GoldContainer = Color(0xFF3B2A0A)

val VioletDropSet = Color(0xFFA78BFA)
val VioletContainer = Color(0xFF2B1F4A)

val CoralNegative = Color(0xFFFB7185)
val CoralContainer = Color(0xFF3F1520)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

val PushAccent = Color(0xFF38BDF8)
val PullAccent = Color(0xFF34D399)
val LegAbsAccent = Color(0xFFF59E0B)

fun WorkoutCategory.accentColor(): Color = when (this) {
    WorkoutCategory.PUSH -> PushAccent
    WorkoutCategory.PULL -> PullAccent
    WorkoutCategory.LEG_ABS -> LegAbsAccent
}
