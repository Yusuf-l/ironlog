package com.ironlog.fitnesstracker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.MuscleGroup
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.ui.theme.SurfaceBorder
import com.ironlog.fitnesstracker.ui.theme.SurfaceElevated
import com.ironlog.fitnesstracker.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExercisePickerDialog(
    exercises: List<ExerciseEntity>,
    initialCategory: WorkoutCategory?,
    onSelectExercise: (ExerciseEntity) -> Unit,
    onCreateCustomExercise: (
        name: String,
        muscleGroup: MuscleGroup,
        equipment: EquipmentType,
        category: WorkoutCategory,
        loadType: ExerciseLoadType,
        primaryMuscles: List<TargetMuscle>,
        secondaryMuscles: List<TargetMuscle>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var showCreateForm by remember { mutableStateOf(false) }

    if (showCreateForm) {
        CreateCustomExerciseDialog(
            initialCategory = selectedCategory ?: WorkoutCategory.PUSH,
            initialName = query,
            onSave = { name, muscle, equip, cat, loadType, primary, secondary ->
                onCreateCustomExercise(name, muscle, equip, cat, loadType, primary, secondary)
                showCreateForm = false
            },
            onDismiss = { showCreateForm = false }
        )
        return
    }

    val filtered = remember(exercises, query, selectedCategory) {
        exercises.filter { ex ->
            val catMatch = selectedCategory == null || ex.category == selectedCategory
            val qMatch = query.isBlank() ||
                ex.name.contains(query, ignoreCase = true) ||
                ex.muscleGroup.displayName.contains(query, ignoreCase = true) ||
                ex.equipment.displayName.contains(query, ignoreCase = true) ||
                ex.effectivePrimaryMuscles.any {
                    it.displayName.contains(query, ignoreCase = true) ||
                        it.shortName.contains(query, ignoreCase = true)
                } ||
                ex.secondaryMuscles.any {
                    it.displayName.contains(query, ignoreCase = true) ||
                        it.shortName.contains(query, ignoreCase = true)
                }
            catMatch && qMatch
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Select Exercise", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick = { showCreateForm = true }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("New")
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search name or muscle (e.g. Rear Delt, Lats)...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") }
                    )
                    WorkoutCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 330.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No matching exercise", color = TextSecondary)
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(onClick = { showCreateForm = true }) {
                                    Text("Create \"${query.ifBlank { "Custom Exercise" }}\"")
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { ex ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceElevated,
                                border = BorderStroke(1.dp, SurfaceBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectExercise(ex) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ex.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${ex.equipment.displayName} • ${ex.loadType.shortLabel}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                        CategoryBadge(ex.category)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    MuscleTagRow(
                                        primaryMuscles = ex.effectivePrimaryMuscles,
                                        secondaryMuscles = ex.secondaryMuscles,
                                        compact = true
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCustomExerciseDialog(
    initialCategory: WorkoutCategory,
    initialName: String = "",
    onSave: (
        name: String,
        muscleGroup: MuscleGroup,
        equipment: EquipmentType,
        category: WorkoutCategory,
        loadType: ExerciseLoadType,
        primaryMuscles: List<TargetMuscle>,
        secondaryMuscles: List<TargetMuscle>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var category by remember { mutableStateOf(initialCategory) }
    var muscleGroup by remember {
        mutableStateOf(
            when (initialCategory) {
                WorkoutCategory.PUSH -> MuscleGroup.CHEST
                WorkoutCategory.PULL -> MuscleGroup.BACK
                WorkoutCategory.LEG_ABS -> MuscleGroup.LEGS
                WorkoutCategory.CARDIO -> MuscleGroup.FULL_BODY
            }
        )
    }
    var equipment by remember { mutableStateOf(EquipmentType.DUMBBELL) }
    var loadType by remember { mutableStateOf(ExerciseLoadType.DUMBBELL_SINGLE) }
    var primaryMuscles by remember { mutableStateOf(TargetMuscle.defaultForGroup(muscleGroup).toSet()) }
    var secondaryMuscles by remember { mutableStateOf(emptySet<TargetMuscle>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Exercise", style = MaterialTheme.typography.titleLarge) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Exercise Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text("Workout Split", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WorkoutCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.displayName) }
                            )
                        }
                    }
                }
                item {
                    Text("Main Muscle Group", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MuscleGroup.entries.forEach { m ->
                            FilterChip(
                                selected = muscleGroup == m,
                                onClick = {
                                    muscleGroup = m
                                    primaryMuscles = TargetMuscle.defaultForGroup(m).toSet()
                                    secondaryMuscles = secondaryMuscles - primaryMuscles
                                },
                                label = { Text(m.displayName) }
                            )
                        }
                    }
                }
                item {
                    Text("Primary Target Muscles (+1.0 weekly hit)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        TargetMuscle.entries.forEach { tm ->
                            val isSelected = tm in primaryMuscles
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected && primaryMuscles.size > 1) {
                                        primaryMuscles = primaryMuscles - tm
                                    } else {
                                        primaryMuscles = primaryMuscles + tm
                                        secondaryMuscles = secondaryMuscles - tm
                                    }
                                },
                                label = { Text(tm.shortName) }
                            )
                        }
                    }
                }
                item {
                    Text("Secondary / Synergist Muscles (+0.5 weekly hit)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        TargetMuscle.entries.filterNot { it in primaryMuscles }.forEach { tm ->
                            val isSelected = tm in secondaryMuscles
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    secondaryMuscles = if (isSelected) secondaryMuscles - tm else secondaryMuscles + tm
                                },
                                label = { Text(tm.shortName) }
                            )
                        }
                    }
                }
                item {
                    Text("Equipment", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EquipmentType.entries.forEach { eq ->
                            FilterChip(
                                selected = equipment == eq,
                                onClick = {
                                    equipment = eq
                                    loadType = when (eq) {
                                        EquipmentType.BODYWEIGHT -> ExerciseLoadType.BODYWEIGHT
                                        EquipmentType.DUMBBELL -> ExerciseLoadType.DUMBBELL_SINGLE
                                        else -> ExerciseLoadType.STANDARD
                                    }
                                },
                                label = { Text(eq.displayName) }
                            )
                        }
                    }
                }
                item {
                    Text("Weight Tracking Mode", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExerciseLoadType.entries.forEach { lt ->
                            FilterChip(
                                selected = loadType == lt,
                                onClick = { loadType = lt },
                                label = { Text(lt.displayName) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            name.trim(),
                            muscleGroup,
                            equipment,
                            category,
                            loadType,
                            primaryMuscles.toList(),
                            secondaryMuscles.toList()
                        )
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Add Exercise")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
