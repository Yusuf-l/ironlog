package com.ironlog.fitnesstracker.ui.components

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle.*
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

val HeatRedColor = Color(0xFFEF4444)
val HeatYellowColor = Color(0xFFFACC15)
val HeatNeutralFill = Color(0xFF232D3F)
val BodySilhouetteFill = Color(0xFF151C28)
val BodySilhouetteStroke = Color(0xFF3A4963)

private data class MuscleRegion(
    val muscle: TargetMuscle,
    val polygons: List<List<Pair<Float, Float>>> // normalized [0..1] coordinates on a 1:2 canvas
)

private fun mirrorX(poly: List<Pair<Float, Float>>): List<Pair<Float, Float>> =
    poly.map { (x, y) -> (1f - x) to y }

private fun symmetricPair(leftPoly: List<Pair<Float, Float>>): List<List<Pair<Float, Float>>> =
    listOf(leftPoly, mirrorX(leftPoly))

private val FRONT_MUSCLE_REGIONS: List<MuscleRegion> = listOf(
    // Upper Traps (neck-shoulder slope)
    MuscleRegion(
        UPPER_TRAPS,
        symmetricPair(listOf(0.43f to 0.145f, 0.31f to 0.178f, 0.34f to 0.205f, 0.45f to 0.175f))
    ),
    // Side Delts (outer shoulder cap)
    MuscleRegion(
        SIDE_DELTS,
        symmetricPair(listOf(0.27f to 0.19f, 0.21f to 0.22f, 0.205f to 0.275f, 0.255f to 0.265f))
    ),
    // Front Delts (anterior shoulder)
    MuscleRegion(
        FRONT_DELTS,
        symmetricPair(listOf(0.32f to 0.19f, 0.265f to 0.20f, 0.25f to 0.27f, 0.315f to 0.258f))
    ),
    // Upper Chest (clavicular pec)
    MuscleRegion(
        UPPER_CHEST,
        symmetricPair(listOf(0.49f to 0.205f, 0.335f to 0.205f, 0.325f to 0.242f, 0.49f to 0.242f))
    ),
    // Mid Chest (sternal pec)
    MuscleRegion(
        MID_CHEST,
        symmetricPair(listOf(0.49f to 0.246f, 0.322f to 0.246f, 0.325f to 0.285f, 0.49f to 0.285f))
    ),
    // Lower Chest (inferior pec contour)
    MuscleRegion(
        LOWER_CHEST,
        symmetricPair(listOf(0.49f to 0.289f, 0.332f to 0.289f, 0.36f to 0.316f, 0.49f to 0.312f))
    ),
    // Biceps (inner upper arm)
    MuscleRegion(
        BICEPS,
        symmetricPair(listOf(0.285f to 0.278f, 0.235f to 0.282f, 0.215f to 0.375f, 0.265f to 0.372f))
    ),
    // Brachialis (outer lateral upper arm strip)
    MuscleRegion(
        BRACHIALIS,
        symmetricPair(listOf(0.23f to 0.285f, 0.198f to 0.288f, 0.18f to 0.372f, 0.21f to 0.372f))
    ),
    // Forearms
    MuscleRegion(
        FOREARMS,
        symmetricPair(listOf(0.245f to 0.388f, 0.175f to 0.39f, 0.135f to 0.505f, 0.195f to 0.505f))
    ),
    // Upper Abs
    MuscleRegion(
        UPPER_ABS,
        listOf(listOf(0.43f to 0.324f, 0.57f to 0.324f, 0.565f to 0.405f, 0.435f to 0.405f))
    ),
    // Lower Abs
    MuscleRegion(
        LOWER_ABS,
        listOf(listOf(0.438f to 0.412f, 0.562f to 0.412f, 0.545f to 0.492f, 0.455f to 0.492f))
    ),
    // Obliques / Core
    MuscleRegion(
        OBLIQUES_CORE,
        symmetricPair(listOf(0.355f to 0.326f, 0.422f to 0.326f, 0.426f to 0.478f, 0.365f to 0.465f))
    ),
    // Quads
    MuscleRegion(
        QUADS,
        symmetricPair(listOf(0.355f to 0.515f, 0.485f to 0.525f, 0.47f to 0.725f, 0.365f to 0.725f))
    ),
    // Calves (visible slightly lower leg front-side)
    MuscleRegion(
        CALVES,
        symmetricPair(listOf(0.372f to 0.765f, 0.462f to 0.765f, 0.448f to 0.915f, 0.382f to 0.915f))
    )
)

private val BACK_MUSCLE_REGIONS: List<MuscleRegion> = listOf(
    // Upper Traps
    MuscleRegion(
        UPPER_TRAPS,
        listOf(listOf(0.43f to 0.145f, 0.57f to 0.145f, 0.67f to 0.205f, 0.50f to 0.23f, 0.33f to 0.205f))
    ),
    // Side Delts
    MuscleRegion(
        SIDE_DELTS,
        symmetricPair(listOf(0.255f to 0.195f, 0.205f to 0.22f, 0.20f to 0.275f, 0.248f to 0.265f))
    ),
    // Rear Delts
    MuscleRegion(
        REAR_DELTS,
        symmetricPair(listOf(0.32f to 0.20f, 0.258f to 0.202f, 0.25f to 0.268f, 0.325f to 0.262f))
    ),
    // External Rotators (infraspinatus / teres area below rear delt)
    MuscleRegion(
        EXTERNAL_ROTATORS,
        symmetricPair(listOf(0.385f to 0.235f, 0.325f to 0.242f, 0.328f to 0.288f, 0.39f to 0.28f))
    ),
    // Mid Back (Rhomboids / Mid Traps)
    MuscleRegion(
        MID_BACK,
        listOf(listOf(0.40f to 0.228f, 0.60f to 0.228f, 0.585f to 0.335f, 0.415f to 0.335f))
    ),
    // Lats
    MuscleRegion(
        LATS,
        symmetricPair(listOf(0.325f to 0.292f, 0.408f to 0.295f, 0.42f to 0.412f, 0.355f to 0.405f))
    ),
    // Lower Back (Erectors)
    MuscleRegion(
        LOWER_BACK,
        listOf(listOf(0.425f to 0.345f, 0.575f to 0.345f, 0.56f to 0.468f, 0.44f to 0.468f))
    ),
    // Triceps Long Head (inner posterior upper arm)
    MuscleRegion(
        TRICEPS_LONG_HEAD,
        symmetricPair(listOf(0.285f to 0.278f, 0.242f to 0.28f, 0.225f to 0.375f, 0.268f to 0.372f))
    ),
    // Triceps Lateral & Medial Head (outer posterior upper arm)
    MuscleRegion(
        TRICEPS_LATERAL_MEDIAL,
        symmetricPair(listOf(0.238f to 0.282f, 0.198f to 0.285f, 0.18f to 0.374f, 0.22f to 0.374f))
    ),
    // Forearms
    MuscleRegion(
        FOREARMS,
        symmetricPair(listOf(0.245f to 0.388f, 0.175f to 0.39f, 0.135f to 0.505f, 0.195f to 0.505f))
    ),
    // Glutes
    MuscleRegion(
        GLUTES,
        symmetricPair(listOf(0.365f to 0.478f, 0.495f to 0.478f, 0.492f to 0.575f, 0.36f to 0.565f))
    ),
    // Hamstrings
    MuscleRegion(
        HAMSTRINGS,
        symmetricPair(listOf(0.362f to 0.582f, 0.485f to 0.582f, 0.468f to 0.728f, 0.37f to 0.728f))
    ),
    // Calves
    MuscleRegion(
        CALVES,
        symmetricPair(listOf(0.372f to 0.758f, 0.465f to 0.758f, 0.448f to 0.915f, 0.382f to 0.915f))
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyBodyAnatomySection(
    summary: WeeklyAnatomySummary,
    weekOffset: Int,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMuscle by remember { mutableStateOf<TargetMuscle?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Monday-to-Sunday Week Selector Header
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, SurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrevWeek) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${DateFormatters.formatEpochDay(summary.weekStartEpochDay)} – ${DateFormatters.formatEpochDay(summary.weekEndEpochDay)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (weekOffset == 0) {
                                "This Week • Resets every Monday (${summary.workoutCountInWeek} workouts)"
                            } else {
                                "${summary.workoutCountInWeek} completed workout(s) in this Mon–Sun cycle"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onNextWeek, enabled = weekOffset < 0) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next week",
                            tint = if (weekOffset < 0) TextPrimary else TextSecondary.copy(alpha = 0.3f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Legend Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = HeatRedColor, text = "2+ Primary (${summary.redCount})")
                    LegendDot(color = HeatYellowColor, text = "1 Primary (${summary.yellowCount})")
                    LegendDot(color = HeatNeutralFill, text = "None (${summary.uncoloredCount})")
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Rule: 2 Secondary exercises = 1 Primary hit • Tap any muscle to inspect",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }

        // 2. Side-by-Side Front & Back Anatomy Cards
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, SurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnatomyBodyCanvas(
                    title = "FRONT",
                    regions = FRONT_MUSCLE_REGIONS,
                    statusByMuscle = summary.musclesByTarget,
                    selectedMuscle = selectedMuscle,
                    onSelectMuscle = { selectedMuscle = it },
                    modifier = Modifier.weight(1f)
                )
                AnatomyBodyCanvas(
                    title = "BACK",
                    regions = BACK_MUSCLE_REGIONS,
                    statusByMuscle = summary.musclesByTarget,
                    selectedMuscle = selectedMuscle,
                    onSelectMuscle = { selectedMuscle = it },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Tapped Muscle Detail Inspector
        selectedMuscle?.let { muscle ->
            val st = summary.musclesByTarget[muscle]
            if (st != null) {
                MuscleDetailInspectorCard(status = st)
            }
        }

        // 4. Full Muscle Region Breakdown Chips (Grouped by Heat Level)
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
                    text = "Weekly Muscle Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                val sortedStatuses = summary.musclesByTarget.values.sortedWith(
                    compareByDescending<MuscleWeeklyStatus> { it.primaryEquivalent }
                        .thenBy { it.muscle.displayName }
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sortedStatuses.forEach { st ->
                        val isSelected = selectedMuscle == st.muscle
                        val accent = heatColorFor(st.heatLevel)
                        val bg = when (st.heatLevel) {
                            MuscleHeatLevel.HIGH_RED -> HeatRedColor.copy(alpha = 0.22f)
                            MuscleHeatLevel.MODERATE_YELLOW -> HeatYellowColor.copy(alpha = 0.20f)
                            MuscleHeatLevel.NONE -> SurfaceElevated
                        }
                        val scoreStr = VolumeCalculator.formatWeight(st.primaryEquivalent)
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
                                text = if (st.primaryEquivalent > 0.0) {
                                    "${st.muscle.shortName} ($scoreStr)"
                                } else {
                                    st.muscle.shortName
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (st.heatLevel == MuscleHeatLevel.NONE) TextSecondary else accent,
                                fontWeight = if (st.heatLevel == MuscleHeatLevel.NONE) FontWeight.Normal else FontWeight.SemiBold,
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
    val accent = when (status.heatLevel) {
        MuscleHeatLevel.HIGH_RED -> HeatRedColor
        MuscleHeatLevel.MODERATE_YELLOW -> HeatYellowColor
        MuscleHeatLevel.NONE -> TextSecondary
    }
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
                        text = "${status.heatLevel.label} (${VolumeCalculator.formatWeight(status.primaryEquivalent)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${status.primaryHits} primary + ${status.secondaryHits} secondary = ${VolumeCalculator.formatWeight(status.primaryEquivalent)} primary-equivalent",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            if (status.contributions.isEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "No completed exercises hit this muscle during this Mon–Sun cycle.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                status.contributions.forEach { c ->
                    val roleTag = if (c.isPrimary) "Primary (+1.0)" else "Secondary (+0.5)"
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
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary
        )
    }
}

@Composable
private fun AnatomyBodyCanvas(
    title: String,
    regions: List<MuscleRegion>,
    statusByMuscle: Map<TargetMuscle, MuscleWeeklyStatus>,
    selectedMuscle: TargetMuscle?,
    onSelectMuscle: (TargetMuscle) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.50f)
                .pointerInput(regions) {
                    detectTapGestures { offset ->
                        val nx = offset.x / size.width.toFloat().coerceAtLeast(1f)
                        val ny = offset.y / size.height.toFloat().coerceAtLeast(1f)
                        // Check polygon containment first
                        val exact = regions.firstOrNull { region ->
                            region.polygons.any { poly -> pointInPolygon(nx, ny, poly) }
                        }
                        if (exact != null) {
                            onSelectMuscle(exact.muscle)
                        } else {
                            // Nearest muscle region centroid within reasonable radius
                            var best: TargetMuscle? = null
                            var bestDist = 0.08f
                            regions.forEach { region ->
                                region.polygons.forEach { poly ->
                                    val cx = poly.map { it.first }.average().toFloat()
                                    val cy = poly.map { it.second }.average().toFloat()
                                    val d = kotlin.math.hypot(nx - cx, ny - cy)
                                    if (d < bestDist) {
                                        bestDist = d
                                        best = region.muscle
                                    }
                                }
                            }
                            best?.let(onSelectMuscle)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height

            // 1. Clean human figure base silhouette (head, neck, torso, limbs)
            drawHeadAndSilhouette(w, h)

            // 2. Draw each individual anatomical muscle polygon colored by weekly heat
            for (region in regions) {
                val status = statusByMuscle[region.muscle]
                val heat = status?.heatLevel ?: MuscleHeatLevel.NONE
                val fillColor = when (heat) {
                    MuscleHeatLevel.HIGH_RED -> HeatRedColor.copy(alpha = 0.88f)
                    MuscleHeatLevel.MODERATE_YELLOW -> HeatYellowColor.copy(alpha = 0.86f)
                    MuscleHeatLevel.NONE -> HeatNeutralFill
                }
                val isSelected = selectedMuscle == region.muscle
                val strokeColor = if (isSelected) CyanPrimary else Color(0xFF0D1117)
                val strokeWidth = if (isSelected) 4f else 2f

                for (poly in region.polygons) {
                    val path = buildPolyPath(poly, w, h)
                    drawPath(path = path, color = fillColor)
                    drawPath(
                        path = path,
                        color = strokeColor,
                        style = Stroke(width = strokeWidth, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawHeadAndSilhouette(w: Float, h: Float) {
    // Head
    drawCircle(
        color = BodySilhouetteFill,
        radius = w * 0.095f,
        center = Offset(w * 0.50f, h * 0.075f)
    )
    drawCircle(
        color = BodySilhouetteStroke,
        radius = w * 0.095f,
        center = Offset(w * 0.50f, h * 0.075f),
        style = Stroke(width = 2.2f)
    )

    // Neck + Torso + Arms + Legs silhouette outline
    val bodyOutline = listOf(
        0.44f to 0.125f, 0.56f to 0.125f,
        0.58f to 0.165f, 0.74f to 0.185f, 0.81f to 0.225f,
        0.875f to 0.515f, 0.815f to 0.535f, 0.755f to 0.37f,
        0.66f to 0.31f, 0.65f to 0.495f, 0.645f to 0.74f,
        0.635f to 0.945f, 0.545f to 0.955f, 0.52f to 0.59f,
        0.50f to 0.56f, 0.48f to 0.59f, 0.455f to 0.955f,
        0.365f to 0.945f, 0.355f to 0.74f, 0.35f to 0.495f,
        0.34f to 0.31f, 0.245f to 0.37f, 0.185f to 0.535f,
        0.125f to 0.515f, 0.19f to 0.225f, 0.26f to 0.185f,
        0.42f to 0.165f
    )
    val path = buildPolyPath(bodyOutline, w, h)
    drawPath(path = path, color = BodySilhouetteFill)
    drawPath(
        path = path,
        color = BodySilhouetteStroke,
        style = Stroke(width = 2.2f, join = StrokeJoin.Round)
    )
}

private fun buildPolyPath(points: List<Pair<Float, Float>>, w: Float, h: Float): Path {
    return Path().apply {
        points.forEachIndexed { idx, (nx, ny) ->
            val x = nx * w
            val y = ny * h
            if (idx == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

private fun pointInPolygon(x: Float, y: Float, poly: List<Pair<Float, Float>>): Boolean {
    var inside = false
    var j = poly.lastIndex
    for (i in poly.indices) {
        val (xi, yi) = poly[i]
        val (xj, yj) = poly[j]
        val intersects = ((yi > y) != (yj > y)) &&
            (x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { it != 0f } ?: 1e-6f) + xi)
        if (intersects) inside = !inside
        j = i
    }
    return inside
}

private fun heatColorFor(level: MuscleHeatLevel): Color = when (level) {
    MuscleHeatLevel.HIGH_RED -> HeatRedColor
    MuscleHeatLevel.MODERATE_YELLOW -> HeatYellowColor
    MuscleHeatLevel.NONE -> SurfaceBorder
}
