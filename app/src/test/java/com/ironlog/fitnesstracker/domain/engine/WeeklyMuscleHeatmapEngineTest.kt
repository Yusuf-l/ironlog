package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.ExerciseMuscleCatalog
import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseSetEntity
import com.ironlog.fitnesstracker.data.local.entity.MuscleGroup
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
        noRecord: Boolean = false
    ): WorkoutExerciseWithSets {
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
            sets = if (noRecord) emptyList() else listOf(
                SetWithStages(
                    ExerciseSetEntity(id = id * 10, workoutExerciseId = id, setNumber = 1, weightKg = 50.0, reps = 10),
                    emptyList()
                )
            )
        )
    }

    @Test
    fun primaryAndSecondaryScoring_followsExactRedYellowNoneRules() {
        val mon = LocalDate.of(2026, 12, 21) // Monday
        val thu = LocalDate.of(2026, 12, 24) // Thursday (same Mon-Sun week)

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
                // Chest Press: Primary MID_CHEST, Secondary FRONT_DELTS, TRICEPS_LATERAL_MEDIAL
                makeWorkoutExercise(
                    1, 1, "Chest Press",
                    primary = listOf(TargetMuscle.MID_CHEST),
                    secondary = listOf(TargetMuscle.FRONT_DELTS, TargetMuscle.TRICEPS_LATERAL_MEDIAL)
                ),
                // Incline DB Press: Primary UPPER_CHEST, Secondary FRONT_DELTS, TRICEPS_LATERAL_MEDIAL
                makeWorkoutExercise(
                    2, 1, "Incline Dumbbell Press",
                    primary = listOf(TargetMuscle.UPPER_CHEST),
                    secondary = listOf(TargetMuscle.FRONT_DELTS, TargetMuscle.TRICEPS_LATERAL_MEDIAL)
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
                // 2nd Chest Press in same week -> MID_CHEST hits 2.0 (RED)
                makeWorkoutExercise(
                    3, 2, "Chest Press",
                    primary = listOf(TargetMuscle.MID_CHEST),
                    secondary = listOf(TargetMuscle.FRONT_DELTS)
                ),
                // Triceps Pushdown -> TRICEPS_LATERAL_MEDIAL gets 1.0 primary + 2x0.5 secondary = 2.0 (RED)
                makeWorkoutExercise(
                    4, 2, "Triceps Pushdown",
                    primary = listOf(TargetMuscle.TRICEPS_LATERAL_MEDIAL),
                    secondary = listOf(TargetMuscle.TRICEPS_LONG_HEAD)
                ),
                // No-record exercise -> must NOT count!
                makeWorkoutExercise(
                    5, 2, "Cable Pullover",
                    primary = listOf(TargetMuscle.LATS),
                    secondary = emptyList(),
                    noRecord = true
                )
            )
        )

        val summary = WeeklyMuscleHeatmapEngine.compute(
            completedWorkouts = listOf(w1, w2),
            referenceDate = thu,
            weekOffset = 0
        )

        // MID_CHEST: 2 primary = 2.0 -> RED
        assertEquals(2.0, summary.musclesByTarget[TargetMuscle.MID_CHEST]!!.primaryEquivalent, 0.001)
        assertEquals(MuscleHeatLevel.HIGH_RED, summary.musclesByTarget[TargetMuscle.MID_CHEST]!!.heatLevel)

        // UPPER_CHEST: 1 primary = 1.0 -> YELLOW
        assertEquals(1.0, summary.musclesByTarget[TargetMuscle.UPPER_CHEST]!!.primaryEquivalent, 0.001)
        assertEquals(MuscleHeatLevel.MODERATE_YELLOW, summary.musclesByTarget[TargetMuscle.UPPER_CHEST]!!.heatLevel)

        // FRONT_DELTS: 3 secondary = 1.5 -> YELLOW (2 secondary = 1 primary!)
        assertEquals(1.5, summary.musclesByTarget[TargetMuscle.FRONT_DELTS]!!.primaryEquivalent, 0.001)
        assertEquals(MuscleHeatLevel.MODERATE_YELLOW, summary.musclesByTarget[TargetMuscle.FRONT_DELTS]!!.heatLevel)

        // TRICEPS_LATERAL_MEDIAL: 1 primary + 2 secondary = 2.0 -> RED!
        assertEquals(2.0, summary.musclesByTarget[TargetMuscle.TRICEPS_LATERAL_MEDIAL]!!.primaryEquivalent, 0.001)
        assertEquals(MuscleHeatLevel.HIGH_RED, summary.musclesByTarget[TargetMuscle.TRICEPS_LATERAL_MEDIAL]!!.heatLevel)

        // TRICEPS_LONG_HEAD: only 1 secondary = 0.5 -> NONE (uncolored until 2nd secondary)
        assertEquals(0.5, summary.musclesByTarget[TargetMuscle.TRICEPS_LONG_HEAD]!!.primaryEquivalent, 0.001)
        assertEquals(MuscleHeatLevel.NONE, summary.musclesByTarget[TargetMuscle.TRICEPS_LONG_HEAD]!!.heatLevel)

        // LATS: no-record exercise excluded -> 0.0 NONE
        assertEquals(0.0, summary.musclesByTarget[TargetMuscle.LATS]!!.primaryEquivalent, 0.001)
        assertEquals(MuscleHeatLevel.NONE, summary.musclesByTarget[TargetMuscle.LATS]!!.heatLevel)
    }

    @Test
    fun cycleResetsEveryMonday_previousSundayDoesNotLeakIntoNewWeek() {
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
                makeWorkoutExercise(1, 1, "Chest Press", listOf(TargetMuscle.MID_CHEST), emptyList())
            )
        )

        // New Monday week (Dec 21 - Dec 27) should be completely reset
        val thisWeek = WeeklyMuscleHeatmapEngine.compute(
            completedWorkouts = listOf(sundayWorkout),
            referenceDate = monday,
            weekOffset = 0
        )
        assertEquals(0, thisWeek.workoutCountInWeek)
        assertEquals(MuscleHeatLevel.NONE, thisWeek.musclesByTarget[TargetMuscle.MID_CHEST]!!.heatLevel)

        // Previous week (Dec 14 - Dec 20) still contains Sunday Dec 20
        val lastWeek = WeeklyMuscleHeatmapEngine.compute(
            completedWorkouts = listOf(sundayWorkout),
            referenceDate = monday,
            weekOffset = -1
        )
        assertEquals(1, lastWeek.workoutCountInWeek)
        assertEquals(MuscleHeatLevel.MODERATE_YELLOW, lastWeek.musclesByTarget[TargetMuscle.MID_CHEST]!!.heatLevel)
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
