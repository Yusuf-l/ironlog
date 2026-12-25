package com.ironlog.fitnesstracker.ui.workout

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.entity.WorkoutPlanEntity
import com.ironlog.fitnesstracker.ui.theme.CyanPrimary
import com.ironlog.fitnesstracker.ui.theme.SurfaceBorder
import com.ironlog.fitnesstracker.ui.theme.SurfaceCard
import com.ironlog.fitnesstracker.ui.theme.SurfaceElevated
import com.ironlog.fitnesstracker.ui.theme.TextSecondary

private val CUSTOM_SPLIT_PRESETS: List<Pair<String, WorkoutCategory>> = listOf(
    "Push" to WorkoutCategory.PUSH,
    "Pull" to WorkoutCategory.PULL,
    "Leg & Abs" to WorkoutCategory.LEG_ABS,
    "Chest" to WorkoutCategory.PUSH,
    "Back" to WorkoutCategory.PULL,
    "Shoulders" to WorkoutCategory.PUSH,
    "Arms" to WorkoutCategory.PULL,
    "Upper" to WorkoutCategory.PUSH,
    "Lower" to WorkoutCategory.LEG_ABS,
    "Full Body" to WorkoutCategory.PUSH
)

private fun inferSplitCategory(label: String, fallback: WorkoutCategory): WorkoutCategory {
    val l = label.trim().lowercase()
    if (l.isEmpty()) return fallback
    return when {
        listOf("pull", "back", "sırt", "sirt", "bicep").any { l.contains(it) } -> WorkoutCategory.PULL
        listOf("leg", "bacak", "abs", "karın", "karin", "lower").any { l.contains(it) } -> WorkoutCategory.LEG_ABS
        listOf("push", "chest", "göğüs", "gogus", "shoulder", "omuz", "tricep").any { l.contains(it) } -> WorkoutCategory.PUSH
        else -> fallback
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutPlanEditorDialog(
    existingPlan: WorkoutPlanEntity?,
    exercises: List<ExerciseEntity>,
    onSave: (WorkoutPlanEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(existingPlan) { mutableStateOf(existingPlan?.name.orEmpty()) }
    var category by remember(existingPlan) { mutableStateOf(existingPlan?.category ?: WorkoutCategory.PUSH) }
    var splitLabel by remember(existingPlan) {
        mutableStateOf(
            existingPlan?.customSplitLabel?.takeIf { it.isNotBlank() }
                ?: existingPlan?.category?.displayName
                ?: WorkoutCategory.PUSH.displayName
        )
    }
    var selectedIds by remember(existingPlan) { mutableStateOf(existingPlan?.exerciseIds.orEmpty()) }
    var notes by remember(existingPlan) { mutableStateOf(existingPlan?.notes.orEmpty()) }
    var query by remember { mutableStateOf("") }

    val exById = remember(exercises) { exercises.associateBy { it.id } }
    val filtered = remember(exercises, query) {
        if (query.isBlank()) exercises
        else exercises.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.equipment.displayName.contains(query, ignoreCase = true) ||
                it.category.displayName.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingPlan != null) "Edit Workout Plan" else "Create Workout Plan",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Plan Name") },
                        placeholder = { Text("e.g. Heavy Push A, Arms & Back") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = splitLabel,
                        onValueChange = { value ->
                            splitLabel = value
                            category = inferSplitCategory(value, category)
                        },
                        label = { Text("Split / Category (custom or preset)") },
                        placeholder = { Text("e.g. Shoulders, Back, Chest, Upper A, Omuz...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CUSTOM_SPLIT_PRESETS.forEach { (presetLabel, presetCat) ->
                            FilterChip(
                                selected = splitLabel.trim().equals(presetLabel, ignoreCase = true),
                                onClick = {
                                    splitLabel = presetLabel
                                    category = presetCat
                                },
                                label = { Text(presetLabel) }
                            )
                        }
                    }
                }

                if (selectedIds.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Selected Exercises (${selectedIds.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyanPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                selectedIds.forEachIndexed { idx, id ->
                                    val ex = exById[id]
                                    if (ex != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${idx + 1}. ${ex.name}",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1
                                            )
                                            Row {
                                                IconButton(
                                                    onClick = {
                                                        if (idx > 0) {
                                                            val copy = selectedIds.toMutableList()
                                                            val item = copy.removeAt(idx)
                                                            copy.add(idx - 1, item)
                                                            selectedIds = copy
                                                        }
                                                    },
                                                    enabled = idx > 0,
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                                }
                                                IconButton(
                                                    onClick = {
                                                        if (idx < selectedIds.lastIndex) {
                                                            val copy = selectedIds.toMutableList()
                                                            val item = copy.removeAt(idx)
                                                            copy.add(idx + 1, item)
                                                            selectedIds = copy
                                                        }
                                                    },
                                                    enabled = idx < selectedIds.lastIndex,
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                                }
                                                IconButton(
                                                    onClick = { selectedIds = selectedIds - id },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search exercises to add...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                items(filtered, key = { it.id }) { ex ->
                    val picked = ex.id in selectedIds
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (picked) CyanPrimary.copy(alpha = 0.14f) else SurfaceCard,
                        border = BorderStroke(
                            1.dp,
                            if (picked) CyanPrimary.copy(alpha = 0.6f) else SurfaceBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedIds = if (picked) selectedIds - ex.id else selectedIds + ex.id
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${ex.category.displayName} • ${ex.equipment.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            if (picked) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = CyanPrimary)
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Plan Notes (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanedSplit = splitLabel.trim().ifEmpty { category.displayName }
                    val resolvedCat = inferSplitCategory(cleanedSplit, category)
                    val base = existingPlan ?: WorkoutPlanEntity(name = name.trim(), category = resolvedCat)
                    onSave(
                        base.copy(
                            name = name.trim(),
                            category = resolvedCat,
                            customSplitLabel = cleanedSplit,
                            exerciseIds = selectedIds,
                            notes = notes.trim()
                        )
                    )
                },
                enabled = name.isNotBlank() && selectedIds.isNotEmpty()
            ) {
                Text(if (existingPlan != null) "Save Plan" else "Create Plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
