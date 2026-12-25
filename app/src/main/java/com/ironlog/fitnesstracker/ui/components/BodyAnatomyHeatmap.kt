package com.ironlog.fitnesstracker.ui.components

import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.Region
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.PathParser
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.domain.engine.AnatomyPeriodMode
import com.ironlog.fitnesstracker.domain.engine.MuscleHeatLevel
import com.ironlog.fitnesstracker.domain.engine.MuscleWeeklyStatus
import com.ironlog.fitnesstracker.domain.engine.VolumeCalculator
import com.ironlog.fitnesstracker.domain.engine.WeeklyAnatomySummary
import com.ironlog.fitnesstracker.ui.theme.CyanPrimary
import com.ironlog.fitnesstracker.ui.theme.SurfaceBorder
import com.ironlog.fitnesstracker.ui.theme.SurfaceCard
import com.ironlog.fitnesstracker.ui.theme.SurfaceElevated
import com.ironlog.fitnesstracker.ui.theme.TextPrimary
import com.ironlog.fitnesstracker.ui.theme.TextSecondary

// 5-step smooth organic hypertrophy volume palette (Untouched -> Full volume)
val HeatUntouchedColor = Color(0xFF3A414E)
val HeatLightColor = Color(0xFF8C5327)
val HeatModerateColor = Color(0xFFD99B26)
val HeatHighColor = Color(0xFFF97316)
val HeatFullColor = Color(0xFFEF4444)

// Exported aliases used by Home summary tile
val HeatRedColor = HeatFullColor
val HeatYellowColor = HeatModerateColor

private val BodyBaseFill = Color(0xFF232831)
private val BodySeamColor = Color(0xFF10131A)
private val UntrainedHighlightFill = Color(0xFF0E4F61)
private val UntrainedHighlightStroke = Color(0xFF22D3EE)

private data class CompiledMuscleRegion(
    val muscle: TargetMuscle,
    val rawAndroidPaths: List<android.graphics.Path>,
    val hitRegions: List<Region>
)

private fun compileRegions(specs: List<AnatomyMuscleVector>): List<CompiledMuscleRegion> {
    val clip = Region(
        0,
        0,
        BodyAnatomyPaths.VIEWBOX_WIDTH.toInt(),
        BodyAnatomyPaths.VIEWBOX_HEIGHT.toInt()
    )
    return specs.map { spec ->
        val paths = spec.svgPaths.map { PathParser.createPathFromPathData(it) }
        val regions = paths.map { p ->
            Region().apply { setPath(p, clip) }
        }
        CompiledMuscleRegion(spec.muscle, paths, regions)
    }
}

private fun scaleToComposePath(raw: android.graphics.Path, sx: Float, sy: Float): Path {
    val copy = android.graphics.Path(raw)
    val matrix = Matrix().apply { setScale(sx, sy) }
    copy.transform(matrix)
    return copy.asComposePath()
}

fun colorForHeatLevel(level: MuscleHeatLevel): Color = when (level) {
    MuscleHeatLevel.UNTOUCHED -> HeatUntouchedColor
    MuscleHeatLevel.LIGHT -> HeatLightColor
    MuscleHeatLevel.MODERATE -> HeatModerateColor
    MuscleHeatLevel.HIGH -> HeatHighColor
    MuscleHeatLevel.FULL_VOLUME -> HeatFullColor
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyBodyAnatomySection(
    summary: WeeklyAnatomySummary,
    periodMode: AnatomyPeriodMode,
    weekOffset: Int,
    onSelectPeriodMode: (AnatomyPeriodMode) -> Unit,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMuscle by remember { mutableStateOf<TargetMuscle?>(null) }
    var showRulesInfo by remember { mutableStateOf(false) }

    val silhouetteRaw = remember {
        PathParser.createPathFromPathData(BodyAnatomyPaths.BODY_SILHOUETTE_PATH)
    }
    val frontCompiled = remember { compileRegions(BodyAnatomyPaths.FRONT_MUSCLES) }
    val backCompiled = remember { compileRegions(BodyAnatomyPaths.BACK_MUSCLES) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Main Sleek Muscle Map Card (inspired by modern dark-mode anatomy trackers)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, SurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header row: MUSCLE MAP + target pill + collapsible Rules button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MUSCLE MAP",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, SurfaceBorder)
                        ) {
                            Text(
                                text = if (periodMode == AnatomyPeriodMode.DAYS_30) {
                                    "48 sets / 30d"
                                } else {
                                    "12 sets / wk"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (showRulesInfo) CyanPrimary.copy(alpha = 0.2f) else SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (showRulesInfo) CyanPrimary else SurfaceBorder
                            ),
                            modifier = Modifier.clickable { showRulesInfo = !showRulesInfo }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "Volume rules",
                                    tint = CyanPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Rules",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (showRulesInfo) CyanPrimary else TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (showRulesInfo) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Fractional Effective Working Sets",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "• Primary muscle = +1.0 set per completed working set",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "• Secondary synergist = +0.5 set per completed working set",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "• Warm-up & No-Record entries are excluded. Weekly cycle resets every Monday.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "• Full Volume target: ${summary.targetFullVolumeSets.toInt()} effective sets (${if (periodMode == AnatomyPeriodMode.DAYS_30) "30-day" else "weekly"}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = HeatFullColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Mode Pill Switcher: Week | 30D | Untrained
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF0E131C),
                    border = BorderStroke(1.dp, SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AnatomyPeriodMode.entries.forEach { mode ->
                            val selected = mode == periodMode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (selected) TextPrimary else Color.Transparent)
                                    .clickable { onSelectPeriodMode(mode) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color(0xFF0B0F17) else TextSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Date Range Bar (with Monday-reset week browsing when in Week or Untrained mode)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (periodMode != AnatomyPeriodMode.DAYS_30) {
                        IconButton(onClick = onPrevWeek) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(12.dp))
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${DateFormatters.formatEpochDay(summary.rangeStartEpochDay)} – ${DateFormatters.formatEpochDay(summary.rangeEndEpochDay)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when {
                                periodMode == AnatomyPeriodMode.DAYS_30 ->
                                    "Rolling 30-day window • ${summary.workoutCountInRange} workout(s)"
                                weekOffset == 0 ->
                                    "Resets every Monday • ${summary.workoutCountInRange} workout(s)"
                                else ->
                                    "Mon–Sun cycle • ${summary.workoutCountInRange} workout(s)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    if (periodMode != AnatomyPeriodMode.DAYS_30) {
                        IconButton(onClick = onNextWeek, enabled = weekOffset < 0) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next week",
                                tint = if (weekOffset < 0) TextPrimary else TextSecondary.copy(alpha = 0.25f)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Side-by-Side Organic Sculpted Front & Back Anatomy Canvases
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrganicAnatomyCanvas(
                        label = "FRONT",
                        silhouetteRaw = silhouetteRaw,
                        regions = frontCompiled,
                        statusByMuscle = summary.musclesByTarget,
                        periodMode = periodMode,
                        selectedMuscle = selectedMuscle,
                        onSelectMuscle = { selectedMuscle = it },
                        modifier = Modifier.weight(1f)
                    )
                    OrganicAnatomyCanvas(
                        label = "BACK",
                        silhouetteRaw = silhouetteRaw,
                        regions = backCompiled,
                        statusByMuscle = summary.musclesByTarget,
                        periodMode = periodMode,
                        selectedMuscle = selectedMuscle,
                        onSelectMuscle = { selectedMuscle = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 5-Step Gradient Legend Bar: Untouched [■ ■ ■ ■ ■] Full volume
                if (periodMode == AnatomyPeriodMode.UNTRAINED) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(UntrainedHighlightStroke)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${summary.untouchedCount} untrained muscle(s) highlighted for this week",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPrimary
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Untouched",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                HeatUntouchedColor,
                                HeatLightColor,
                                HeatModerateColor,
                                HeatHighColor,
                                HeatFullColor
                            ).forEach { barColor ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(barColor)
                                )
                            }
                        }
                        Text(
                            text = "Full volume",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (summary.workoutCountInRange == 0) {
                        "Log a session and your body starts lighting up here — or tap < to inspect last week."
                    } else {
                        "Fractional sets: Primary = 1.0 set, Secondary = 0.5 set • Tap any muscle to inspect."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Tapped Muscle Detail Inspector Card
        selectedMuscle?.let { muscle ->
            summary.musclesByTarget[muscle]?.let { st ->
                MuscleDetailInspectorCard(status = st)
            }
        }

        // Full Effective-Sets Muscle Breakdown Chips
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, SurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (periodMode == AnatomyPeriodMode.DAYS_30) {
                        "30-Day Muscle Volume (Effective Sets)"
                    } else {
                        "Weekly Muscle Volume (Effective Sets)"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                val sorted = summary.musclesByTarget.values.sortedWith(
                    compareByDescending<MuscleWeeklyStatus> { it.effectiveSets }
                        .thenBy { it.muscle.displayName }
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sorted.forEach { st ->
                        val isSelected = selectedMuscle == st.muscle
                        val accent = colorForHeatLevel(st.heatLevel)
                        val isUntouched = st.heatLevel == MuscleHeatLevel.UNTOUCHED
                        val bg = if (isUntouched) SurfaceElevated else accent.copy(alpha = 0.22f)
                        val setsStr = VolumeCalculator.formatWeight(st.effectiveSets)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = bg,
                            border = BorderStroke(
                                width = if (isSelected) 1.6.dp else 1.dp,
                                color = if (isSelected) CyanPrimary else accent.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.clickable { selectedMuscle = st.muscle }
                        ) {
                            Text(
                                text = if (st.effectiveSets > 0.0) {
                                    "${st.muscle.shortName} • ${setsStr}s"
                                } else {
                                    st.muscle.shortName
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUntouched) TextSecondary else accent,
                                fontWeight = if (isUntouched) FontWeight.Normal else FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MuscleDetailInspectorCard(status: MuscleWeeklyStatus) {
    val accent = if (status.heatLevel == MuscleHeatLevel.UNTOUCHED) TextSecondary else colorForHeatLevel(status.heatLevel)
    val progress = (status.effectiveSets / status.targetFullVolumeSets).toFloat().coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = status.muscle.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${status.heatLevel.label} • ${VolumeCalculator.formatWeight(status.effectiveSets)} sets",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = if (status.heatLevel == MuscleHeatLevel.UNTOUCHED) SurfaceBorder else accent,
                trackColor = SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${status.directSets} direct set(s) + ${status.secondarySets} secondary set(s) (×0.5) = ${VolumeCalculator.formatWeight(status.effectiveSets)} / ${status.targetFullVolumeSets.toInt()} target • ${status.sessionsTrained} session(s)",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            if (status.contributions.isEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "No completed working sets hit this muscle in the selected period.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                status.contributions.forEach { c ->
                    val roleTag = if (c.isPrimary) {
                        "Primary: ${c.workingSets} sets (+${VolumeCalculator.formatWeight(c.effectiveSetsAdded)})"
                    } else {
                        "Secondary: ${c.workingSets} sets (+${VolumeCalculator.formatWeight(c.effectiveSetsAdded)})"
                    }
                    Text(
                        text = "• ${DateFormatters.formatEpochDay(c.workoutDateEpochDay)} — ${c.exerciseName} ($roleTag)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun OrganicAnatomyCanvas(
    label: String,
    silhouetteRaw: android.graphics.Path,
    regions: List<CompiledMuscleRegion>,
    statusByMuscle: Map<TargetMuscle, MuscleWeeklyStatus>,
    periodMode: AnatomyPeriodMode,
    selectedMuscle: TargetMuscle?,
    onSelectMuscle: (TargetMuscle) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(BodyAnatomyPaths.VIEWBOX_WIDTH / BodyAnatomyPaths.VIEWBOX_HEIGHT)
                .pointerInput(regions) {
                    detectTapGestures { offset ->
                        val vx = (offset.x / size.width.toFloat().coerceAtLeast(1f)) * BodyAnatomyPaths.VIEWBOX_WIDTH
                        val vy = (offset.y / size.height.toFloat().coerceAtLeast(1f)) * BodyAnatomyPaths.VIEWBOX_HEIGHT
                        val ix = vx.toInt()
                        val iy = vy.toInt()

                        val exact = regions.firstOrNull { r ->
                            r.hitRegions.any { hr -> hr.contains(ix, iy) }
                        }
                        if (exact != null) {
                            onSelectMuscle(exact.muscle)
                        } else {
                            // Nearest bounding-box center fallback within 18px on 240x480 grid
                            val rect = RectF()
                            var best: TargetMuscle? = null
                            var bestDist = 18f
                            for (r in regions) {
                                for (p in r.rawAndroidPaths) {
                                    p.computeBounds(rect, true)
                                    val d = kotlin.math.hypot(vx - rect.centerX(), vy - rect.centerY())
                                    if (d < bestDist) {
                                        bestDist = d
                                        best = r.muscle
                                    }
                                }
                            }
                            best?.let(onSelectMuscle)
                        }
                    }
                }
        ) {
            val sx = size.width / BodyAnatomyPaths.VIEWBOX_WIDTH
            val sy = size.height / BodyAnatomyPaths.VIEWBOX_HEIGHT

            // 1. Sculpted organic human base silhouette
            val silPath = scaleToComposePath(silhouetteRaw, sx, sy)
            drawPath(path = silPath, color = BodyBaseFill)
            drawPath(
                path = silPath,
                color = BodySeamColor,
                style = Stroke(width = 2.4f, join = StrokeJoin.Round)
            )

            // 2. Smooth cubic-Bezier muscle regions
            for (region in regions) {
                val status = statusByMuscle[region.muscle]
                val heat = status?.heatLevel ?: MuscleHeatLevel.UNTOUCHED
                val isSelected = selectedMuscle == region.muscle

                val fillColor = when (periodMode) {
                    AnatomyPeriodMode.UNTRAINED -> {
                        if (heat == MuscleHeatLevel.UNTOUCHED) UntrainedHighlightFill else Color(0xFF2B313C)
                    }
                    else -> {
                        colorForHeatLevel(heat).copy(alpha = if (heat == MuscleHeatLevel.UNTOUCHED) 0.92f else 0.90f)
                    }
                }

                val strokeColor = when {
                    isSelected -> CyanPrimary
                    periodMode == AnatomyPeriodMode.UNTRAINED && heat == MuscleHeatLevel.UNTOUCHED ->
                        UntrainedHighlightStroke.copy(alpha = 0.7f)
                    else -> BodySeamColor
                }
                val strokeWidth = if (isSelected) 3.6f else 1.8f

                for (rawPath in region.rawAndroidPaths) {
                    val composePath = scaleToComposePath(rawPath, sx, sy)
                    drawPath(path = composePath, color = fillColor)
                    drawPath(
                        path = composePath,
                        color = strokeColor,
                        style = Stroke(width = strokeWidth, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}
