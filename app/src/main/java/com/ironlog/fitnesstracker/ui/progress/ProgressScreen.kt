package com.ironlog.fitnesstracker.ui.progress

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordType
import com.ironlog.fitnesstracker.data.local.entity.TimeRangeFilter
import com.ironlog.fitnesstracker.domain.engine.VolumeCalculator
import com.ironlog.fitnesstracker.ui.components.CategoryBadge
import com.ironlog.fitnesstracker.ui.components.DateFormatters
import com.ironlog.fitnesstracker.ui.components.EmptyStateCard
import com.ironlog.fitnesstracker.ui.components.InteractiveBarChartCard
import com.ironlog.fitnesstracker.ui.components.InteractiveLineChartCard
import com.ironlog.fitnesstracker.ui.components.MetricTile
import com.ironlog.fitnesstracker.ui.components.MuscleTagRow
import com.ironlog.fitnesstracker.ui.components.WeeklyBodyAnatomySection
import com.ironlog.fitnesstracker.ui.theme.CyanPrimary
import com.ironlog.fitnesstracker.ui.theme.EmeraldPositive
import com.ironlog.fitnesstracker.ui.theme.GoldContainer
import com.ironlog.fitnesstracker.ui.theme.GoldPr
import com.ironlog.fitnesstracker.ui.theme.SurfaceBorder
import com.ironlog.fitnesstracker.ui.theme.SurfaceCard
import com.ironlog.fitnesstracker.ui.theme.SurfaceElevated
import com.ironlog.fitnesstracker.ui.theme.TextSecondary
import com.ironlog.fitnesstracker.ui.theme.VioletDropSet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(viewModel: ProgressViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showExerciseSelector by remember { mutableStateOf(false) }

    if (showExerciseSelector) {
        ExerciseSelectorDialog(
            exercises = state.exercises,
            onSelect = {
                viewModel.selectExercise(it.id)
                showExerciseSelector = false
            },
            onDismiss = { showExerciseSelector = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Progress & Analytics",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ProgressTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = state.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ProgressTab.entries.size
                        ),
                        label = { Text(tab.label, maxLines = 1) }
                    )
                }
            }
        }

        // Time range filter chips (for Charts & Weekly Frequency)
        if (state.selectedTab == ProgressTab.ANALYTICS || state.selectedTab == ProgressTab.FREQUENCY) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TimeRangeFilter.entries.forEach { range ->
                        FilterChip(
                            selected = state.selectedRange == range,
                            onClick = { viewModel.selectRange(range) },
                            label = { Text(range.label) }
                        )
                    }
                }
            }
        }

        when (state.selectedTab) {
            ProgressTab.ANATOMY -> {
                item {
                    WeeklyBodyAnatomySection(
                        summary = state.weeklyAnatomy,
                        periodMode = state.anatomyPeriodMode,
                        weekOffset = state.weekOffset,
                        onSelectPeriodMode = { viewModel.selectAnatomyPeriodMode(it) },
                        onPrevWeek = { viewModel.stepWeek(-1) },
                        onNextWeek = { viewModel.stepWeek(1) }
                    )
                }
            }

            ProgressTab.ANALYTICS -> {
                val selectedEx = state.exercises.firstOrNull { it.id == state.selectedExerciseId }
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showExerciseSelector = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SELECTED EXERCISE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanPrimary
                                )
                                Text(
                                    text = selectedEx?.name ?: "Select an exercise",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (selectedEx != null) {
                                    Text(
                                        text = "${selectedEx.equipment.displayName} • ${selectedEx.loadType.displayName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    MuscleTagRow(
                                        primaryMuscles = selectedEx.effectivePrimaryMuscles,
                                        secondaryMuscles = selectedEx.secondaryMuscles,
                                        compact = true
                                    )
                                }
                            }
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Change exercise")
                        }
                    }
                }

                val stats = state.exerciseStats
                if (stats != null) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                label = "Latest Max Weight",
                                value = stats.latestMaxWeightKg?.let { "${VolumeCalculator.formatWeight(it)} kg" } ?: "—",
                                subtitle = "${stats.sessionCount} session(s)",
                                accent = CyanPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Latest Est. 1RM",
                                value = stats.latestBest1RmKg?.let { "${VolumeCalculator.formatWeight(it)} kg" } ?: "—",
                                subtitle = "Epley formula",
                                accent = GoldPr,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                label = "Latest Session Vol",
                                value = stats.latestTotalVolumeKg?.let { "${VolumeCalculator.formatWeight(it)} kg" } ?: "—",
                                subtitle = "${stats.totalValidSets} valid sets",
                                accent = EmeraldPositive,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Latest Total Reps",
                                value = stats.latestTotalReps?.toString() ?: "—",
                                subtitle = "Completed reps",
                                accent = VioletDropSet,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        InteractiveLineChartCard(
                            title = "Weight Progression",
                            unit = "kg",
                            points = stats.weightProgression,
                            accentColor = CyanPrimary
                        )
                    }
                    item {
                        InteractiveLineChartCard(
                            title = "Estimated 1RM Progression",
                            unit = "kg",
                            points = stats.estimated1RmProgression,
                            accentColor = GoldPr
                        )
                    }
                    item {
                        InteractiveLineChartCard(
                            title = "Training Volume Progression",
                            unit = "kg",
                            points = stats.volumeProgression,
                            accentColor = EmeraldPositive
                        )
                    }
                    item {
                        InteractiveLineChartCard(
                            title = "Repetition Progression",
                            unit = "reps",
                            points = stats.repsProgression,
                            accentColor = VioletDropSet
                        )
                    }
                }
            }

            ProgressTab.PERSONAL_RECORDS -> {
                if (state.allPersonalRecords.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.EmojiEvents,
                            title = "No Personal Records Yet",
                            message = "Complete workouts to automatically calculate Max Weight, Max Reps, Max Set Volume, and Estimated 1RM."
                        )
                    }
                } else {
                    val grouped = state.allPersonalRecords
                        .groupBy { it.exerciseNameSnapshot }
                        .entries
                        .sortedBy { it.key }
                    items(grouped, key = { it.key }) { (exName, records) ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                            border = BorderStroke(1.dp, SurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = exName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val isTimedEx = VolumeCalculator.isTimedHoldExercise(exName)
                                    records.sortedBy { it.recordType.ordinal }.forEach { pr ->
                                        val valStr = when (pr.recordType) {
                                            PersonalRecordType.MAX_WEIGHT -> "${VolumeCalculator.formatWeight(pr.value)} kg"
                                            PersonalRecordType.MAX_REPS ->
                                                if (isTimedEx) "${pr.value.toInt()}s" else "${pr.value.toInt()} reps"
                                            PersonalRecordType.MAX_SET_VOLUME -> "${VolumeCalculator.formatWeight(pr.value)} kg"
                                            PersonalRecordType.ESTIMATED_1RM -> "${VolumeCalculator.formatWeight(pr.value)} kg"
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = GoldContainer.copy(alpha = 0.55f),
                                            border = BorderStroke(1.dp, GoldPr.copy(alpha = 0.35f))
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                                Text(
                                                    text = pr.recordType.displayName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                                Text(
                                                    text = valStr,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = GoldPr,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = DateFormatters.formatEpochDay(pr.achievedDateEpochDay),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ProgressTab.FREQUENCY -> {
                item {
                    InteractiveBarChartCard(
                        title = "Workouts per Week",
                        unit = "sessions",
                        bars = state.frequencyPoints.map { it.weekLabel to it.workoutCount.toDouble() },
                        accentColor = CyanPrimary
                    )
                }
                item {
                    InteractiveBarChartCard(
                        title = "Weekly Training Volume",
                        unit = "kg",
                        bars = state.frequencyPoints.map { it.weekLabel to it.totalVolumeKg },
                        accentColor = EmeraldPositive
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ExerciseSelectorDialog(
    exercises: List<ExerciseEntity>,
    onSelect: (ExerciseEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(exercises, query) {
        exercises.filter {
            query.isBlank() ||
                it.name.contains(query, ignoreCase = true) ||
                it.muscleGroup.displayName.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Exercise") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search exercise...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { ex ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, SurfaceBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(ex) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ex.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${ex.muscleGroup.displayName} • ${ex.equipment.displayName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                CategoryBadge(ex.category)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
