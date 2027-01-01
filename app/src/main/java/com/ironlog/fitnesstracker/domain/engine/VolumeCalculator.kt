package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.entity.CardioDistanceUnit
import com.ironlog.fitnesstracker.data.local.entity.CardioSpeedUnit
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.relation.SetWithStages
import com.ironlog.fitnesstracker.data.local.relation.WorkoutExerciseWithSets
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import com.ironlog.fitnesstracker.data.repository.CardioUnitState
import java.util.Locale

enum class CardioExerciseType {
    NONE,
    INDOOR_RUNNING,
    OUTDOOR_RUNNING,
    JUMP_ROPE,
    GENERAL_CARDIO
}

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

    private val FULL_BW_SUSPENDED_REGEX =
        Regex("\\b(pull[\\s-]?ups?|chin[\\s-]?ups?|muscle[\\s-]?ups?|barfiks|dips?)\\b")
    private val EXCLUDED_PARTIAL_BW_REGEX =
        Regex("\\b(assisted|bench\\s+dips?|australian)\\b")
    private val TIMED_HOLD_EXERCISE_REGEX =
        Regex("\\b(hold|holds|plank|planks|dead\\s*hang|wall\\s*sit|l-?sit)\\b")

    /**
     * Isometric hold / plank exercises store duration in seconds inside the existing reps column
     * and display as Sec / `35s` across set inputs, summaries, comparisons, history, and PRs.
     */
    fun isTimedHoldExercise(exerciseName: String?): Boolean {
        if (exerciseName.isNullOrBlank()) return false
        val norm = exerciseName.trim().lowercase(Locale.US).replace('ı', 'i')
        return TIMED_HOLD_EXERCISE_REGEX.containsMatchIn(norm)
    }

    fun detectCardioType(
        exerciseName: String?,
        category: WorkoutCategory? = null
    ): CardioExerciseType {
        val norm = exerciseName.orEmpty().trim().lowercase(Locale.US).replace('ı', 'i')
        if (norm.contains("indoor run") || norm.contains("treadmill") || norm.contains("kosu bandi") || norm.contains("koşu band")) {
            return CardioExerciseType.INDOOR_RUNNING
        }
        if (norm.contains("outdoor run") || norm.contains("acik hava kosu") || norm.contains("açık hava koşu")) {
            return CardioExerciseType.OUTDOOR_RUNNING
        }
        if (norm.contains("jump rope") || norm.contains("skipping") || norm.contains("ip atla")) {
            return CardioExerciseType.JUMP_ROPE
        }
        if (category == WorkoutCategory.CARDIO ||
            listOf("running", "cycling", "rowing", "elliptical", "stairmaster", "cardio", "kardiyo", "kardio").any { norm.contains(it) }
        ) {
            return CardioExerciseType.GENERAL_CARDIO
        }
        return CardioExerciseType.NONE
    }

    fun formatDuration(seconds: Int?): String {
        if (seconds == null || seconds <= 0) return "—"
        return when {
            seconds < 60 -> "${seconds}s"
            seconds % 60 == 0 -> "${seconds / 60} min"
            else -> "${seconds / 60}m ${seconds % 60}s"
        }
    }

    /**
     * Only true suspended / full-bodyweight bar & dip movements (Pull-ups, Chin-ups, Dips,
     * Muscle-up and their derivatives) count Settings bodyweightKg toward lifted volume.
     * Partial-bodyweight movements (Push-ups, Back Extension, Hanging Leg Raise, Ab Wheel, etc.)
     * still display as BW / BW + extra kg, but only any extra added weight counts toward kg volume.
     */
    fun countsBodyweightTowardVolume(exerciseName: String): Boolean {
        val norm = exerciseName.trim().lowercase(Locale.US).replace('ı', 'i')
        if (norm.isEmpty()) return false
        if (EXCLUDED_PARTIAL_BW_REGEX.containsMatchIn(norm)) return false
        return FULL_BW_SUSPENDED_REGEX.containsMatchIn(norm)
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
        bodyweightKg: Double? = null,
        includeBodyweightInVolume: Boolean = true
    ): SetVolumeResult {
        val set = setWithStages.set
        if (!set.isCompleted) {
            return SetVolumeResult(null, null, null, hasIncompleteData = true)
        }

        val hasCardioMetrics = set.durationSeconds != null ||
            set.speedKmh != null ||
            set.inclinePercent != null ||
            set.distanceKm != null
        if (hasCardioMetrics && set.weightKg == null && set.additionalWeightKg == null && set.setType != SetType.DROP_SET) {
            return SetVolumeResult(
                weightedVolumeKg = null,
                bodyweightReps = set.reps?.takeIf { it > 0 },
                additionalWeightVolumeKg = null,
                hasIncompleteData = false
            )
        }

        val multiplier = dumbbellMultiplier(loadType, dumbbellVolumeMode)

        if (set.setType == SetType.DROP_SET && setWithStages.stages.isNotEmpty()) {
            if (loadType == ExerciseLoadType.BODYWEIGHT) {
                val baseBw = if (includeBodyweightInVolume) bodyweightKg?.takeIf { it > 0.0 } else null
                var totalVolume = 0.0
                var validWeightedStages = 0
                var totalBwReps = 0
                var totalAddVol = 0.0
                var hasAddVol = false
                var incomplete = false

                for (stage in setWithStages.orderedStages) {
                    val extraKg = stage.weightKg?.takeIf { it > 0.0 } ?: 0.0
                    val r = stage.reps
                    if (r != null && r > 0) {
                        totalBwReps += r
                        if (extraKg > 0.0) {
                            totalAddVol += extraKg * r
                            hasAddVol = true
                        }
                        val stageWeight = (baseBw ?: 0.0) + extraKg
                        if (stageWeight > 0.0) {
                            totalVolume += stageWeight * r
                            validWeightedStages++
                        }
                    } else {
                        incomplete = true
                    }
                }

                return SetVolumeResult(
                    weightedVolumeKg = if (validWeightedStages > 0) totalVolume else null,
                    bodyweightReps = if (totalBwReps > 0) totalBwReps else null,
                    additionalWeightVolumeKg = if (hasAddVol) totalAddVol else null,
                    hasIncompleteData = incomplete
                )
            }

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
            val baseBw = if (includeBodyweightInVolume) bodyweightKg?.takeIf { it > 0.0 } else null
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
        if (detectCardioType(exercise.workoutExercise.exerciseNameSnapshot) != CardioExerciseType.NONE) {
            return null
        }
        val includeBw = countsBodyweightTowardVolume(exercise.workoutExercise.exerciseNameSnapshot)
        var sum = 0.0
        var hasAnyValid = false
        for (s in exercise.orderedSets) {
            if (s.set.setType == SetType.WARMUP) continue
            val vol = calculateSetVolume(
                setWithStages = s,
                loadType = exercise.workoutExercise.loadTypeSnapshot,
                dumbbellVolumeMode = dumbbellVolumeMode,
                bodyweightKg = bodyweightKg,
                includeBodyweightInVolume = includeBw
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
        if (detectCardioType(exercise.workoutExercise.exerciseNameSnapshot) != CardioExerciseType.NONE) {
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

    fun formatSetSummary(
        setWithStages: SetWithStages,
        loadType: ExerciseLoadType,
        isTimed: Boolean = false,
        cardioType: CardioExerciseType = CardioExerciseType.NONE,
        speedUnit: CardioSpeedUnit = CardioUnitState.speedUnit,
        distanceUnit: CardioDistanceUnit = CardioUnitState.distanceUnit
    ): String {
        val set = setWithStages.set
        val hasCardioFields = set.durationSeconds != null ||
            set.speedKmh != null ||
            set.inclinePercent != null ||
            set.distanceKm != null
        if (cardioType != CardioExerciseType.NONE || (hasCardioFields && set.weightKg == null && set.additionalWeightKg == null && set.setType != SetType.DROP_SET)) {
            val parts = buildList {
                if (cardioType == CardioExerciseType.JUMP_ROPE) {
                    set.reps?.takeIf { it > 0 }?.let { add("$it reps") }
                    set.durationSeconds?.takeIf { it > 0 }?.let { add(formatDuration(it)) }
                } else {
                    set.durationSeconds?.takeIf { it > 0 }?.let { add(formatDuration(it)) }
                    set.speedKmh?.takeIf { it > 0.0 }?.let {
                        add("${formatWeight(speedUnit.fromKmh(it))} ${speedUnit.label}")
                    }
                    set.inclinePercent?.takeIf { it > 0.0 }?.let { add("${formatWeight(it)}% incl") }
                    set.distanceKm?.takeIf { it > 0.0 }?.let {
                        add("${formatWeight(distanceUnit.fromKm(it))} ${distanceUnit.label}")
                    }
                    set.reps?.takeIf { it > 0 }?.let { add("$it reps") }
                }
            }
            return parts.joinToString(" · ").ifEmpty { "Cardio set" }
        }
        if (set.setType == SetType.DROP_SET && setWithStages.stages.isNotEmpty()) {
            if (loadType == ExerciseLoadType.BODYWEIGHT) {
                return setWithStages.orderedStages.joinToString(" → ") { stage ->
                    val extra = stage.weightKg?.takeIf { it > 0.0 }
                    val wStr = if (extra != null) "BW + ${formatWeight(extra)} kg" else "BW"
                    if (stage.reps != null) {
                        if (isTimed) "$wStr × ${stage.reps}s" else "$wStr × ${stage.reps}"
                    } else {
                        "$wStr drop"
                    }
                }
            }
            return setWithStages.orderedStages.joinToString(" → ") { stage ->
                val wStr = stage.weightKg?.let { "${formatWeight(it)} kg" } ?: "? kg"
                if (stage.reps != null) {
                    if (isTimed) "$wStr × ${stage.reps}s" else "$wStr × ${stage.reps}"
                } else {
                    "$wStr drop"
                }
            }
        }
        if (loadType == ExerciseLoadType.BODYWEIGHT || set.setType == SetType.BODYWEIGHT) {
            val bwPart = if (set.additionalWeightKg != null && set.additionalWeightKg > 0.0) {
                "BW + ${formatWeight(set.additionalWeightKg)} kg"
            } else {
                "BW"
            }
            val repsPart = if (isTimed) {
                set.reps?.let { "${it}s" } ?: "?s"
            } else {
                set.reps?.let { "$it reps" } ?: "? reps"
            }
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
                if (isTimed) "$approxPrefix${formatWeight(set.weightKg)} $unit × ${set.reps}s"
                else "$approxPrefix${formatWeight(set.weightKg)} $unit × ${set.reps}"
            set.weightKg != null ->
                if (isTimed) "$approxPrefix${formatWeight(set.weightKg)} $unit (sec N/A)"
                else "$approxPrefix${formatWeight(set.weightKg)} $unit (reps N/A)"
            set.reps != null ->
                if (isTimed) "${set.reps}s (weight N/A)"
                else "${set.reps} reps (weight N/A)"
            else -> "Incomplete"
        }
    }
}
