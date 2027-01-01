package com.ironlog.fitnesstracker.ui.history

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import com.ironlog.fitnesstracker.domain.engine.VolumeCalculator
import com.ironlog.fitnesstracker.ui.components.CategoryBadge
import com.ironlog.fitnesstracker.ui.components.DateFormatters
import com.ironlog.fitnesstracker.ui.components.EmptyStateCard
import com.ironlog.fitnesstracker.ui.components.MuscleTagRow
import com.ironlog.fitnesstracker.ui.theme.CoralNegative
import com.ironlog.fitnesstracker.ui.theme.CyanPrimary
import com.ironlog.fitnesstracker.ui.theme.SurfaceBorder
import com.ironlog.fitnesstracker.ui.theme.SurfaceCard
import com.ironlog.fitnesstracker.ui.theme.SurfaceElevated
import com.ironlog.fitnesstracker.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onEditWorkout: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var inspectedWorkout by remember { mutableStateOf<WorkoutWithExercises?>(null) }
    var deleteConfirmId by remember { mutableStateOf<Long?>(null) }

    inspectedWorkout?.let { workout ->
        WorkoutDetailDialog(
            workout = workout,
            mode = state.dumbbellVolumeMode,
            bodyweightKg = state.bodyweightKg,
            onEdit = {
                inspectedWorkout = null
                onEditWorkout(workout.workout.id)
            },
            onDelete = {
                inspectedWorkout = null
                deleteConfirmId = workout.workout.id
            },
            onDismiss = { inspectedWorkout = null }
        )
    }

    deleteConfirmId?.let { targetId ->
        AlertDialog(
            onDismissRequest = { deleteConfirmId = null },
            title = { Text("Delete Workout?") },
            text = { Text("This historical workout and all its sets will be permanently deleted, and Personal Records will be updated.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteWorkout(targetId)
                    deleteConfirmId = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmId = null }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Workout History",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Filter by exercise, date (e.g. Dec 20)...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = state.selectedCategory == null,
                    onClick = { viewModel.setCategoryFilter(null) },
                    label = { Text("All") }
                )
                WorkoutCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = state.selectedCategory == cat,
                        onClick = { viewModel.setCategoryFilter(cat) },
                        label = { Text(cat.displayName) }
                    )
                }
            }
        }

        if (state.workouts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.History,
                    title = "No Workouts Found",
                    message = "No completed workouts match the current filter."
                )
            }
        } else {
            items(state.workouts, key = { it.workout.id }) { workout ->
                val volume = VolumeCalculator.calculateWorkoutVolume(workout, state.dumbbellVolumeMode, state.bodyweightKg)
                val setCount = workout.exercises.sumOf { it.sets.size }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { inspectedWorkout = workout },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    border = BorderStroke(1.dp, SurfaceBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryBadge(
                                    category = workout.workout.category,
                                    customLabel = workout.workout.customSplitLabel
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = DateFormatters.formatEpochDayWithWeekday(workout.workout.dateEpochDay),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "${VolumeCalculator.formatWeight(volume)} kg",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${workout.orderedExercises.size} exercises • $setCount sets",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        workout.orderedExercises.take(4).forEach { we ->
                            val isTimed = VolumeCalculator.isTimedHoldExercise(we.workoutExercise.exerciseNameSnapshot)
                            val cardioType = VolumeCalculator.detectCardioType(we.workoutExercise.exerciseNameSnapshot, workout.workout.category)
                            val setsStr = if (we.workoutExercise.hasNoPerformanceRecord || we.orderedSets.isEmpty()) {
                                "No record"
                            } else {
                                we.orderedSets.joinToString("  |  ") { s ->
                                    VolumeCalculator.formatSetSummary(s, we.workoutExercise.loadTypeSnapshot, isTimed, cardioType)
                                }
                            }
                            Text(
                                text = "${we.workoutExercise.exerciseNameSnapshot}: $setsStr",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                        if (workout.orderedExercises.size > 4) {
                            Text(
                                text = "+${workout.orderedExercises.size - 4} more exercises (tap to view)",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutDetailDialog(
    workout: WorkoutWithExercises,
    mode: DumbbellVolumeMode,
    bodyweightKg: Double? = null,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val totalVol = VolumeCalculator.calculateWorkoutVolume(workout, mode, bodyweightKg)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryBadge(workout.workout.category)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = DateFormatters.formatEpochDay(workout.workout.dateEpochDay),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Total Volume: ${VolumeCalculator.formatWeight(totalVol)} kg",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyanPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                // Edit & Delete buttons pinned at the TOP for instant access
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onEdit,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit")
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = CoralNegative)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", color = CoralNegative)
                    }
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (workout.workout.notes.isNotBlank()) {
                    item {
                        Text(
                            text = "Workout Note: ${workout.workout.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                items(workout.orderedExercises, key = { it.workoutExercise.id }) { we ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = we.workoutExercise.exerciseNameSnapshot,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${we.workoutExercise.muscleGroupSnapshot.displayName} • ${we.workoutExercise.equipmentSnapshot.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            MuscleTagRow(
                                primaryMuscles = we.workoutExercise.effectivePrimaryMuscles,
                                secondaryMuscles = we.workoutExercise.secondaryMusclesSnapshot,
                                compact = true
                            )
                            if (we.workoutExercise.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = we.workoutExercise.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            if (we.workoutExercise.hasNoPerformanceRecord || we.orderedSets.isEmpty()) {
                                Text(
                                    text = "No performance record",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            } else {
                                val isTimed = VolumeCalculator.isTimedHoldExercise(we.workoutExercise.exerciseNameSnapshot)
                                val cardioType = VolumeCalculator.detectCardioType(we.workoutExercise.exerciseNameSnapshot, workout.workout.category)
                                we.orderedSets.forEach { s ->
                                    Text(
                                        text = "Set ${s.set.setNumber}: ${VolumeCalculator.formatSetSummary(s, we.workoutExercise.loadTypeSnapshot, isTimed, cardioType)}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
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
