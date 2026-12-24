package com.ironlog.fitnesstracker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ironlog.fitnesstracker.domain.engine.VolumeCalculator
import com.ironlog.fitnesstracker.domain.model.ChartPoint
import com.ironlog.fitnesstracker.ui.theme.CyanPrimary
import com.ironlog.fitnesstracker.ui.theme.SurfaceBorder
import com.ironlog.fitnesstracker.ui.theme.SurfaceCard
import com.ironlog.fitnesstracker.ui.theme.SurfaceElevated
import com.ironlog.fitnesstracker.ui.theme.TextSecondary
import kotlin.math.abs

@Composable
fun InteractiveLineChartCard(
    title: String,
    unit: String,
    points: List<ChartPoint>,
    accentColor: Color = CyanPrimary,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(points) { mutableIntStateOf((points.size - 1).coerceAtLeast(0)) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, SurfaceBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val selected = points.getOrNull(selectedIndex)
                if (selected != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${selected.label} • ${VolumeCalculator.formatWeight(selected.value)} $unit",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No valid data points in this range",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                val minVal = points.minOf { it.value }
                val maxVal = points.maxOf { it.value }
                val range = (maxVal - minVal).takeIf { it > 0.0001 } ?: (maxVal.coerceAtLeast(1.0) * 0.25)
                val yMin = (minVal - range * 0.15).coerceAtLeast(0.0)
                val yMax = maxVal + range * 0.15

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Y-axis ticks
                    Column(
                        modifier = Modifier
                            .height(150.dp)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = VolumeCalculator.formatWeight(yMax),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = VolumeCalculator.formatWeight((yMin + yMax) / 2.0),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = VolumeCalculator.formatWeight(yMin),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .pointerInput(points) {
                                detectTapGestures { offset ->
                                    if (points.size == 1) {
                                        selectedIndex = 0
                                    } else {
                                        val pad = 16f
                                        val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
                                        val stepX = usableW / (points.size - 1)
                                        var nearest = 0
                                        var minDist = Float.MAX_VALUE
                                        points.indices.forEach { i ->
                                            val x = pad + i * stepX
                                            val d = abs(offset.x - x)
                                            if (d < minDist) {
                                                minDist = d
                                                nearest = i
                                            }
                                        }
                                        selectedIndex = nearest
                                    }
                                }
                            }
                    ) {
                        val padX = 16f
                        val padY = 14f
                        val chartW = (size.width - padX * 2f).coerceAtLeast(1f)
                        val chartH = (size.height - padY * 2f).coerceAtLeast(1f)

                        // Horizontal guide lines
                        for (g in 0..2) {
                            val gy = padY + chartH * (g / 2f)
                            drawLine(
                                color = SurfaceBorder,
                                start = Offset(padX, gy),
                                end = Offset(size.width - padX, gy),
                                strokeWidth = 1.5f
                            )
                        }

                        val coords = points.mapIndexed { i, pt ->
                            val x = if (points.size == 1) {
                                size.width / 2f
                            } else {
                                padX + (i.toFloat() / (points.size - 1)) * chartW
                            }
                            val norm = ((pt.value - yMin) / (yMax - yMin).coerceAtLeast(0.001)).toFloat()
                            val y = padY + chartH * (1f - norm.coerceIn(0f, 1f))
                            Offset(x, y)
                        }

                        if (coords.size >= 2) {
                            val linePath = Path().apply {
                                moveTo(coords.first().x, coords.first().y)
                                for (i in 1 until coords.size) {
                                    lineTo(coords[i].x, coords[i].y)
                                }
                            }
                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(coords.last().x, padY + chartH)
                                lineTo(coords.first().x, padY + chartH)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.28f),
                                        accentColor.copy(alpha = 0.02f)
                                    ),
                                    startY = padY,
                                    endY = padY + chartH
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = accentColor,
                                style = Stroke(width = 5f, cap = StrokeCap.Round)
                            )
                        }

                        coords.forEachIndexed { idx, pt ->
                            val isSelected = idx == selectedIndex
                            if (isSelected) {
                                drawLine(
                                    color = accentColor.copy(alpha = 0.35f),
                                    start = Offset(pt.x, padY),
                                    end = Offset(pt.x, padY + chartH),
                                    strokeWidth = 2f
                                )
                                drawCircle(
                                    color = accentColor.copy(alpha = 0.25f),
                                    radius = 15f,
                                    center = pt
                                )
                            }
                            drawCircle(
                                color = if (isSelected) accentColor else SurfaceElevated,
                                radius = if (isSelected) 8f else 6f,
                                center = pt
                            )
                            drawCircle(
                                color = accentColor,
                                radius = if (isSelected) 8f else 6f,
                                center = pt,
                                style = Stroke(width = 3f)
                            )
                        }
                    }
                }

                // X-axis first / selected / last labels
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = points.first().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    if (points.size > 2) {
                        Text(
                            text = "Tap any point to inspect",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    if (points.size > 1) {
                        Text(
                            text = points.last().label,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InteractiveBarChartCard(
    title: String,
    unit: String,
    bars: List<Pair<String, Double>>,
    accentColor: Color = CyanPrimary,
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(bars) { mutableIntStateOf((bars.size - 1).coerceAtLeast(0)) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, SurfaceBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                bars.getOrNull(selectedIdx)?.let { (lbl, v) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "Wk $lbl • ${VolumeCalculator.formatWeight(v)} $unit",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (bars.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No workouts recorded in this range",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                val maxVal = bars.maxOf { it.second }.coerceAtLeast(1.0)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .pointerInput(bars) {
                            detectTapGestures { offset ->
                                val slotW = size.width / bars.size.toFloat()
                                val tapped = (offset.x / slotW).toInt().coerceIn(0, bars.lastIndex)
                                selectedIdx = tapped
                            }
                        }
                ) {
                    val slotW = size.width / bars.size.toFloat()
                    val barW = (slotW * 0.55f).coerceIn(14f, 64f)
                    val bottomPad = 8f
                    val maxH = size.height - bottomPad - 10f

                    bars.forEachIndexed { idx, (_, value) ->
                        val h = ((value / maxVal).toFloat() * maxH).coerceAtLeast(6f)
                        val x = idx * slotW + (slotW - barW) / 2f
                        val y = size.height - bottomPad - h
                        val color = if (idx == selectedIdx) accentColor else accentColor.copy(alpha = 0.42f)
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x, y),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(bars.first().first, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    if (bars.size > 1) {
                        Text(bars.last().first, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}
