package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.ExerciseMuscleCatalog
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class AnatomyPeriodMode(val label: String) {
    WEEK("Week"),
    DAYS_30("30D"),
    UNTRAINED("Untrained")
}

/**
 * 5-step scientific fractional weekly set volume scale (ACSM / hypertrophy guidelines):
 * - Untouched: 0 effective sets
 * - Light: 0.5 – 3.5 sets (activation / minimal stimulus)
 * - Moderate: 4.0 – 7.5 sets (maintenance / moderate stimulus)
 * - High: 8.0 – 11.5 sets (hypertrophy sweet spot)
 * - Full Volume: 12.0+ sets (peak weekly hypertrophy volume)
 *
 * For the 30D rolling view, thresholds scale cleanly by 4x (e.g. 48+ sets = Full Volume).
 */
enum class MuscleHeatLevel(val label: String, val tierIndex: Int) {
    UNTOUCHED("Untouched", 0),
    LIGHT("Light", 1),
    MODERATE("Moderate", 2),
    HIGH("High Volume", 3),
    FULL_VOLUME("Full Volume", 4)
}

data class MuscleContribution(
    val workoutDateEpochDay: Long,
    val exerciseName: String,
    val workingSets: Int,
    val isPrimary: Boolean,
    val effectiveSetsAdded: Double
)

data class MuscleWeeklyStatus(
    val muscle: TargetMuscle,
    val directSets: Int,
    val secondarySets: Int,
    val effectiveSets: Double,
    val sessionsTrained: Int,
    val targetFullVolumeSets: Double,
    val heatLevel: MuscleHeatLevel,
    val contributions: List<MuscleContribution>
)

data class WeeklyAnatomySummary(
    val periodMode: AnatomyPeriodMode,
    val rangeStartEpochDay: Long,
    val rangeEndEpochDay: Long,
    val workoutCountInRange: Int,
    val targetFullVolumeSets: Double,
    val musclesByTarget: Map<TargetMuscle, MuscleWeeklyStatus>,
    val highOrFullCount: Int,
    val lightOrModerateCount: Int,
    val untouchedCount: Int
)

/**
 * Anatomically accurate fractional working-set volume engine:
 * - Week mode resets EVERY MONDAY (Monday 00:00 -> Sunday 23:59).
 * - Each completed non-warmup working set credits:
 *     +1.0 effective set to each Primary target muscle
 *     +0.5 effective set to each Secondary (synergist) muscle
 * - Warmup sets and exercises marked hasNoPerformanceRecord are excluded.
 */
object WeeklyMuscleHeatmapEngine {

    const val WEEKLY_FULL_VOLUME_SETS = 12.0
    const val THIRTY_DAY_FULL_VOLUME_SETS = 48.0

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
        weekOffset: Int = 0,
        periodMode: AnatomyPeriodMode = AnatomyPeriodMode.WEEK
    ): WeeklyAnatomySummary {
        val (rangeStart, rangeEnd, targetFullSets) = when (periodMode) {
            AnatomyPeriodMode.WEEK, AnatomyPeriodMode.UNTRAINED -> {
                val (mon, sun) = weekBoundsFor(referenceDate, weekOffset)
                Triple(mon, sun, WEEKLY_FULL_VOLUME_SETS)
            }
            AnatomyPeriodMode.DAYS_30 -> {
                val end = referenceDate
                val start = referenceDate.minusDays(29)
                Triple(start, end, THIRTY_DAY_FULL_VOLUME_SETS)
            }
        }

        val startEpoch = rangeStart.toEpochDay()
        val endEpoch = rangeEnd.toEpochDay()

        val rangeWorkouts = completedWorkouts
            .filter { w ->
                w.workout.status == WorkoutStatus.COMPLETED &&
                    w.workout.dateEpochDay in startEpoch..endEpoch
            }
            .sortedBy { it.workout.dateEpochDay }

        val directSetsMap = mutableMapOf<TargetMuscle, Int>()
        val secondarySetsMap = mutableMapOf<TargetMuscle, Int>()
        val sessionDatesMap = mutableMapOf<TargetMuscle, MutableSet<Long>>()
        val contributionsMap = mutableMapOf<TargetMuscle, MutableList<MuscleContribution>>()

        for (w in rangeWorkouts) {
            if (w.workout.category == WorkoutCategory.CARDIO) continue
            for (we in w.orderedExercises) {
                if (we.workoutExercise.hasNoPerformanceRecord) continue
                if (VolumeCalculator.detectCardioType(we.workoutExercise.exerciseNameSnapshot) != CardioExerciseType.NONE) continue
                val workingSetsCount = we.orderedSets.count { s ->
                    s.set.isCompleted && s.set.setType != SetType.WARMUP &&
                        (s.set.reps != null || s.set.weightKg != null || s.stages.isNotEmpty())
                }
                if (workingSetsCount <= 0) continue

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
                    directSetsMap[m] = (directSetsMap[m] ?: 0) + workingSetsCount
                    sessionDatesMap.getOrPut(m) { mutableSetOf() }.add(w.workout.dateEpochDay)
                    contributionsMap.getOrPut(m) { mutableListOf() }.add(
                        MuscleContribution(
                            workoutDateEpochDay = w.workout.dateEpochDay,
                            exerciseName = we.workoutExercise.exerciseNameSnapshot,
                            workingSets = workingSetsCount,
                            isPrimary = true,
                            effectiveSetsAdded = workingSetsCount.toDouble()
                        )
                    )
                }
                for (m in secondaryList) {
                    secondarySetsMap[m] = (secondarySetsMap[m] ?: 0) + workingSetsCount
                    sessionDatesMap.getOrPut(m) { mutableSetOf() }.add(w.workout.dateEpochDay)
                    contributionsMap.getOrPut(m) { mutableListOf() }.add(
                        MuscleContribution(
                            workoutDateEpochDay = w.workout.dateEpochDay,
                            exerciseName = we.workoutExercise.exerciseNameSnapshot,
                            workingSets = workingSetsCount,
                            isPrimary = false,
                            effectiveSetsAdded = workingSetsCount * 0.5
                        )
                    )
                }
            }
        }

        val scale = targetFullSets / WEEKLY_FULL_VOLUME_SETS // 1.0 for Week, 4.0 for 30D
        val statusMap = LinkedHashMap<TargetMuscle, MuscleWeeklyStatus>()
        var highOrFull = 0
        var lightOrModerate = 0
        var untouched = 0

        for (muscle in TargetMuscle.entries) {
            val direct = directSetsMap[muscle] ?: 0
            val secondary = secondarySetsMap[muscle] ?: 0
            val effective = direct + (secondary * 0.5)
            val normalizedWeeklyEq = effective / scale

            val level = when {
                effective <= 0.0 -> {
                    untouched++
                    MuscleHeatLevel.UNTOUCHED
                }
                normalizedWeeklyEq >= 12.0 - 1e-9 -> {
                    highOrFull++
                    MuscleHeatLevel.FULL_VOLUME
                }
                normalizedWeeklyEq >= 8.0 - 1e-9 -> {
                    highOrFull++
                    MuscleHeatLevel.HIGH
                }
                normalizedWeeklyEq >= 4.0 - 1e-9 -> {
                    lightOrModerate++
                    MuscleHeatLevel.MODERATE
                }
                else -> {
                    lightOrModerate++
                    MuscleHeatLevel.LIGHT
                }
            }

            statusMap[muscle] = MuscleWeeklyStatus(
                muscle = muscle,
                directSets = direct,
                secondarySets = secondary,
                effectiveSets = effective,
                sessionsTrained = sessionDatesMap[muscle]?.size ?: 0,
                targetFullVolumeSets = targetFullSets,
                heatLevel = level,
                contributions = contributionsMap[muscle].orEmpty()
            )
        }

        return WeeklyAnatomySummary(
            periodMode = periodMode,
            rangeStartEpochDay = startEpoch,
            rangeEndEpochDay = endEpoch,
            workoutCountInRange = rangeWorkouts.size,
            targetFullVolumeSets = targetFullSets,
            musclesByTarget = statusMap,
            highOrFullCount = highOrFull,
            lightOrModerateCount = lightOrModerate,
            untouchedCount = untouched
        )
    }
}
