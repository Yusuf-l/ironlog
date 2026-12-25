package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.ExerciseMuscleCatalog
import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseSetEntity
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.entity.WorkoutEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus
import com.ironlog.fitnesstracker.data.local.relation.SetWithStages
import com.ironlog.fitnesstracker.data.local.relation.WorkoutExerciseWithSets
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate

class WeeklyMuscleHeatmapEngineTest {

    private fun makeWorkoutExercise(
        id: Long,
        workoutId: Long,
        name: String,
        primary: List<TargetMuscle>,
        secondary: List<TargetMuscle>,
        workingSets: Int = 3,
        warmupSets: Int = 0,
        noRecord: Boolean = false
    ): WorkoutExerciseWithSets {
        val sets = mutableListOf<SetWithStages>()
        if (!noRecord) {
            repeat(warmupSets) { idx ->
                sets.add(
                    SetWithStages(
                        ExerciseSetEntity(
                            id = id * 100 + idx,
                            workoutExerciseId = id,
                            setNumber = idx + 1,
                            setType = SetType.WARMUP,
                            weightKg = 20.0,
                            reps = 12
                        ),
                        emptyList()
                    )
                )
            }
            repeat(workingSets) { idx ->
                sets.add(
                    SetWithStages(
                        ExerciseSetEntity(
                            id = id * 100 + 50 + idx,
                            workoutExerciseId = id,
                            setNumber = warmupSets + idx + 1,
                            setType = SetType.NORMAL,
                            weightKg = 60.0,
                            reps = 10
                        ),
                        emptyList()
                    )
                )
            }
        }
        return WorkoutExerciseWithSets(
            workoutExercise = WorkoutExerciseEntity(
                id = id,
                workoutId = workoutId,
                exerciseId = id,
                exerciseNameSnapshot = name,
                muscleGroupSnapshot = primary.first().parentGroup,
                equipmentSnapshot = EquipmentType.CABLE,
                loadTypeSnapshot = ExerciseLoadType.STANDARD,
                hasNoPerformanceRecord = noRecord,
                primaryMusclesSnapshot = primary,
                secondaryMusclesSnapshot = secondary
            ),
            sets = sets
        )
    }

    @Test
    fun fractionalEffectiveSets_computesFiveLevelHypertrophyScaleAccurately() {
        val mon = LocalDate.of(2026, 12, 21)
        val thu = LocalDate.of(2026, 12, 24)

        val w1 = WorkoutWithExercises(
            workout = WorkoutEntity(
                id = 1,
                dateEpochDay = mon.toEpochDay(),
                startedAtMillis = 1000L,
                finishedAtMillis = 2000L,
                category = WorkoutCategory.PUSH,
                status = WorkoutStatus.COMPLETED
            ),
            exercises = listOf(
                // 6 working sets + 1 warmup (excluded) -> MID_CHEST +6.0, FRONT_DELTS +3.0, TRICEPS_LAT +3.0
                makeWorkoutExercise(
                    1, 1, "Chest Press",
                    primary = listOf(TargetMuscle.MID_CHEST),
                    secondary = listOf(TargetMuscle.FRONT_DELTS, TargetMuscle.TRICEPS_LATERAL_MEDIAL),
                    workingSets = 6,
                    warmupSets = 1
                ),
                // 4 working sets -> UPPER_CHEST +4.0, FRONT_DELTS +2.0, TRICEPS_LAT +2.0
                makeWorkoutExercise(
                    2, 1, "Incline Dumbbell Press",
                    primary = listOf(TargetMuscle.UPPER_CHEST),
                    secondary = listOf(TargetMuscle.FRONT_DELTS, TargetMuscle.TRICEPS_LATERAL_MEDIAL),
                    workingSets = 4
                )
            )
        )

        val w2 = WorkoutWithExercises(
            workout = WorkoutEntity(
                id = 2,
                dateEpochDay = thu.toEpochDay(),
                startedAtMillis = 3000L,
                finishedAtMillis = 4000L,
                category = WorkoutCategory.PUSH,
                status = WorkoutStatus.COMPLETED
            ),
            exercises = listOf(
                // 6 working sets -> MID_CHEST total = 12.0 (FULL_VOLUME)
                makeWorkoutExercise(
                    3, 2, "Barbell Bench Press",
                    primary = listOf(TargetMuscle.MID_CHEST),
                    secondary = listOf(TargetMuscle.FRONT_DELTS),
                    workingSets = 6
                ),
                // 4 working sets -> TRICEPS_LAT = 4 direct + 5 secondary = 9.0 (HIGH), LONG_HEAD = 2.0 (LIGHT)
                makeWorkoutExercise(
                    4, 2, "Triceps Pushdown",
                    primary = listOf(TargetMuscle.TRICEPS_LATERAL_MEDIAL),
                    secondary = listOf(TargetMuscle.TRICEPS_LONG_HEAD),
                    workingSets = 4
                ),
                // No-record exercise -> excluded (0.0 UNTOUCHED)
                makeWorkoutExercise(
                    5, 2, "Cable Pullover",
                    primary = listOf(TargetMuscle.LATS),
                    secondary = emptyList(),
                    workingSets = 3,
                    noRecord = true
                )
            )
        )

        val summary = WeeklyMuscleHeatmapEngine.compute(
            completedWorkouts = listOf(w1, w2),
            referenceDate = thu,
            weekOffset = 0,
            periodMode = AnatomyPeriodMode.WEEK
        )

        // MID_CHEST: 12.0 effective sets -> FULL_VOLUME
        assertEquals(12.0, summary.musclesByTarget[TargetMuscle.MID_CHEST]!!.effectiveSets, 0.001)
        assertEquals(2, summary.musclesByTarget[TargetMuscle.MID_CHEST]!!.sessionsTrained)
        assertEquals(MuscleHeatLevel.FULL_VOLUME, summary.musclesByTarget[TargetMuscle.MID_CHEST]!!.heatLevel)

        // TRICEPS_LATERAL_MEDIAL: 4 direct + 10 secondary * 0.5 = 9.0 -> HIGH
        assertEquals(9.0, summary.musclesByTarget[TargetMuscle.TRICEPS_LATERAL_MEDIAL]!!.effectiveSets, 0.001)
        assertEquals(MuscleHeatLevel.HIGH, summary.musclesByTarget[TargetMuscle.TRICEPS_LATERAL_MEDIAL]!!.heatLevel)

        // UPPER_CHEST: 4.0 effective sets -> MODERATE
        assertEquals(4.0, summary.musclesByTarget[TargetMuscle.UPPER_CHEST]!!.effectiveSets, 0.001)
        assertEquals(MuscleHeatLevel.MODERATE, summary.musclesByTarget[TargetMuscle.UPPER_CHEST]!!.heatLevel)

        // TRICEPS_LONG_HEAD: 4 secondary * 0.5 = 2.0 -> LIGHT
        assertEquals(2.0, summary.musclesByTarget[TargetMuscle.TRICEPS_LONG_HEAD]!!.effectiveSets, 0.001)
        assertEquals(MuscleHeatLevel.LIGHT, summary.musclesByTarget[TargetMuscle.TRICEPS_LONG_HEAD]!!.heatLevel)

        // LATS: no-record excluded -> 0.0 UNTOUCHED
        assertEquals(0.0, summary.musclesByTarget[TargetMuscle.LATS]!!.effectiveSets, 0.001)
        assertEquals(MuscleHeatLevel.UNTOUCHED, summary.musclesByTarget[TargetMuscle.LATS]!!.heatLevel)
    }

    @Test
    fun mondayResetAnd30DayMode_behaveCorrectly() {
        val sunday = LocalDate.of(2026, 12, 20)
        val monday = LocalDate.of(2026, 12, 21)

        val sundayWorkout = WorkoutWithExercises(
            workout = WorkoutEntity(
                id = 1,
                dateEpochDay = sunday.toEpochDay(),
                startedAtMillis = 1000L,
                finishedAtMillis = 2000L,
                category = WorkoutCategory.PUSH,
                status = WorkoutStatus.COMPLETED
            ),
            exercises = listOf(
                makeWorkoutExercise(1, 1, "Chest Press", listOf(TargetMuscle.MID_CHEST), emptyList(), workingSets = 4)
            )
        )

        // Monday resets Week mode
        val thisWeek = WeeklyMuscleHeatmapEngine.compute(
            completedWorkouts = listOf(sundayWorkout),
            referenceDate = monday,
            weekOffset = 0,
            periodMode = AnatomyPeriodMode.WEEK
        )
        assertEquals(0, thisWeek.workoutCountInRange)
        assertEquals(MuscleHeatLevel.UNTOUCHED, thisWeek.musclesByTarget[TargetMuscle.MID_CHEST]!!.heatLevel)

        // Last week retains Sunday Dec 20
        val lastWeek = WeeklyMuscleHeatmapEngine.compute(
            completedWorkouts = listOf(sundayWorkout),
            referenceDate = monday,
            weekOffset = -1,
            periodMode = AnatomyPeriodMode.WEEK
        )
        assertEquals(4.0, lastWeek.musclesByTarget[TargetMuscle.MID_CHEST]!!.effectiveSets, 0.001)
        assertEquals(MuscleHeatLevel.MODERATE, lastWeek.musclesByTarget[TargetMuscle.MID_CHEST]!!.heatLevel)

        // 30D rolling mode includes Sunday Dec 20 with 4x scaled target (48 sets) -> 4 sets = LIGHT
        val thirtyDays = WeeklyMuscleHeatmapEngine.compute(
            completedWorkouts = listOf(sundayWorkout),
            referenceDate = monday,
            periodMode = AnatomyPeriodMode.DAYS_30
        )
        assertEquals(1, thirtyDays.workoutCountInRange)
        assertEquals(4.0, thirtyDays.musclesByTarget[TargetMuscle.MID_CHEST]!!.effectiveSets, 0.001)
        assertEquals(MuscleHeatLevel.LIGHT, thirtyDays.musclesByTarget[TargetMuscle.MID_CHEST]!!.heatLevel)
    }

    @Test
    fun catalogIncludesAllNewRequestedVariations() {
        assertNotNull(ExerciseMuscleCatalog.findSpec("Plate-Loaded Seated Row"))
        assertNotNull(ExerciseMuscleCatalog.findSpec("Machine Shoulder Press"))
        assertNotNull(ExerciseMuscleCatalog.findSpec("Overhead Cable Triceps Extension"))
        assertNotNull(ExerciseMuscleCatalog.findSpec("Overhead Dumbbell Triceps Extension"))
        assertNotNull(ExerciseMuscleCatalog.findSpec("Back Triceps"))
    }
}
