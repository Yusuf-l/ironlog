package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.relation.SetWithStages
import com.ironlog.fitnesstracker.data.local.relation.WorkoutExerciseWithSets
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import java.util.Locale

data class SetVolumeResult(
    val weightedVolumeKg: Double?,
    val bodyweightReps: Int?,
    val additionalWeightVolumeKg: Double?,
    val hasIncompleteData: Boolean
)

object VolumeCalculator {

    fun dumbbellMultiplier(
        loadType: ExerciseLoadType,
        mode: DumbbellVolumeMode
    ): Double = when {
        // Single-arm / Unilateral (L/R) always counts Left + Right side = 2x total exercise volume
        loadType == ExerciseLoadType.UNILATERAL -> 2.0
        // Dumbbell exercises strictly keep their own Single vs Double setting unchanged
        loadType == ExerciseLoadType.DUMBBELL_SINGLE && mode == DumbbellVolumeMode.DOUBLE_PER_DUMBBELL -> 2.0
        else -> 1.0
    }

    /**
     * Computes volume for a single set while strictly obeying:
     * - Drop sets calculate every stage independently.
     * - Bodyweight exercises distinguish bodyweight reps from additional weight.
     * - Incomplete records (null weight or null reps) are never treated as zero.
     */
    fun calculateSetVolume(
        setWithStages: SetWithStages,
        loadType: ExerciseLoadType,
        dumbbellVolumeMode: DumbbellVolumeMode = DumbbellVolumeMode.SINGLE_AS_ENTERED,
        bodyweightKg: Double? = null
    ): SetVolumeResult {
        val set = setWithStages.set
        if (!set.isCompleted) {
            return SetVolumeResult(null, null, null, hasIncompleteData = true)
        }

        val multiplier = dumbbellMultiplier(loadType, dumbbellVolumeMode)

        if (set.setType == SetType.DROP_SET && setWithStages.stages.isNotEmpty()) {
            var totalVolume = 0.0
            var validStageCount = 0
            var incomplete = false

            for (stage in setWithStages.orderedStages) {
                val w = stage.weightKg
                val r = stage.reps
                if (w != null && w > 0.0 && r != null && r > 0) {
                    totalVolume += (w * multiplier) * r
                    validStageCount++
                } else {
                    incomplete = true
                }
            }

            return SetVolumeResult(
                weightedVolumeKg = if (validStageCount > 0) totalVolume else null,
                bodyweightReps = null,
                additionalWeightVolumeKg = null,
                hasIncompleteData = incomplete
            )
        }

        if (loadType == ExerciseLoadType.BODYWEIGHT || set.setType == SetType.BODYWEIGHT) {
            val reps = set.reps
            val addWeight = set.additionalWeightKg?.takeIf { it > 0.0 } ?: 0.0
            val bwReps = if (reps != null && reps > 0) reps else null
            val addVol = if (addWeight > 0.0 && bwReps != null) addWeight * bwReps else null
            val baseBw = bodyweightKg?.takeIf { it > 0.0 }
            val totalBwVol = if (bwReps != null) {
                if (baseBw != null) (baseBw + addWeight) * bwReps else addVol
            } else {
                null
            }
            return SetVolumeResult(
                weightedVolumeKg = totalBwVol,
                bodyweightReps = bwReps,
                additionalWeightVolumeKg = addVol,
                hasIncompleteData = reps == null
            )
        }

        val w = set.weightKg
        val r = set.reps
        return if (w != null && w > 0.0 && r != null && r > 0) {
            SetVolumeResult(
                weightedVolumeKg = (w * multiplier) * r,
                bodyweightReps = null,
                additionalWeightVolumeKg = null,
                hasIncompleteData = set.isApproximate
            )
        } else {
            SetVolumeResult(
                weightedVolumeKg = null,
                bodyweightReps = null,
                additionalWeightVolumeKg = null,
                hasIncompleteData = true
            )
        }
    }

    fun calculateExerciseVolume(
        exercise: WorkoutExerciseWithSets,
        dumbbellVolumeMode: DumbbellVolumeMode = DumbbellVolumeMode.SINGLE_AS_ENTERED,
        bodyweightKg: Double? = null
    ): Double? {
        if (exercise.workoutExercise.hasNoPerformanceRecord || exercise.sets.isEmpty()) {
            return null
        }
        var sum = 0.0
        var hasAnyValid = false
        for (s in exercise.orderedSets) {
            if (s.set.setType == SetType.WARMUP) continue
            val vol = calculateSetVolume(
                setWithStages = s,
                loadType = exercise.workoutExercise.loadTypeSnapshot,
                dumbbellVolumeMode = dumbbellVolumeMode,
                bodyweightKg = bodyweightKg
            ).weightedVolumeKg
            if (vol != null) {
                sum += vol
                hasAnyValid = true
            }
        }
        return if (hasAnyValid) sum else null
    }

    fun calculateExerciseTotalReps(exercise: WorkoutExerciseWithSets): Int? {
        if (exercise.workoutExercise.hasNoPerformanceRecord || exercise.sets.isEmpty()) {
            return null
        }
        var total = 0
        var hasAny = false
        for (s in exercise.orderedSets) {
            if (s.set.setType == SetType.WARMUP || !s.set.isCompleted) continue
            if (s.set.setType == SetType.DROP_SET && s.stages.isNotEmpty()) {
                for (stage in s.orderedStages) {
                    val r = stage.reps
                    if (r != null && r > 0) {
                        total += r
                        hasAny = true
                    }
                }
            } else {
                val r = s.set.reps
                if (r != null && r > 0) {
                    total += r
                    hasAny = true
                }
            }
        }
        return if (hasAny) total else null
    }

    fun calculateWorkoutVolume(
        workout: WorkoutWithExercises,
        dumbbellVolumeMode: DumbbellVolumeMode = DumbbellVolumeMode.SINGLE_AS_ENTERED,
        bodyweightKg: Double? = null
    ): Double {
        return workout.exercises.mapNotNull {
            calculateExerciseVolume(it, dumbbellVolumeMode, bodyweightKg)
        }.sum()
    }

    fun formatWeight(weight: Double?): String {
        if (weight == null) return "—"
        return if (weight % 1.0 == 0.0) {
            weight.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", weight).trimEnd('0').trimEnd('.')
        }
    }

    fun formatSetSummary(setWithStages: SetWithStages, loadType: ExerciseLoadType): String {
        val set = setWithStages.set
        if (set.setType == SetType.DROP_SET && setWithStages.stages.isNotEmpty()) {
            return setWithStages.orderedStages.joinToString(" → ") { stage ->
                val wStr = stage.weightKg?.let { "${formatWeight(it)} kg" } ?: "? kg"
                val rStr = stage.reps?.toString() ?: "drop"
                if (stage.reps != null) "$wStr × $rStr" else "$wStr $rStr"
            }
        }
        if (loadType == ExerciseLoadType.BODYWEIGHT || set.setType == SetType.BODYWEIGHT) {
            val bwPart = if (set.additionalWeightKg != null && set.additionalWeightKg > 0.0) {
                "BW + ${formatWeight(set.additionalWeightKg)} kg"
            } else {
                "BW"
            }
            val repsPart = set.reps?.let { "$it reps" } ?: "? reps"
            return "$bwPart × $repsPart"
        }
        val approxPrefix = if (set.isApproximate) "~" else ""
        val unit = when (loadType) {
            ExerciseLoadType.DUMBBELL_SINGLE -> "kg/db"
            ExerciseLoadType.UNILATERAL -> "kg/side"
            else -> "kg"
        }
        return when {
            set.weightKg != null && set.reps != null ->
                "$approxPrefix${formatWeight(set.weightKg)} $unit × ${set.reps}"
            set.weightKg != null ->
                "$approxPrefix${formatWeight(set.weightKg)} $unit (reps N/A)"
            set.reps != null ->
                "${set.reps} reps (weight N/A)"
            else -> "Incomplete"
        }
    }
}
