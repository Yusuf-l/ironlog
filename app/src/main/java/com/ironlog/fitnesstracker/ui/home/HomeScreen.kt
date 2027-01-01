package com.ironlog.fitnesstracker.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordType
import com.ironlog.fitnesstracker.domain.engine.VolumeCalculator
import com.ironlog.fitnesstracker.ui.components.CategoryBadge
import com.ironlog.fitnesstracker.ui.components.DateFormatters
import com.ironlog.fitnesstracker.ui.components.HeatRedColor
import com.ironlog.fitnesstracker.ui.components.HeatYellowColor
import com.ironlog.fitnesstracker.ui.components.MetricTile
import com.ironlog.fitnesstracker.ui.theme.CyanPrimary
import com.ironlog.fitnesstracker.ui.theme.EmeraldContainer
import com.ironlog.fitnesstracker.ui.theme.EmeraldPositive
import com.ironlog.fitnesstracker.ui.theme.GoldContainer
import com.ironlog.fitnesstracker.ui.theme.GoldPr
import com.ironlog.fitnesstracker.ui.theme.SurfaceBorder
import com.ironlog.fitnesstracker.ui.theme.SurfaceCard
import com.ironlog.fitnesstracker.ui.theme.SurfaceElevated
import com.ironlog.fitnesstracker.ui.theme.TextPrimary
import com.ironlog.fitnesstracker.ui.theme.TextSecondary
import com.ironlog.fitnesstracker.ui.theme.accentColor

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToWorkout: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToProgress: () -> Unit
) {
    val summary by viewModel.dashboardState.collectAsStateWithLifecycle()
    val weeklyAnatomy by viewModel.weeklyAnatomyState.collectAsStateWithLifecycle()
    val cycle = summary.cycleStatus
    val nextCat = cycle.nextRecommendedCategory
    var showRecentPrs by rememberSaveable { mutableStateOf(true) }
    var showRecentImprovements by rememberSaveable { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // App Greeting / Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "IronLog",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Push → Pull → Leg & Abs • Offline Tracker",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                if (summary.hasActiveWorkout && summary.activeWorkoutCategory != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldContainer,
                        border = BorderStroke(1.dp, EmeraldPositive.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable(onClick = onNavigateToWorkout)
                    ) {
                        Text(
                            text = "LIVE: ${summary.activeWorkoutCategory!!.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPositive,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Cycle Position + Next Recommended Workout Hero Card
        item {
            val accent = nextCat.accentColor()
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "CURRENT CYCLE POSITION",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // 3-step visual cycle strip: Push -> Pull -> Leg & Abs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        cycle.cycleOrder.forEachIndexed { idx, cat ->
                            val isNext = cat == nextCat
                            val isLast = cat == cycle.lastCompletedCategory
                            val catAccent = cat.accentColor()
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    isNext -> catAccent.copy(alpha = 0.22f)
                                    isLast -> SurfaceElevated
                                    else -> SurfaceElevated.copy(alpha = 0.5f)
                                },
                                border = BorderStroke(
                                    width = if (isNext) 1.5.dp else 1.dp,
                                    color = if (isNext) catAccent else SurfaceBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = cat.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isNext) catAccent else TextPrimary,
                                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = when {
                                            isNext -> "UP NEXT"
                                            isLast -> "LAST"
                                            else -> "Step ${idx + 1}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isNext) catAccent else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Next Recommended: ${nextCat.displayName}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = nextCat.muscleSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            if (summary.hasActiveWorkout) {
                                onNavigateToWorkout()
                            } else {
                                viewModel.startRecommendedWorkout(nextCat, onNavigateToWorkout)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (summary.hasActiveWorkout) {
                                "Resume ${summary.activeWorkoutCategory?.displayName ?: ""} Workout"
                            } else {
                                "Start ${nextCat.displayName} Workout"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // KPI Metrics Row 1 & 2
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Workouts This Week",
                    value = "${summary.workoutsThisWeek}",
                    subtitle = "Last 7 days",
                    accent = CyanPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Total Workouts",
                    value = "${summary.totalCompletedWorkouts}",
                    subtitle = "All time",
                    accent = EmeraldPositive,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            MetricTile(
                label = "Weekly Training Volume",
                value = "${VolumeCalculator.formatWeight(summary.weeklyTrainingVolumeKg)} kg",
                subtitle = "Completed weighted & drop-set volume this week",
                accent = CyanPrimary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Weekly Body Anatomy Quick-Access Card (Monday–Sunday cycle)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToProgress),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WEEKLY MUSCLE ANATOMY (MON–SUN)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${weeklyAnatomy.highOrFullCount} High/Full",
                                style = MaterialTheme.typography.titleSmall,
                                color = HeatRedColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${weeklyAnatomy.lightOrModerateCount} Active",
                                style = MaterialTheme.typography.titleSmall,
                                color = HeatYellowColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Tap to open Front & Back body map • Resets Monday",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open body anatomy",
                        tint = CyanPrimary
                    )
                }
            }
        }

        // Last Completed Workout Card
        if (summary.lastCompletedCategory != null && summary.lastCompletedDateEpochDay != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onNavigateToHistory),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    border = BorderStroke(1.dp, SurfaceBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LAST COMPLETED WORKOUT",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryBadge(summary.lastCompletedCategory!!)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = DateFormatters.formatEpochDay(summary.lastCompletedDateEpochDay!!),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${summary.lastCompletedExerciseCount} exercises • ${VolumeCalculator.formatWeight(summary.lastCompletedVolumeKg)} kg volume",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open history",
                            tint = TextSecondary
                        )
                    }
                }
            }
        }

        // Collapsible Recent Personal Records
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, SurfaceBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showRecentPrs = !showRecentPrs }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = GoldPr,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Recent Personal Records",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (summary.recentPersonalRecords.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = GoldContainer
                            ) {
                                Text(
                                    text = "${summary.recentPersonalRecords.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldPr,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showRecentPrs) {
                            Text(
                                text = "See all",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanPrimary,
                                modifier = Modifier
                                    .clickable(onClick = onNavigateToProgress)
                                    .padding(end = 8.dp)
                            )
                        }
                        Icon(
                            imageVector = if (showRecentPrs) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (showRecentPrs) "Collapse personal records" else "Expand personal records",
                            tint = TextSecondary
                        )
                    }
                }
            }
        }

        if (showRecentPrs) {
            if (summary.recentPersonalRecords.isEmpty()) {
                item {
                    Text(
                        text = "Complete workouts to start tracking your personal records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            } else {
                items(summary.recentPersonalRecords, key = { it.id }) { pr ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(GoldContainer, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = GoldPr,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = pr.exerciseNameSnapshot,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${pr.recordType.displayName} • ${DateFormatters.formatEpochDay(pr.achievedDateEpochDay)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            val isTimedPr = VolumeCalculator.isTimedHoldExercise(pr.exerciseNameSnapshot)
                            val formattedValue = when (pr.recordType) {
                                PersonalRecordType.MAX_WEIGHT -> "${VolumeCalculator.formatWeight(pr.value)} kg"
                                PersonalRecordType.MAX_REPS ->
                                    if (isTimedPr) "${pr.value.toInt()}s" else "${pr.value.toInt()} reps"
                                PersonalRecordType.MAX_SET_VOLUME -> "${VolumeCalculator.formatWeight(pr.value)} kg"
                                PersonalRecordType.ESTIMATED_1RM -> "${VolumeCalculator.formatWeight(pr.value)} kg"
                            }
                            Text(
                                text = formattedValue,
                                style = MaterialTheme.typography.titleSmall,
                                color = GoldPr,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Collapsible Recent Performance Improvements
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, SurfaceBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showRecentImprovements = !showRecentImprovements }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = null,
                            tint = EmeraldPositive,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Recent Performance Improvements",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (summary.recentImprovements.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = EmeraldContainer
                            ) {
                                Text(
                                    text = "${summary.recentImprovements.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPositive,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = if (showRecentImprovements) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (showRecentImprovements) "Collapse improvements" else "Expand improvements",
                        tint = TextSecondary
                    )
                }
            }
        }

        if (showRecentImprovements) {
            if (summary.recentImprovements.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Log your next Push or Pull session to automatically highlight exercise-by-exercise improvements here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(summary.recentImprovements) { imp ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, EmeraldPositive.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = imp.exerciseName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${imp.summary} • ${DateFormatters.formatEpochDay(imp.workoutDateEpochDay)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = imp.deltaText,
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldPositive,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
