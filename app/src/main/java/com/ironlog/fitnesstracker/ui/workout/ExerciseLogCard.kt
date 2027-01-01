package com.ironlog.fitnesstracker.ui.workout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.relation.SetWithStages
import com.ironlog.fitnesstracker.data.local.relation.WorkoutExerciseWithSets
import com.ironlog.fitnesstracker.data.repository.CardioUnitState
import com.ironlog.fitnesstracker.data.repository.DropStageDraft
import com.ironlog.fitnesstracker.domain.engine.CardioExerciseType
import com.ironlog.fitnesstracker.domain.engine.VolumeCalculator
import com.ironlog.fitnesstracker.domain.model.DeltaDirection
import com.ironlog.fitnesstracker.domain.model.ExerciseComparison
import com.ironlog.fitnesstracker.domain.model.SetComparison
import com.ironlog.fitnesstracker.ui.components.DateFormatters
import com.ironlog.fitnesstracker.ui.components.MuscleTagRow
import com.ironlog.fitnesstracker.ui.theme.CoralContainer
import com.ironlog.fitnesstracker.ui.theme.CoralNegative
import com.ironlog.fitnesstracker.ui.theme.CyanContainer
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
import com.ironlog.fitnesstracker.ui.theme.VioletContainer
import com.ironlog.fitnesstracker.ui.theme.VioletDropSet
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseLogCard(
    workoutExercise: WorkoutExerciseWithSets,
    workoutCategory: WorkoutCategory = WorkoutCategory.PUSH,
    comparison: ExerciseComparison?,
    weightIncrementKg: Double,
    dumbbellVolumeMode: DumbbellVolumeMode = DumbbellVolumeMode.SINGLE_AS_ENTERED,
    bodyweightKg: Double? = null,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onAddQuickSet: () -> Unit,
    onAddDropSet: () -> Unit,
    onDuplicateSet: (Long) -> Unit,
    onUpdateNormalSet: (
        setId: Long,
        weightKg: Double?,
        additionalWeightKg: Double?,
        reps: Int?,
        setType: SetType,
        isApproximate: Boolean,
        notes: String
    ) -> Unit,
    onUpdateCardioSet: (
        setId: Long,
        durationSeconds: Int?,
        speedKmh: Double?,
        inclinePercent: Double?,
        distanceKm: Double?,
        reps: Int?,
        notes: String
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onSaveDropSetStages: (setId: Long, stages: List<DropStageDraft>, notes: String) -> Unit,
    onDeleteSet: (Long) -> Unit,
    onReorderSet: (Long, Boolean) -> Unit,
    onUpdateExerciseNotes: (String) -> Unit,
    onToggleNoRecord: (Boolean) -> Unit,
    onChangeLoadType: (ExerciseLoadType) -> Unit,
    onMoveExercise: (Boolean) -> Unit,
    onRemoveExercise: () -> Unit,
    modifier: Modifier = Modifier
) {
    val we = workoutExercise.workoutExercise
    val loadType = we.loadTypeSnapshot
    val isBwExercise = loadType == ExerciseLoadType.BODYWEIGHT
    val isTimed = VolumeCalculator.isTimedHoldExercise(we.exerciseNameSnapshot)
    val cardioType = VolumeCalculator.detectCardioType(we.exerciseNameSnapshot, workoutCategory)
    val isCardio = cardioType != CardioExerciseType.NONE
    var showMenu by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
    var editingDropSet by remember { mutableStateOf<SetWithStages?>(null) }
    var editingDirectSet by remember { mutableStateOf<SetWithStages?>(null) }
    var editingCardioSet by remember { mutableStateOf<SetWithStages?>(null) }

    editingCardioSet?.let { cardioTarget ->
        DirectCardioSetDialog(
            setWithStages = cardioTarget,
            cardioType = cardioType,
            onSave = { durSec, speed, incline, dist, reps, notes ->
                onUpdateCardioSet(cardioTarget.set.id, durSec, speed, incline, dist, reps, notes)
                editingCardioSet = null
            },
            onDismiss = { editingCardioSet = null }
        )
    }

    editingDropSet?.let { dropTarget ->
        DropSetEditorDialog(
            setWithStages = dropTarget,
            weightStepKg = weightIncrementKg,
            isBodyweight = isBwExercise || dropTarget.set.setType == SetType.BODYWEIGHT,
            isTimed = isTimed,
            onSave = { stages, notes ->
                onSaveDropSetStages(dropTarget.set.id, stages, notes)
                editingDropSet = null
            },
            onDismiss = { editingDropSet = null }
        )
    }

    editingDirectSet?.let { directTarget ->
        DirectSetInputDialog(
            setWithStages = directTarget,
            loadType = loadType,
            isTimed = isTimed,
            onSave = { w, addW, r, approx, notes ->
                onUpdateNormalSet(
                    directTarget.set.id,
                    w,
                    addW,
                    r,
                    directTarget.set.setType,
                    approx,
                    notes
                )
                editingDirectSet = null
            },
            onConvertToDropSet = {
                editingDirectSet = null
                editingDropSet = directTarget
            },
            onDismiss = { editingDirectSet = null }
        )
    }

    if (showNotesDialog) {
        var noteText by remember(we.notes) { mutableStateOf(we.notes) }
        AlertDialog(
            onDismissRequest = { showNotesDialog = false },
            title = { Text("${we.exerciseNameSnapshot} Notes") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text("Form cue, machine setting, dumbbell note...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateExerciseNotes(noteText.trim())
                    showNotesDialog = false
                }) {
                    Text("Save Note")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotesDialog = false }) { Text("Cancel") }
            }
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, SurfaceBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // 1. Header: Exercise name, muscle/equipment, dumbbell toggle, overflow menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = we.exerciseNameSnapshot,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    val exerciseVol = VolumeCalculator.calculateExerciseVolume(workoutExercise, dumbbellVolumeMode, bodyweightKg)
                    Text(
                        text = buildString {
                            append("${we.muscleGroupSnapshot.displayName} • ${we.equipmentSnapshot.displayName}")
                            if (loadType == ExerciseLoadType.UNILATERAL) append(" • 1-Arm (L/R · ×2)")
                            if (exerciseVol != null) append(" • ${VolumeCalculator.formatWeight(exerciseVol)} kg")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    MuscleTagRow(
                        primaryMuscles = we.effectivePrimaryMuscles,
                        secondaryMuscles = we.secondaryMusclesSnapshot,
                        compact = true
                    )
                }

                // Execution / weight mode quick toggle:
                // - Dumbbells: 1 DB <-> 2 DB Total
                // - Any other weighted exercise (Machine, Cable, Plate-Loaded, Barbell, Custom): Both Arms <-> 1-Arm (L/R)
                val isDumbbellExercise = we.equipmentSnapshot == EquipmentType.DUMBBELL ||
                    loadType == ExerciseLoadType.DUMBBELL_SINGLE ||
                    loadType == ExerciseLoadType.DUMBBELL_COMBINED
                if (isDumbbellExercise) {
                    val isSingle = loadType == ExerciseLoadType.DUMBBELL_SINGLE
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CyanContainer,
                        border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f)),
                        modifier = Modifier.clickable {
                            onChangeLoadType(
                                if (isSingle) ExerciseLoadType.DUMBBELL_COMBINED else ExerciseLoadType.DUMBBELL_SINGLE
                            )
                        }
                    ) {
                        Text(
                            text = if (isSingle) "1 DB" else "2 DB Total",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                } else if (!isCardio && loadType != ExerciseLoadType.BODYWEIGHT) {
                    val isUnilateral = loadType == ExerciseLoadType.UNILATERAL
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isUnilateral) VioletContainer else CyanContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isUnilateral) VioletDropSet.copy(alpha = 0.6f) else CyanPrimary.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.clickable {
                            onChangeLoadType(
                                if (isUnilateral) ExerciseLoadType.STANDARD else ExerciseLoadType.UNILATERAL
                            )
                        }
                    ) {
                        Text(
                            text = if (isUnilateral) "1-Arm (L/R)" else "Both Arms",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUnilateral) VioletDropSet else CyanPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }

                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Exercise options")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (we.notes.isBlank()) "Add Note" else "Edit Note") },
                            onClick = {
                                showMenu = false
                                showNotesDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (we.hasNoPerformanceRecord) "Enable Performance Tracking"
                                    else "Mark No Performance Record"
                                )
                            },
                            onClick = {
                                showMenu = false
                                onToggleNoRecord(!we.hasNoPerformanceRecord)
                            }
                        )
                        if (canMoveUp) {
                            DropdownMenuItem(
                                text = { Text("Move Exercise Up") },
                                onClick = {
                                    showMenu = false
                                    onMoveExercise(true)
                                }
                            )
                        }
                        if (canMoveDown) {
                            DropdownMenuItem(
                                text = { Text("Move Exercise Down") },
                                onClick = {
                                    showMenu = false
                                    onMoveExercise(false)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Remove Exercise", color = CoralNegative) },
                            onClick = {
                                showMenu = false
                                onRemoveExercise()
                            }
                        )
                    }
                }
            }

            if (we.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showNotesDialog = true }
                ) {
                    Text(
                        text = "Note: ${we.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // 2. ESSENTIAL FEATURE: Previous Performance Panel right above current sets
            Spacer(modifier = Modifier.height(10.dp))
            PreviousPerformancePanel(comparison = comparison, isTimed = isTimed)

            // 3. Sets Area
            Spacer(modifier = Modifier.height(10.dp))
            if (we.hasNoPerformanceRecord) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Marked as no performance record (excluded from volume & PRs)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onToggleNoRecord(false) }) {
                            Text("Log Sets")
                        }
                    }
                }
            } else {
                val orderedSets = workoutExercise.orderedSets
                val compBySetNum = comparison?.setComparisons?.associateBy { it.setNumber }.orEmpty()

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    orderedSets.forEachIndexed { idx, setWithStages ->
                        if (isCardio) {
                            CardioQuickSetRow(
                                setWithStages = setWithStages,
                                cardioType = cardioType,
                                canMoveUp = idx > 0,
                                canMoveDown = idx < orderedSets.lastIndex,
                                onUpdate = { durSec, speed, incline, dist, reps ->
                                    onUpdateCardioSet(
                                        setWithStages.set.id,
                                        durSec,
                                        speed,
                                        incline,
                                        dist,
                                        reps,
                                        setWithStages.set.notes
                                    )
                                },
                                onOpenDirectEditor = { editingCardioSet = setWithStages },
                                onDuplicate = { onDuplicateSet(setWithStages.set.id) },
                                onReorder = { moveUp -> onReorderSet(setWithStages.set.id, moveUp) },
                                onDelete = { onDeleteSet(setWithStages.set.id) }
                            )
                        } else {
                            QuickSetRow(
                                setWithStages = setWithStages,
                                loadType = loadType,
                                isTimed = isTimed,
                                weightStepKg = weightIncrementKg,
                                setComparison = compBySetNum[setWithStages.set.setNumber],
                                canMoveUp = idx > 0,
                                canMoveDown = idx < orderedSets.lastIndex,
                                onStepWeight = { delta ->
                                    val s = setWithStages.set
                                    if (loadType == ExerciseLoadType.BODYWEIGHT || s.setType == SetType.BODYWEIGHT) {
                                        val nextAdd = ((s.additionalWeightKg ?: 0.0) + delta).coerceAtLeast(0.0)
                                        onUpdateNormalSet(
                                            s.id,
                                            null,
                                            if (nextAdd == 0.0) null else nextAdd,
                                            s.reps,
                                            SetType.BODYWEIGHT,
                                            s.isApproximate,
                                            s.notes
                                        )
                                    } else {
                                        val nextW = ((s.weightKg ?: 0.0) + delta).coerceAtLeast(0.0)
                                        onUpdateNormalSet(
                                            s.id,
                                            nextW,
                                            s.additionalWeightKg,
                                            s.reps,
                                            s.setType,
                                            false,
                                            s.notes
                                        )
                                    }
                                },
                                onStepReps = { delta ->
                                    val s = setWithStages.set
                                    val nextR = ((s.reps ?: 0) + delta).coerceAtLeast(1)
                                    onUpdateNormalSet(
                                        s.id,
                                        s.weightKg,
                                        s.additionalWeightKg,
                                        nextR,
                                        s.setType,
                                        false,
                                        s.notes
                                    )
                                },
                                onOpenDirectEditor = {
                                    if (setWithStages.set.setType == SetType.DROP_SET) {
                                        editingDropSet = setWithStages
                                    } else {
                                        editingDirectSet = setWithStages
                                    }
                                },
                                onOpenDropEditor = { editingDropSet = setWithStages },
                                onDuplicate = { onDuplicateSet(setWithStages.set.id) },
                                onReorder = { moveUp -> onReorderSet(setWithStages.set.id, moveUp) },
                                onDelete = { onDeleteSet(setWithStages.set.id) }
                            )
                        }
                    }
                }

                // 4. One-Tap Quick Add Set & Drop Set Buttons (Large Touch Targets)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onAddQuickSet,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isCardio && cardioType != CardioExerciseType.JUMP_ROPE) "Add Interval / Set" else "Add Set",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (!isCardio) {
                        OutlinedButton(
                            onClick = onAddDropSet,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, VioletDropSet.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = VioletDropSet)
                        ) {
                            Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Drop Set", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreviousPerformancePanel(
    comparison: ExerciseComparison?,
    isTimed: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, SurfaceBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = CyanPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (comparison?.hasPreviousRecord == true && comparison.previousWorkoutDateEpochDay != null) {
                            "Previous • ${DateFormatters.formatEpochDay(comparison.previousWorkoutDateEpochDay)}"
                        } else {
                            "Previous Performance"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Live Volume / Reps delta pill
                if (comparison != null) {
                    val volDelta = comparison.volumeDeltaKg
                    val repsDelta = comparison.repsDeltaTotal
                    when {
                        volDelta != null -> {
                            val positive = volDelta >= 0.0
                            val sign = if (volDelta > 0) "+" else ""
                            val pct = comparison.volumeDeltaPercent?.let {
                                String.format(Locale.US, " (%s%.1f%%)", if (it > 0) "+" else "", it)
                            }.orEmpty()
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (positive) EmeraldContainer else CoralContainer
                            ) {
                                Text(
                                    text = "Vol $sign${VolumeCalculator.formatWeight(volDelta)} kg$pct",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (positive) EmeraldPositive else CoralNegative,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        repsDelta != null -> {
                            val positive = repsDelta >= 0
                            val sign = if (repsDelta > 0) "+" else ""
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (positive) EmeraldContainer else CoralContainer
                            ) {
                                Text(
                                    text = if (isTimed) "${sign}${repsDelta}s vs last" else "$sign$repsDelta reps vs last",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (positive) EmeraldPositive else CoralNegative,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (comparison == null || !comparison.hasPreviousRecord) {
                Text(
                    text = "First recorded performance — no previous session yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    comparison.previousSetsFormatted.forEachIndexed { idx, summary ->
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = SurfaceCard,
                            border = BorderStroke(1.dp, SurfaceBorder)
                        ) {
                            Text(
                                text = "S${idx + 1}: $summary",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Live PR achievement chips
            if (comparison != null && comparison.achievedPrTypes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    comparison.achievedPrTypes.forEach { prType ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = GoldContainer,
                            border = BorderStroke(1.dp, GoldPr.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = GoldPr,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isTimed && prType == com.ironlog.fitnesstracker.data.local.entity.PersonalRecordType.MAX_REPS) {
                                        "NEW MAX HOLD"
                                    } else {
                                        "NEW ${prType.displayName.uppercase(Locale.US)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldPr,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSetRow(
    setWithStages: SetWithStages,
    loadType: ExerciseLoadType,
    isTimed: Boolean = false,
    weightStepKg: Double,
    setComparison: SetComparison?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onStepWeight: (Double) -> Unit,
    onStepReps: (Int) -> Unit,
    onOpenDirectEditor: () -> Unit,
    onOpenDropEditor: () -> Unit,
    onDuplicate: () -> Unit,
    onReorder: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val set = setWithStages.set
    val isDrop = set.setType == SetType.DROP_SET
    val isBw = loadType == ExerciseLoadType.BODYWEIGHT || set.setType == SetType.BODYWEIGHT
    var showSetMenu by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDrop) VioletContainer.copy(alpha = 0.45f) else SurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (isDrop) VioletDropSet.copy(alpha = 0.45f) else SurfaceBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Top bar: Set number, comparison badge, quick duplicate + menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(
                                if (isDrop) VioletDropSet.copy(alpha = 0.25f) else CyanPrimary.copy(alpha = 0.18f),
                                RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${set.setNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isDrop) VioletDropSet else CyanPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (isDrop) {
                        Text(
                            text = "DROP SET",
                            style = MaterialTheme.typography.labelSmall,
                            color = VioletDropSet,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    if (setComparison != null && setComparison.previousSummary != null) {
                        SetDeltaChip(setComparison, isTimed = isTimed)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = "Duplicate set",
                            tint = TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Box {
                        IconButton(onClick = { showSetMenu = true }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "Set actions",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(expanded = showSetMenu, onDismissRequest = { showSetMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Edit Exact Values / Note") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = {
                                    showSetMenu = false
                                    onOpenDirectEditor()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isDrop) "Edit Drop Stages" else "Convert to Drop Set") },
                                leadingIcon = { Icon(Icons.Default.Layers, contentDescription = null) },
                                onClick = {
                                    showSetMenu = false
                                    onOpenDropEditor()
                                }
                            )
                            if (canMoveUp) {
                                DropdownMenuItem(
                                    text = { Text("Move Set Up") },
                                    leadingIcon = { Icon(Icons.Default.ArrowUpward, contentDescription = null) },
                                    onClick = {
                                        showSetMenu = false
                                        onReorder(true)
                                    }
                                )
                            }
                            if (canMoveDown) {
                                DropdownMenuItem(
                                    text = { Text("Move Set Down") },
                                    leadingIcon = { Icon(Icons.Default.ArrowDownward, contentDescription = null) },
                                    onClick = {
                                        showSetMenu = false
                                        onReorder(false)
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Delete Set", color = CoralNegative) },
                                leadingIcon = {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = CoralNegative)
                                },
                                onClick = {
                                    showSetMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isDrop) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDropEditor() }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = VolumeCalculator.formatSetSummary(setWithStages, loadType, isTimed),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenDropEditor) {
                        Text("Edit Stages", color = VioletDropSet)
                    }
                }
            } else {
                // One-handed big stepper controls for Weight and Reps
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Weight / Added Weight Stepper
                    val weightLabel = when {
                        isBw && (set.additionalWeightKg ?: 0.0) > 0.0 ->
                            "BW+${VolumeCalculator.formatWeight(set.additionalWeightKg)}"
                        isBw -> "BW"
                        set.weightKg != null ->
                            "${if (set.isApproximate) "~" else ""}${VolumeCalculator.formatWeight(set.weightKg)}"
                        else -> "—"
                    }
                    val weightSub = when {
                        isBw -> "+kg"
                        loadType == ExerciseLoadType.DUMBBELL_SINGLE -> "kg/db"
                        loadType == ExerciseLoadType.UNILATERAL -> "kg/side"
                        else -> "kg"
                    }

                    QuickStepperBox(
                        valueText = weightLabel,
                        unitLabel = weightSub,
                        onDecrement = { onStepWeight(-weightStepKg) },
                        onIncrement = { onStepWeight(weightStepKg) },
                        onTapValue = onOpenDirectEditor,
                        modifier = Modifier.weight(1.15f)
                    )

                    // Reps / Sec Stepper
                    QuickStepperBox(
                        valueText = set.reps?.toString() ?: "—",
                        unitLabel = if (isTimed) "sec" else "reps",
                        onDecrement = { onStepReps(-1) },
                        onIncrement = { onStepReps(1) },
                        onTapValue = onOpenDirectEditor,
                        modifier = Modifier.weight(0.95f)
                    )
                }
            }

            if (set.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = set.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun QuickStepperBox(
    valueText: String,
    unitLabel: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onTapValue: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(12.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, SurfaceBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable(onClick = onDecrement),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Remove,
                    contentDescription = "Decrease $unitLabel",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onTapValue),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    text = unitLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable(onClick = onIncrement),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Increase $unitLabel",
                    tint = CyanPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SetDeltaChip(comparison: SetComparison, isTimed: Boolean = false) {
    val (bg, fg, label) = when (comparison.direction) {
        DeltaDirection.IMPROVED -> {
            val parts = buildList {
                comparison.weightDeltaKg?.takeIf { it != 0.0 }?.let {
                    add("${if (it > 0) "+" else ""}${VolumeCalculator.formatWeight(it)} kg")
                }
                comparison.repsDelta?.takeIf { it != 0 }?.let {
                    if (isTimed) add("${if (it > 0) "+" else ""}${it}s")
                    else add("${if (it > 0) "+" else ""}$it rep${if (kotlin.math.abs(it) == 1) "" else "s"}")
                }
            }
            Triple(EmeraldContainer, EmeraldPositive, parts.joinToString(" ").ifBlank { "Improved" })
        }
        DeltaDirection.MAINTAINED -> Triple(SurfaceCard, TextSecondary, "Same as last")
        DeltaDirection.DECREASED -> {
            val parts = buildList {
                comparison.weightDeltaKg?.takeIf { it != 0.0 }?.let {
                    add("${if (it > 0) "+" else ""}${VolumeCalculator.formatWeight(it)} kg")
                }
                comparison.repsDelta?.takeIf { it != 0 }?.let {
                    if (isTimed) add("${if (it > 0) "+" else ""}${it}s")
                    else add("${if (it > 0) "+" else ""}$it rep${if (kotlin.math.abs(it) == 1) "" else "s"}")
                }
            }
            Triple(CoralContainer, CoralNegative, parts.joinToString(" ").ifBlank { "Lower" })
        }
        DeltaDirection.NEW -> Triple(CyanContainer, CyanPrimary, "New set")
        DeltaDirection.INCOMPLETE -> Triple(SurfaceCard, TextSecondary, "Incomplete")
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun DirectSetInputDialog(
    setWithStages: SetWithStages,
    loadType: ExerciseLoadType,
    isTimed: Boolean = false,
    onSave: (weightKg: Double?, additionalWeightKg: Double?, reps: Int?, isApproximate: Boolean, notes: String) -> Unit,
    onConvertToDropSet: () -> Unit,
    onDismiss: () -> Unit
) {
    val set = setWithStages.set
    val isBw = loadType == ExerciseLoadType.BODYWEIGHT || set.setType == SetType.BODYWEIGHT
    var weightText by remember {
        mutableStateOf(
            if (isBw) set.additionalWeightKg?.let { VolumeCalculator.formatWeight(it) }.orEmpty()
            else set.weightKg?.let { VolumeCalculator.formatWeight(it) }.orEmpty()
        )
    }
    var repsText by remember { mutableStateOf(set.reps?.toString().orEmpty()) }
    var notes by remember { mutableStateOf(set.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Set ${set.setNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = {
                        Text(
                            when {
                                isBw -> "Additional Weight (kg, optional)"
                                loadType == ExerciseLoadType.DUMBBELL_SINGLE -> "Weight per Dumbbell (kg)"
                                loadType == ExerciseLoadType.UNILATERAL -> "Weight per Side / Arm (kg)"
                                else -> "Weight (kg)"
                            }
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { repsText = it.filter { c -> c.isDigit() } },
                    label = { Text(if (isTimed) "Sec" else "Repetitions") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Set Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = onConvertToDropSet,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Layers, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Convert to Multi-Stage Drop Set")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedW = weightText.replace(',', '.').toDoubleOrNull()
                    val parsedR = repsText.toIntOrNull()
                    if (isBw) {
                        onSave(null, parsedW, parsedR, false, notes.trim())
                    } else {
                        onSave(parsedW, null, parsedR, false, notes.trim())
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CardioQuickSetRow(
    setWithStages: SetWithStages,
    cardioType: CardioExerciseType,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onUpdate: (durationSeconds: Int?, speedKmh: Double?, inclinePercent: Double?, distanceKm: Double?, reps: Int?) -> Unit,
    onOpenDirectEditor: () -> Unit,
    onDuplicate: () -> Unit,
    onReorder: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val set = setWithStages.set
    val speedUnit = CardioUnitState.speedUnit
    val distanceUnit = CardioUnitState.distanceUnit
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(CyanPrimary.copy(alpha = 0.18f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${set.setNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = VolumeCalculator.formatSetSummary(setWithStages, ExerciseLoadType.STANDARD, cardioType = cardioType),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate set", tint = TextSecondary, modifier = Modifier.size(17.dp))
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Set actions", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Edit Exact Values / Note") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = { showMenu = false; onOpenDirectEditor() }
                            )
                            if (canMoveUp) {
                                DropdownMenuItem(
                                    text = { Text("Move Up") },
                                    leadingIcon = { Icon(Icons.Default.ArrowUpward, contentDescription = null) },
                                    onClick = { showMenu = false; onReorder(true) }
                                )
                            }
                            if (canMoveDown) {
                                DropdownMenuItem(
                                    text = { Text("Move Down") },
                                    leadingIcon = { Icon(Icons.Default.ArrowDownward, contentDescription = null) },
                                    onClick = { showMenu = false; onReorder(false) }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Delete Set", color = CoralNegative) },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = CoralNegative) },
                                onClick = { showMenu = false; onDelete() }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            when (cardioType) {
                CardioExerciseType.JUMP_ROPE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickStepperBox(
                            valueText = set.reps?.toString() ?: "—",
                            unitLabel = "reps",
                            onDecrement = {
                                val next = ((set.reps ?: 0) - 10).coerceAtLeast(0)
                                onUpdate(set.durationSeconds, null, null, null, next.takeIf { it > 0 })
                            },
                            onIncrement = {
                                val next = (set.reps ?: 0) + 10
                                onUpdate(set.durationSeconds, null, null, null, next)
                            },
                            onTapValue = onOpenDirectEditor,
                            modifier = Modifier.weight(1f)
                        )
                        QuickStepperBox(
                            valueText = set.durationSeconds?.toString() ?: "—",
                            unitLabel = "sec",
                            onDecrement = {
                                val next = ((set.durationSeconds ?: 0) - 15).coerceAtLeast(0)
                                onUpdate(next.takeIf { it > 0 }, null, null, null, set.reps)
                            },
                            onIncrement = {
                                val next = (set.durationSeconds ?: 0) + 15
                                onUpdate(next, null, null, null, set.reps)
                            },
                            onTapValue = onOpenDirectEditor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                CardioExerciseType.OUTDOOR_RUNNING -> {
                    val mins = set.durationSeconds?.let { it / 60.0 }
                    val displaySpeed = set.speedKmh?.let { speedUnit.fromKmh(it) }
                    val displayDist = set.distanceKm?.let { distanceUnit.fromKm(it) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickStepperBox(
                            valueText = mins?.let { VolumeCalculator.formatWeight(it) } ?: "—",
                            unitLabel = "min",
                            onDecrement = {
                                val next = ((set.durationSeconds ?: 0) - 60).coerceAtLeast(0)
                                onUpdate(next.takeIf { it > 0 }, set.speedKmh, set.inclinePercent, set.distanceKm, set.reps)
                            },
                            onIncrement = {
                                val next = (set.durationSeconds ?: 0) + 60
                                onUpdate(next, set.speedKmh, set.inclinePercent, set.distanceKm, set.reps)
                            },
                            onTapValue = onOpenDirectEditor,
                            modifier = Modifier.weight(1f)
                        )
                        QuickStepperBox(
                            valueText = displaySpeed?.let { VolumeCalculator.formatWeight(it) } ?: "—",
                            unitLabel = speedUnit.label,
                            onDecrement = {
                                val nextDisp = ((displaySpeed ?: 0.0) - speedUnit.step).coerceAtLeast(0.0)
                                onUpdate(
                                    set.durationSeconds,
                                    nextDisp.takeIf { it > 0.0 }?.let { speedUnit.toKmh(it) },
                                    set.inclinePercent,
                                    set.distanceKm,
                                    set.reps
                                )
                            },
                            onIncrement = {
                                val nextDisp = (displaySpeed ?: 0.0) + speedUnit.step
                                onUpdate(
                                    set.durationSeconds,
                                    speedUnit.toKmh(nextDisp),
                                    set.inclinePercent,
                                    set.distanceKm,
                                    set.reps
                                )
                            },
                            onTapValue = onOpenDirectEditor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    QuickStepperBox(
                        valueText = displayDist?.let { VolumeCalculator.formatWeight(it) } ?: "—",
                        unitLabel = "${distanceUnit.label} (distance)",
                        onDecrement = {
                            val nextDisp = ((displayDist ?: 0.0) - distanceUnit.step).coerceAtLeast(0.0)
                            onUpdate(
                                set.durationSeconds,
                                set.speedKmh,
                                set.inclinePercent,
                                nextDisp.takeIf { it > 0.0 }?.let { distanceUnit.toKm(it) },
                                set.reps
                            )
                        },
                        onIncrement = {
                            val nextDisp = (displayDist ?: 0.0) + distanceUnit.step
                            onUpdate(
                                set.durationSeconds,
                                set.speedKmh,
                                set.inclinePercent,
                                distanceUnit.toKm(nextDisp),
                                set.reps
                            )
                        },
                        onTapValue = onOpenDirectEditor,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                else -> {
                    // INDOOR_RUNNING & GENERAL_CARDIO: Time (min), Speed (configured unit), Incline (%)
                    val mins = set.durationSeconds?.let { it / 60.0 }
                    val displaySpeed = set.speedKmh?.let { speedUnit.fromKmh(it) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickStepperBox(
                            valueText = mins?.let { VolumeCalculator.formatWeight(it) } ?: "—",
                            unitLabel = "min",
                            onDecrement = {
                                val next = ((set.durationSeconds ?: 0) - 60).coerceAtLeast(0)
                                onUpdate(next.takeIf { it > 0 }, set.speedKmh, set.inclinePercent, set.distanceKm, set.reps)
                            },
                            onIncrement = {
                                val next = (set.durationSeconds ?: 0) + 60
                                onUpdate(next, set.speedKmh, set.inclinePercent, set.distanceKm, set.reps)
                            },
                            onTapValue = onOpenDirectEditor,
                            modifier = Modifier.weight(1f)
                        )
                        QuickStepperBox(
                            valueText = displaySpeed?.let { VolumeCalculator.formatWeight(it) } ?: "—",
                            unitLabel = speedUnit.label,
                            onDecrement = {
                                val nextDisp = ((displaySpeed ?: 0.0) - speedUnit.step).coerceAtLeast(0.0)
                                onUpdate(
                                    set.durationSeconds,
                                    nextDisp.takeIf { it > 0.0 }?.let { speedUnit.toKmh(it) },
                                    set.inclinePercent,
                                    set.distanceKm,
                                    set.reps
                                )
                            },
                            onIncrement = {
                                val nextDisp = (displaySpeed ?: 0.0) + speedUnit.step
                                onUpdate(
                                    set.durationSeconds,
                                    speedUnit.toKmh(nextDisp),
                                    set.inclinePercent,
                                    set.distanceKm,
                                    set.reps
                                )
                            },
                            onTapValue = onOpenDirectEditor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    QuickStepperBox(
                        valueText = set.inclinePercent?.let { VolumeCalculator.formatWeight(it) } ?: "0",
                        unitLabel = "% incline",
                        onDecrement = {
                            val next = ((set.inclinePercent ?: 0.0) - 0.5).coerceAtLeast(0.0)
                            onUpdate(set.durationSeconds, set.speedKmh, next, set.distanceKm, set.reps)
                        },
                        onIncrement = {
                            val next = (set.inclinePercent ?: 0.0) + 0.5
                            onUpdate(set.durationSeconds, set.speedKmh, next, set.distanceKm, set.reps)
                        },
                        onTapValue = onOpenDirectEditor,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (set.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = set.notes, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun DirectCardioSetDialog(
    setWithStages: SetWithStages,
    cardioType: CardioExerciseType,
    onSave: (durationSeconds: Int?, speedKmh: Double?, inclinePercent: Double?, distanceKm: Double?, reps: Int?, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    val set = setWithStages.set
    val speedUnit = CardioUnitState.speedUnit
    val distanceUnit = CardioUnitState.distanceUnit
    val isJumpRope = cardioType == CardioExerciseType.JUMP_ROPE
    var timeText by remember {
        mutableStateOf(
            if (isJumpRope) set.durationSeconds?.toString().orEmpty()
            else set.durationSeconds?.let { VolumeCalculator.formatWeight(it / 60.0) }.orEmpty()
        )
    }
    var speedText by remember {
        mutableStateOf(set.speedKmh?.let { VolumeCalculator.formatWeight(speedUnit.fromKmh(it)) }.orEmpty())
    }
    var inclineText by remember { mutableStateOf(set.inclinePercent?.let { VolumeCalculator.formatWeight(it) }.orEmpty()) }
    var distanceText by remember {
        mutableStateOf(set.distanceKm?.let { VolumeCalculator.formatWeight(distanceUnit.fromKm(it)) }.orEmpty())
    }
    var repsText by remember { mutableStateOf(set.reps?.toString().orEmpty()) }
    var notes by remember { mutableStateOf(set.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Cardio Set ${set.setNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isJumpRope) {
                    OutlinedTextField(
                        value = repsText,
                        onValueChange = { repsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Reps (Jumps)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it.filter { c -> c.isDigit() } },
                        label = { Text("Duration (sec)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it },
                        label = { Text("Duration (min, e.g. 20 or 20.5)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = speedText,
                        onValueChange = { speedText = it },
                        label = { Text("Speed (${speedUnit.label})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (cardioType == CardioExerciseType.OUTDOOR_RUNNING) {
                        OutlinedTextField(
                            value = distanceText,
                            onValueChange = { distanceText = it },
                            label = { Text("Distance (${distanceUnit.label}, optional)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = inclineText,
                            onValueChange = { inclineText = it },
                            label = { Text("Incline (%)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (cardioType == CardioExerciseType.GENERAL_CARDIO) {
                        OutlinedTextField(
                            value = repsText,
                            onValueChange = { repsText = it.filter { c -> c.isDigit() } },
                            label = { Text("Reps (optional)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Set Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val durSec = if (isJumpRope) {
                        timeText.toIntOrNull()?.takeIf { it > 0 }
                    } else {
                        timeText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }?.let { kotlin.math.round(it * 60.0).toInt() }
                    }
                    val speed = speedText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }?.let { speedUnit.toKmh(it) }
                    val incline = inclineText.replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0.0 }
                    val dist = distanceText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }?.let { distanceUnit.toKm(it) }
                    val reps = repsText.toIntOrNull()?.takeIf { it > 0 }
                    onSave(durSec, speed, incline, dist, reps, notes.trim())
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
