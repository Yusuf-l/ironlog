package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.ExerciseMuscleCatalog
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class MuscleHeatLevel(val label: String) {
    NONE("Not trained"),
    MODERATE_YELLOW("1x Primary"),
    HIGH_RED("2x+ Primary")
}

data class MuscleContribution(
    val workoutDateEpochDay: Long,
    val exerciseName: String,
    val isPrimary: Boolean
)

data class MuscleWeeklyStatus(
    val muscle: TargetMuscle,
    val primaryHits: Int,
    val secondaryHits: Int,
    val primaryEquivalent: Double,
    val heatLevel: MuscleHeatLevel,
    val contributions: List<MuscleContribution>
)

data class WeeklyAnatomySummary(
    val weekStartEpochDay: Long,
    val weekEndEpochDay: Long,
    val workoutCountInWeek: Int,
    val musclesByTarget: Map<TargetMuscle, MuscleWeeklyStatus>,
    val redCount: Int,
    val yellowCount: Int,
    val uncoloredCount: Int
)

/**
 * Computes weekly anatomical muscle activation heatmap using Yusuf's exact rules:
 * - Weekly cycle resets EVERY MONDAY (Monday 00:00 -> Sunday 23:59).
 * - Each completed exercise with at least 1 valid completed non-warmup set contributes:
 *     +1.0 primary-equivalent for each primary muscle targeted
 *     +0.5 primary-equivalent for each secondary muscle targeted (2 secondary exercises = 1 primary!)
 * - Heat color thresholds:
 *     >= 2.0 -> RED (2x+ primary)
 *     >= 1.0 && < 2.0 -> YELLOW (1x primary)
 *     < 1.0 -> UNCOLORED
 */
object WeeklyMuscleHeatmapEngine {

    fun weekBoundsFor(referenceDate: LocalDate, weekOffset: Int = 0): Pair<LocalDate, LocalDate> {
        val monday = referenceDate
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .plusWeeks(weekOffset.toLong())
        val sunday = monday.plusDays(6)
        return monday to sunday
    }

    fun compute(
        completedWorkouts: List<WorkoutWithExercises>,
        referenceDate: LocalDate = LocalDate.now(),
        weekOffset: Int = 0
    ): WeeklyAnatomySummary {
        val (weekStart, weekEnd) = weekBoundsFor(referenceDate, weekOffset)
        val startEpoch = weekStart.toEpochDay()
        val endEpoch = weekEnd.toEpochDay()

        val weekWorkouts = completedWorkouts
            .filter { w ->
                w.workout.status == WorkoutStatus.COMPLETED &&
                    w.workout.dateEpochDay in startEpoch..endEpoch
            }
            .sortedBy { it.workout.dateEpochDay }

        val primaryCounts = mutableMapOf<TargetMuscle, Int>()
        val secondaryCounts = mutableMapOf<TargetMuscle, Int>()
        val contributions = mutableMapOf<TargetMuscle, MutableList<MuscleContribution>>()

        for (w in weekWorkouts) {
            for (we in w.orderedExercises) {
                if (we.workoutExercise.hasNoPerformanceRecord) continue
                val hasValidSet = we.orderedSets.any { s ->
                    s.set.isCompleted && s.set.setType != SetType.WARMUP &&
                        (s.set.reps != null || s.set.weightKg != null || s.stages.isNotEmpty())
                }
                if (!hasValidSet) continue

                val primaryList = we.workoutExercise.primaryMusclesSnapshot.ifEmpty {
                    ExerciseMuscleCatalog.defaultPrimaryFor(
                        we.workoutExercise.exerciseNameSnapshot,
                        we.workoutExercise.muscleGroupSnapshot
                    )
                }.distinct()

                val secondaryList = we.workoutExercise.secondaryMusclesSnapshot
                    .ifEmpty {
                        if (we.workoutExercise.primaryMusclesSnapshot.isEmpty()) {
                            ExerciseMuscleCatalog.defaultSecondaryFor(we.workoutExercise.exerciseNameSnapshot)
                        } else emptyList()
                    }
                    .distinct()
                    .filterNot { it in primaryList }

                for (m in primaryList) {
                    primaryCounts[m] = (primaryCounts[m] ?: 0) + 1
                    contributions.getOrPut(m) { mutableListOf() }.add(
                        MuscleContribution(
                            workoutDateEpochDay = w.workout.dateEpochDay,
                            exerciseName = we.workoutExercise.exerciseNameSnapshot,
                            isPrimary = true
                        )
                    )
                }
                for (m in secondaryList) {
                    secondaryCounts[m] = (secondaryCounts[m] ?: 0) + 1
                    contributions.getOrPut(m) { mutableListOf() }.add(
                        MuscleContribution(
                            workoutDateEpochDay = w.workout.dateEpochDay,
                            exerciseName = we.workoutExercise.exerciseNameSnapshot,
                            isPrimary = false
                        )
                    )
                }
            }
        }

        val statusMap = LinkedHashMap<TargetMuscle, MuscleWeeklyStatus>()
        var redCount = 0
        var yellowCount = 0
        var uncoloredCount = 0

        for (muscle in TargetMuscle.entries) {
            val p = primaryCounts[muscle] ?: 0
            val s = secondaryCounts[muscle] ?: 0
            val eq = p + (s * 0.5)
            val level = when {
                eq >= 2.0 - 1e-9 -> {
                    redCount++
                    MuscleHeatLevel.HIGH_RED
                }
                eq >= 1.0 - 1e-9 -> {
                    yellowCount++
                    MuscleHeatLevel.MODERATE_YELLOW
                }
                else -> {
                    uncoloredCount++
                    MuscleHeatLevel.NONE
                }
            }
            statusMap[muscle] = MuscleWeeklyStatus(
                muscle = muscle,
                primaryHits = p,
                secondaryHits = s,
                primaryEquivalent = eq,
                heatLevel = level,
                contributions = contributions[muscle].orEmpty()
            )
        }

        return WeeklyAnatomySummary(
            weekStartEpochDay = startEpoch,
            weekEndEpochDay = endEpoch,
            workoutCountInWeek = weekWorkouts.size,
            musclesByTarget = statusMap,
            redCount = redCount,
            yellowCount = yellowCount,
            uncoloredCount = uncoloredCount
        )
    }
}
