package com.ironlog.fitnesstracker.data.export

import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import com.ironlog.fitnesstracker.domain.engine.OneRmCalculator
import com.ironlog.fitnesstracker.domain.engine.VolumeCalculator
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object CsvExporter {

    private val isoDate = DateTimeFormatter.ISO_LOCAL_DATE

    fun export(
        workouts: List<WorkoutWithExercises>,
        dumbbellVolumeMode: DumbbellVolumeMode
    ): String {
        val sb = StringBuilder()
        // UTF-8 BOM for clean Microsoft Excel compatibility
        sb.append('\uFEFF')
        sb.appendLine(
            listOf(
                "Date",
                "Category",
                "Status",
                "Exercise",
                "Muscle Group",
                "Equipment",
                "Load Type",
                "Set #",
                "Set Type",
                "Stage #",
                "Weight (kg)",
                "Additional Weight (kg)",
                "Reps",
                "Approximate",
                "Volume (kg)",
                "Estimated 1RM (kg)",
                "Exercise Notes",
                "Set Notes",
                "Workout Notes"
            ).joinToString(",") { escapeCsv(it) }
        )

        val sorted = workouts.sortedWith(
            compareBy<WorkoutWithExercises> { it.workout.dateEpochDay }
                .thenBy { it.workout.startedAtMillis }
        )

        for (w in sorted) {
            val dateStr = LocalDate.ofEpochDay(w.workout.dateEpochDay).format(isoDate)
            val catStr = w.workout.category.displayName
            val statusStr = w.workout.status.name

            if (w.orderedExercises.isEmpty()) {
                appendRow(
                    sb,
                    listOf(dateStr, catStr, statusStr, "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", w.workout.notes)
                )
                continue
            }

            for (we in w.orderedExercises) {
                val exName = we.workoutExercise.exerciseNameSnapshot
                val muscle = we.workoutExercise.muscleGroupSnapshot.displayName
                val equip = we.workoutExercise.equipmentSnapshot.displayName
                val loadType = we.workoutExercise.loadTypeSnapshot
                val exNotes = we.workoutExercise.notes

                if (we.workoutExercise.hasNoPerformanceRecord || we.orderedSets.isEmpty()) {
                    appendRow(
                        sb,
                        listOf(
                            dateStr, catStr, statusStr, exName, muscle, equip, loadType.displayName,
                            "", "No Record", "", "", "", "", "", "", "", exNotes, "", w.workout.notes
                        )
                    )
                    continue
                }

                for (s in we.orderedSets) {
                    val set = s.set
                    if (set.setType == SetType.DROP_SET && s.stages.isNotEmpty()) {
                        val mult = VolumeCalculator.dumbbellMultiplier(loadType, dumbbellVolumeMode)
                        for (stage in s.orderedStages) {
                            val stageVol = if (stage.weightKg != null && stage.reps != null && stage.weightKg > 0 && stage.reps > 0) {
                                formatDecimal(stage.weightKg * mult * stage.reps)
                            } else ""
                            val stage1Rm = OneRmCalculator.calculateEpley(stage.weightKg, stage.reps)?.let { formatDecimal(it) }.orEmpty()
                            appendRow(
                                sb,
                                listOf(
                                    dateStr, catStr, statusStr, exName, muscle, equip, loadType.displayName,
                                    set.setNumber.toString(), set.setType.displayName, stage.stageOrder.toString(),
                                    stage.weightKg?.let { formatDecimal(it) }.orEmpty(),
                                    "",
                                    stage.reps?.toString().orEmpty(),
                                    if (stage.isApproximate) "Yes" else "No",
                                    stageVol,
                                    stage1Rm,
                                    exNotes,
                                    set.notes,
                                    w.workout.notes
                                )
                            )
                        }
                    } else {
                        val setVol = VolumeCalculator.calculateSetVolume(s, loadType, dumbbellVolumeMode)
                            .weightedVolumeKg?.let { formatDecimal(it) }.orEmpty()
                        val est1Rm = OneRmCalculator.calculateBestSet1Rm(s, loadType)
                            ?.let { formatDecimal(it) }.orEmpty()
                        appendRow(
                            sb,
                            listOf(
                                dateStr, catStr, statusStr, exName, muscle, equip, loadType.displayName,
                                set.setNumber.toString(), set.setType.displayName, "1",
                                set.weightKg?.let { formatDecimal(it) }.orEmpty(),
                                set.additionalWeightKg?.let { formatDecimal(it) }.orEmpty(),
                                set.reps?.toString().orEmpty(),
                                if (set.isApproximate) "Yes" else "No",
                                setVol,
                                est1Rm,
                                exNotes,
                                set.notes,
                                w.workout.notes
                            )
                        )
                    }
                }
            }
        }
        return sb.toString()
    }

    private fun appendRow(sb: StringBuilder, cols: List<String>) {
        sb.appendLine(cols.joinToString(",") { escapeCsv(it) })
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun formatDecimal(v: Double): String =
        String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
}
