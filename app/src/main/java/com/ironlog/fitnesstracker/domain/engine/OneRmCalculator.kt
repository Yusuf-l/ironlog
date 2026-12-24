package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.relation.SetWithStages

/**
 * Estimates 1-Repetition Maximum using the Epley formula:
 * 1RM = weight * (1 + reps / 30).
 * Never treats missing/incomplete values or bodyweight-only reps as zero.
 */
object OneRmCalculator {

    fun calculateEpley(weightKg: Double?, reps: Int?): Double? {
        if (weightKg == null || weightKg <= 0.0 || reps == null || reps <= 0) return null
        if (reps == 1) return weightKg
        // Cap extreme rep extrapolation reliability at 30 reps while still returning valid value
        val effectiveReps = reps.coerceAtMost(30)
        return weightKg * (1.0 + effectiveReps / 30.0)
    }

    fun calculateBestSet1Rm(
        setWithStages: SetWithStages,
        loadType: ExerciseLoadType
    ): Double? {
        val set = setWithStages.set
        if (!set.isCompleted || set.setType == SetType.WARMUP) return null
        if (loadType == ExerciseLoadType.BODYWEIGHT || set.setType == SetType.BODYWEIGHT) {
            return calculateEpley(set.additionalWeightKg, set.reps)
        }
        if (set.setType == SetType.DROP_SET && setWithStages.stages.isNotEmpty()) {
            return setWithStages.orderedStages.mapNotNull { stage ->
                calculateEpley(stage.weightKg, stage.reps)
            }.maxOrNull()
        }
        return calculateEpley(set.weightKg, set.reps)
    }
}
