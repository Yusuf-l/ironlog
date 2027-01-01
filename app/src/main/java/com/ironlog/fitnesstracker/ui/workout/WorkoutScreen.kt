package com.ironlog.fitnesstracker.ui.workout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutPlanEntity
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import com.ironlog.fitnesstracker.ui.theme.EmeraldContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.domain.engine.VolumeCalculator
import com.ironlog.fitnesstracker.ui.components.CategoryBadge
import com.ironlog.fitnesstracker.ui.components.DateFormatters
import com.ironlog.fitnesstracker.ui.components.EmptyStateCard
import com.ironlog.fitnesstracker.ui.components.ExercisePickerDialog
import com.ironlog.fitnesstracker.ui.components.PrCelebrationDialog
import com.ironlog.fitnesstracker.ui.theme.CoralNegative
import com.ironlog.fitnesstracker.ui.theme.CyanPrimary
import com.ironlog.fitnesstracker.ui.theme.EmeraldPositive
import com.ironlog.fitnesstracker.ui.theme.SurfaceBorder
import com.ironlog.fitnesstracker.ui.theme.SurfaceCard
import com.ironlog.fitnesstracker.ui.theme.SurfaceElevated
import com.ironlog.fitnesstracker.ui.theme.TextSecondary
import com.ironlog.fitnesstracker.ui.theme.accentColor

@Composable
fun WorkoutScreen(
    viewModel: WorkoutViewModel,
    onDoneHistoricalEdit: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showExercisePicker by remember { mutableStateOf(false) }
    var showWorkoutNoteDialog by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var showPlanEditor by remember { mutableStateOf(false) }
    var editingPlan by remember { mutableStateOf<WorkoutPlanEntity?>(null) }

    if (showPlanEditor) {
        WorkoutPlanEditorDialog(
            existingPlan = editingPlan,
            exercises = state.exercises,
            onSave = { plan ->
                viewModel.saveWorkoutPlan(plan)
                showPlanEditor = false
                editingPlan = null
            },
            onDismiss = {
                showPlanEditor = false
                editingPlan = null
            }
        )
    }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    if (state.prAlerts.isNotEmpty()) {
        PrCelebrationDialog(
            alerts = state.prAlerts,
            onDismiss = { viewModel.dismissPrAlerts() }
        )
    }

    if (showExercisePicker) {
        ExercisePickerDialog(
            exercises = state.exercises,
            initialCategory = state.workout?.workout?.category,
            onSelectExercise = { ex ->
                viewModel.addExerciseToCurrentWorkout(ex)
                showExercisePicker = false
            },
            onCreateCustomExercise = { name, muscle, equip, cat, loadType, primary, secondary ->
                viewModel.createAndAddCustomExercise(name, muscle, equip, cat, loadType, primary, secondary)
                showExercisePicker = false
            },
            onDismiss = { showExercisePicker = false }
        )
    }

    if (showWorkoutNoteDialog && state.workout != null) {
        var noteText by remember(state.workout?.workout?.notes) {
            mutableStateOf(state.workout?.workout?.notes.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { showWorkoutNoteDialog = false },
            title = { Text("Workout Notes") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text("Energy, pump, gym notes...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateWorkoutNotes(noteText.trim())
                    showWorkoutNoteDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showWorkoutNoteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("Delete Workout?") },
            text = { Text("This will permanently remove this workout and all its logged sets.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardConfirm = false
                        viewModel.discardCurrentWorkout()
                        if (state.isHistoricalEdit) onDoneHistoricalEdit()
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val activeWorkout = state.workout
        if (activeWorkout == null || state.showLauncher) {
            StartWorkoutLauncher(
                recommendedCategory = state.cycleStatus.nextRecommendedCategory,
                lastCompletedCategory = state.cycleStatus.lastCompletedCategory,
                inProgressWorkout = activeWorkout,
                inProgressSetsCount = state.totalSetsCount,
                inProgressVolumeKg = state.totalWorkoutVolumeKg,
                workoutPlans = state.workoutPlans,
                exercises = state.exercises,
                onContinueWorkout = { viewModel.continueActiveWorkout() },
                onDiscardActiveWorkout = { showDiscardConfirm = true },
                onStartWorkout = { cat, prefill -> viewModel.startWorkout(cat, prefill) },
                onStartPlan = { plan -> viewModel.startWorkoutFromPlan(plan) },
                onCreatePlan = {
                    editingPlan = null
                    showPlanEditor = true
                },
                onEditPlan = { plan ->
                    editingPlan = plan
                    showPlanEditor = true
                },
                onDeletePlan = { plan -> viewModel.deleteWorkoutPlan(plan.id) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            val exercises = activeWorkout.orderedExercises
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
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
                                    IconButton(
                                        onClick = {
                                            if (state.isHistoricalEdit) {
                                                viewModel.openWorkoutForEdit(null)
                                                onDoneHistoricalEdit()
                                            } else {
                                                viewModel.pauseToLauncher()
                                            }
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = if (state.isHistoricalEdit) "Back" else "Exit and keep paused"
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    CategoryBadge(
                                        category = activeWorkout.workout.category,
                                        customLabel = activeWorkout.workout.customSplitLabel
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (state.isHistoricalEdit) "Editing History" else "Active Session",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (state.isHistoricalEdit) CyanPrimary else EmeraldPositive,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row {
                                    IconButton(onClick = { showWorkoutNoteDialog = true }) {
                                        Icon(Icons.Default.EditNote, contentDescription = "Workout notes")
                                    }
                                    IconButton(onClick = { showDiscardConfirm = true }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete workout",
                                            tint = CoralNegative
                                        )
                                    }
                                }
                            }

                            Text(
                                text = DateFormatters.formatEpochDayWithWeekday(activeWorkout.workout.dateEpochDay),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = "${exercises.size} exercises",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "${state.totalSetsCount} sets",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "${VolumeCalculator.formatWeight(state.totalWorkoutVolumeKg)} kg vol",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CyanPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (activeWorkout.workout.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Session Note: ${activeWorkout.workout.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { showExercisePicker = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Exercise", maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        if (state.isHistoricalEdit) {
                                            viewModel.openWorkoutForEdit(null)
                                            onDoneHistoricalEdit()
                                        } else {
                                            viewModel.finishCurrentWorkout()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (state.isHistoricalEdit) "Done" else "Finish", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                if (exercises.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.FitnessCenter,
                            title = "No Exercises Yet",
                            message = "Tap \"Add Exercise\" above to select from your library or create a custom movement. Previous workout data loads automatically."
                        )
                    }
                } else {
                    itemsIndexed(exercises, key = { _, item -> item.workoutExercise.id }) { idx, we ->
                        ExerciseLogCard(
                            workoutExercise = we,
                            workoutCategory = activeWorkout.workout.category,
                            comparison = state.comparisonsByWeId[we.workoutExercise.id],
                            weightIncrementKg = state.settings.weightIncrementKg,
                            dumbbellVolumeMode = state.settings.dumbbellVolumeMode,
                            bodyweightKg = state.settings.bodyweightKg,
                            canMoveUp = idx > 0,
                            canMoveDown = idx < exercises.lastIndex,
                            onAddQuickSet = { viewModel.addQuickSet(we.workoutExercise.id, asDropSet = false) },
                            onAddDropSet = { viewModel.addQuickSet(we.workoutExercise.id, asDropSet = true) },
                            onDuplicateSet = { setId -> viewModel.duplicateSet(we.workoutExercise.id, setId) },
                            onUpdateNormalSet = { setId, w, addW, r, type, approx, notes ->
                                viewModel.updateNormalSet(setId, w, addW, r, type, approx, true, notes)
                            },
                            onUpdateCardioSet = { setId, durSec, speed, incline, dist, reps, notes ->
                                viewModel.updateCardioSet(setId, durSec, speed, incline, dist, reps, notes)
                            },
                            onSaveDropSetStages = { setId, stages, notes ->
                                viewModel.saveDropSetStages(setId, stages, notes)
                            },
                            onDeleteSet = { setId -> viewModel.deleteSet(we.workoutExercise.id, setId) },
                            onReorderSet = { setId, up -> viewModel.reorderSet(we.workoutExercise.id, setId, up) },
                            onUpdateExerciseNotes = { notes -> viewModel.updateExerciseNotes(we.workoutExercise.id, notes) },
                            onToggleNoRecord = { flag -> viewModel.toggleNoPerformanceRecord(we.workoutExercise.id, flag) },
                            onChangeLoadType = { lt -> viewModel.updateExerciseLoadType(we.workoutExercise.id, lt) },
                            onMoveExercise = { up -> viewModel.moveExercise(we.workoutExercise.id, up) },
                            onRemoveExercise = { viewModel.removeExercise(we.workoutExercise.id) }
                        )
                    }
                }

                // Bottom add exercise CTA for easy one-handed reach after scrolling
                item {
                    OutlinedButton(
                        onClick = { showExercisePicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Another Exercise", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun StartWorkoutLauncher(
    recommendedCategory: WorkoutCategory,
    lastCompletedCategory: WorkoutCategory?,
    inProgressWorkout: WorkoutWithExercises?,
    inProgressSetsCount: Int,
    inProgressVolumeKg: Double,
    workoutPlans: List<WorkoutPlanEntity>,
    exercises: List<ExerciseEntity>,
    onContinueWorkout: () -> Unit,
    onDiscardActiveWorkout: () -> Unit,
    onStartWorkout: (WorkoutCategory, Boolean) -> Unit,
    onStartPlan: (WorkoutPlanEntity) -> Unit,
    onCreatePlan: () -> Unit,
    onEditPlan: (WorkoutPlanEntity) -> Unit,
    onDeletePlan: (WorkoutPlanEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var prefillPrevious by remember { mutableStateOf(true) }
    val exById = remember(exercises) { exercises.associateBy { it.id } }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Start Workout",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (lastCompletedCategory != null) {
                    "Last completed: ${lastCompletedCategory.displayName}. Recommended next in your Push → Pull → Leg & Abs cycle:"
                } else {
                    "Select a workout split or custom plan to start recording sets."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Continue Paused / In-Progress Workout Card
        if (inProgressWorkout != null) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldContainer),
                    border = BorderStroke(1.5.dp, EmeraldPositive.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryBadge(
                                    category = inProgressWorkout.workout.category,
                                    customLabel = inProgressWorkout.workout.customSplitLabel
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "IN PROGRESS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldPositive,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = onDiscardActiveWorkout,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Discard active workout",
                                    tint = CoralNegative
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${inProgressWorkout.workout.category.displayName} Session Paused",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${inProgressWorkout.orderedExercises.size} exercises • $inProgressSetsCount sets • ${VolumeCalculator.formatWeight(inProgressVolumeKg)} kg",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onContinueWorkout,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Continue Workout",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Recommended Split Highlight Card
        item {
            val accent = recommendedCategory.accentColor()
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "NEXT RECOMMENDED",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = recommendedCategory.displayName,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = recommendedCategory.muscleSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { prefillPrevious = !prefillPrevious }
                    ) {
                        Checkbox(checked = prefillPrevious, onCheckedChange = { prefillPrevious = it })
                        Text(
                            text = "Preload exercise list from last ${recommendedCategory.displayName} session",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onStartWorkout(recommendedCategory, prefillPrevious) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Start ${recommendedCategory.displayName} Workout",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Custom Workout Plans Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Workout Plans",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                FilledTonalButton(
                    onClick = onCreatePlan,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Create Plan", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (workoutPlans.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, SurfaceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onCreatePlan)
                ) {
                    Text(
                        text = "No custom workout plans yet. Tap \"Create Plan\" to build a reusable routine with your favorite exercises.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            workoutPlans.forEach { plan ->
                item(key = "plan-${plan.id}") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = plan.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        CategoryBadge(
                                            category = plan.category,
                                            customLabel = plan.customSplitLabel
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val preview = plan.exerciseIds.mapNotNull { exById[it]?.name }.joinToString(" • ")
                                    Text(
                                        text = preview.ifBlank { "${plan.exerciseIds.size} exercises" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 2
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { onEditPlan(plan) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit plan", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onDeletePlan(plan) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete plan", tint = CoralNegative, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            FilledTonalButton(
                                onClick = { onStartPlan(plan) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Start Plan (${plan.exerciseIds.size} exercises)", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Or Choose Any Split",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        WorkoutCategory.entries.forEach { cat ->
            item(key = cat.name) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, SurfaceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStartWorkout(cat, prefillPrevious) }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryBadge(cat)
                                if (cat == recommendedCategory) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Up Next",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cat.accentColor()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = cat.muscleSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Start ${cat.displayName}",
                            tint = cat.accentColor(),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}
