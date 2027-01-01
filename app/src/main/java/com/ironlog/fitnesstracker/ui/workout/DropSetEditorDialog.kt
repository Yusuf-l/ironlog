package com.ironlog.fitnesstracker.ui.workout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ironlog.fitnesstracker.data.local.relation.SetWithStages
import com.ironlog.fitnesstracker.data.repository.DropStageDraft
import com.ironlog.fitnesstracker.domain.engine.VolumeCalculator
import com.ironlog.fitnesstracker.ui.theme.CoralNegative
import com.ironlog.fitnesstracker.ui.theme.SurfaceBorder
import com.ironlog.fitnesstracker.ui.theme.SurfaceElevated
import com.ironlog.fitnesstracker.ui.theme.TextSecondary
import com.ironlog.fitnesstracker.ui.theme.VioletDropSet

private data class EditableStage(
    val weightText: String,
    val repsText: String
)

@Composable
fun DropSetEditorDialog(
    setWithStages: SetWithStages,
    weightStepKg: Double,
    isBodyweight: Boolean = false,
    isTimed: Boolean = false,
    onSave: (List<DropStageDraft>, String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialStages = remember(setWithStages, isBodyweight) {
        if (setWithStages.stages.isNotEmpty()) {
            setWithStages.orderedStages.map { st ->
                EditableStage(
                    weightText = st.weightKg?.let { VolumeCalculator.formatWeight(it) }
                        ?: if (isBodyweight) "0" else "",
                    repsText = st.reps?.toString().orEmpty()
                )
            }
        } else if (isBodyweight) {
            val baseW = setWithStages.set.additionalWeightKg ?: 0.0
            val dropW = (baseW - 10.0).coerceAtLeast(0.0)
            listOf(
                EditableStage(VolumeCalculator.formatWeight(baseW), setWithStages.set.reps?.toString() ?: "10"),
                EditableStage(VolumeCalculator.formatWeight(dropW), "8")
            )
        } else {
            val baseW = setWithStages.set.weightKg ?: 20.0
            val dropW = (baseW - 10.0).coerceAtLeast(2.5)
            listOf(
                EditableStage(VolumeCalculator.formatWeight(baseW), setWithStages.set.reps?.toString() ?: "10"),
                EditableStage(VolumeCalculator.formatWeight(dropW), "8")
            )
        }
    }

    val stages = remember { mutableStateListOf<EditableStage>().apply { addAll(initialStages) } }
    var notes by remember { mutableStateOf(setWithStages.set.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "Set ${setWithStages.set.setNumber} — Drop Set",
                    style = MaterialTheme.typography.titleLarge,
                    color = VioletDropSet
                )
                Text(
                    text = "Each drop stage is stored independently for accurate volume",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(stages) { index, stage ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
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
                                    Text(
                                        text = if (index == 0) "Stage 1 (Initial)" else "Drop ${index} (Stage ${index + 1})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = VioletDropSet,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (stages.size > 1) {
                                        IconButton(onClick = { stages.removeAt(index) }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Remove stage",
                                                tint = CoralNegative
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Weight controls
                                    Row(
                                        modifier = Modifier.weight(1.2f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilledTonalIconButton(
                                            onClick = {
                                                val v = ((stage.weightText.toDoubleOrNull() ?: 0.0) - weightStepKg)
                                                    .coerceAtLeast(0.0)
                                                stages[index] = stage.copy(weightText = VolumeCalculator.formatWeight(v))
                                            }
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Decrease weight")
                                        }
                                        OutlinedTextField(
                                            value = stage.weightText,
                                            onValueChange = { stages[index] = stage.copy(weightText = it) },
                                            label = { Text(if (isBodyweight) "+kg (0=BW)" else "kg") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 4.dp)
                                        )
                                        FilledTonalIconButton(
                                            onClick = {
                                                val v = (stage.weightText.toDoubleOrNull() ?: 0.0) + weightStepKg
                                                stages[index] = stage.copy(weightText = VolumeCalculator.formatWeight(v))
                                            }
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Increase weight")
                                        }
                                    }

                                    // Reps / Sec field
                                    OutlinedTextField(
                                        value = stage.repsText,
                                        onValueChange = { stages[index] = stage.copy(repsText = it.filter { ch -> ch.isDigit() }) },
                                        label = { Text(if (isTimed) "Sec" else "Reps") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.width(76.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val lastW = stages.lastOrNull()?.weightText?.replace(',', '.')?.toDoubleOrNull()
                            ?: if (isBodyweight) 0.0 else 20.0
                        val nextW = (lastW - 5.0).coerceAtLeast(if (isBodyweight) 0.0 else 2.5)
                        stages.add(EditableStage(VolumeCalculator.formatWeight(nextW), "6"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Another Drop Stage")
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Set Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val drafts = stages.map { st ->
                        val rawW = st.weightText.replace(',', '.').toDoubleOrNull()
                        DropStageDraft(
                            weightKg = if (isBodyweight) (rawW ?: 0.0).coerceAtLeast(0.0) else rawW,
                            reps = st.repsText.toIntOrNull()
                        )
                    }
                    onSave(drafts, notes.trim())
                }
            ) {
                Text("Save Drop Set")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
