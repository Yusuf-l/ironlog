package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseSetEntity
import com.ironlog.fitnesstracker.data.local.entity.MuscleGroup
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordType
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.entity.WorkoutEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus
import com.ironlog.fitnesstracker.data.local.relation.SetWithStages
import com.ironlog.fitnesstracker.data.local.relation.WorkoutExerciseWithSets
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import com.ironlog.fitnesstracker.domain.model.DeltaDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PreviousPerformanceComparatorTest {

    @Test
    fun chestPressProgression_detectsRepImprovementsVolumeGainAndPrs() {
        val prevWe = WorkoutExerciseWithSets(
            workoutExercise = WorkoutExerciseEntity(
                id = 1,
                workoutId = 1,
                exerciseId = 10,
                exerciseNameSnapshot = "Chest Press",
                muscleGroupSnapshot = MuscleGroup.CHEST,
                equipmentSnapshot = EquipmentType.MACHINE,
                loadTypeSnapshot = ExerciseLoadType.STANDARD
            ),
            sets = listOf(
                SetWithStages(ExerciseSetEntity(1, 1, 1, weightKg = 110.0, reps = 10), emptyList()),
                SetWithStages(ExerciseSetEntity(2, 1, 2, weightKg = 120.0, reps = 8), emptyList()),
                SetWithStages(ExerciseSetEntity(3, 1, 3, weightKg = 130.0, reps = 6), emptyList())
            )
        )
        val currWe = WorkoutExerciseWithSets(
            workoutExercise = prevWe.workoutExercise.copy(id = 2, workoutId = 2),
            sets = listOf(
                SetWithStages(ExerciseSetEntity(4, 2, 1, weightKg = 110.0, reps = 11), emptyList()),
                SetWithStages(ExerciseSetEntity(5, 2, 2, weightKg = 120.0, reps = 9), emptyList()),
                SetWithStages(ExerciseSetEntity(6, 2, 3, weightKg = 130.0, reps = 7), emptyList())
            )
        )

        val prevWorkout = WorkoutWithExercises(
            workout = WorkoutEntity(
                id = 1,
                dateEpochDay = LocalDate.of(2026, 12, 20).toEpochDay(),
                startedAtMillis = 1000L,
                finishedAtMillis = 2000L,
                category = WorkoutCategory.PUSH,
                status = WorkoutStatus.COMPLETED
            ),
            exercises = listOf(prevWe)
        )
        val existingPrs = PersonalRecordEngine.computeAllPersonalRecords(listOf(prevWorkout))

        val comp = PreviousPerformanceComparator.compare(
            current = currWe,
            previous = prevWe,
            previousWorkoutDateEpochDay = prevWorkout.workout.dateEpochDay,
            existingRecords = existingPrs
        )

        assertTrue(comp.hasPreviousRecord)
        assertEquals(3, comp.setComparisons.size)
        assertTrue(comp.setComparisons.all { it.direction == DeltaDirection.IMPROVED })
        assertTrue(comp.setComparisons.all { it.repsDelta == 1 })
        // Prev vol = 1100 + 960 + 780 = 2840; Curr vol = 1210 + 1080 + 910 = 3200 (+360 kg)
        assertEquals(360.0, comp.volumeDeltaKg!!, 0.001)
        assertTrue(comp.achievedPrTypes.contains(PersonalRecordType.MAX_REPS))
        assertTrue(comp.achievedPrTypes.contains(PersonalRecordType.MAX_SET_VOLUME))
        assertTrue(comp.achievedPrTypes.contains(PersonalRecordType.ESTIMATED_1RM))
    }
}
