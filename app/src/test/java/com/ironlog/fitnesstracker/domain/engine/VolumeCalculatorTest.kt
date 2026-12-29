package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.entity.DropSetStageEntity
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseSetEntity
import com.ironlog.fitnesstracker.data.local.entity.MuscleGroup
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.WorkoutExerciseEntity
import com.ironlog.fitnesstracker.data.local.relation.SetWithStages
import com.ironlog.fitnesstracker.data.local.relation.WorkoutExerciseWithSets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumeCalculatorTest {

    @Test
    fun normalSetVolume_calculatesWeightTimesReps() {
        val set = SetWithStages(
            set = ExerciseSetEntity(id = 1, workoutExerciseId = 1, setNumber = 1, weightKg = 110.0, reps = 10),
            stages = emptyList()
        )
        val res = VolumeCalculator.calculateSetVolume(set, ExerciseLoadType.STANDARD)
        assertEquals(1100.0, res.weightedVolumeKg!!, 0.001)
    }

    @Test
    fun dropSet_calculatesEveryStageIndependently() {
        // Z-Bar Biceps Curl Set 3: 35 kg x 4 -> 25 kg x 5 = 140 + 125 = 265 kg
        val set = SetWithStages(
            set = ExerciseSetEntity(
                id = 1,
                workoutExerciseId = 1,
                setNumber = 3,
                setType = SetType.DROP_SET,
                weightKg = 35.0,
                reps = 4
            ),
            stages = listOf(
                DropSetStageEntity(id = 1, setId = 1, stageOrder = 1, weightKg = 35.0, reps = 4),
                DropSetStageEntity(id = 2, setId = 1, stageOrder = 2, weightKg = 25.0, reps = 5)
            )
        )
        val res = VolumeCalculator.calculateSetVolume(set, ExerciseLoadType.STANDARD)
        assertEquals(265.0, res.weightedVolumeKg!!, 0.001)
    }

    @Test
    fun incompleteDropStage_neverTreatedAsZeroAndMarksIncomplete() {
        // Rear Delt Fly: 40 kg x 20 -> 25 kg drop (reps = null)
        val set = SetWithStages(
            set = ExerciseSetEntity(
                id = 1,
                workoutExerciseId = 1,
                setNumber = 2,
                setType = SetType.DROP_SET,
                weightKg = 40.0,
                reps = 20
            ),
            stages = listOf(
                DropSetStageEntity(id = 1, setId = 1, stageOrder = 1, weightKg = 40.0, reps = 20),
                DropSetStageEntity(id = 2, setId = 1, stageOrder = 2, weightKg = 25.0, reps = null)
            )
        )
        val res = VolumeCalculator.calculateSetVolume(set, ExerciseLoadType.STANDARD)
        assertEquals(800.0, res.weightedVolumeKg!!, 0.001)
        assertTrue(res.hasIncompleteData)
    }

    @Test
    fun incompleteNormalSet_returnsNullNotZero() {
        // Cable Hammer Curl: ~45 kg, reps = null
        val set = SetWithStages(
            set = ExerciseSetEntity(
                id = 1,
                workoutExerciseId = 1,
                setNumber = 1,
                weightKg = 45.0,
                reps = null,
                isApproximate = true
            ),
            stages = emptyList()
        )
        val res = VolumeCalculator.calculateSetVolume(set, ExerciseLoadType.STANDARD)
        assertNull(res.weightedVolumeKg)
        assertTrue(res.hasIncompleteData)
    }

    @Test
    fun bodyweightExercise_distinguishesBodyweightFromAdditionalWeight() {
        val pureBw = SetWithStages(
            set = ExerciseSetEntity(id = 1, workoutExerciseId = 1, setNumber = 1, setType = SetType.BODYWEIGHT, reps = 12),
            stages = emptyList()
        )
        val pureRes = VolumeCalculator.calculateSetVolume(pureBw, ExerciseLoadType.BODYWEIGHT)
        assertNull(pureRes.weightedVolumeKg)
        assertEquals(12, pureRes.bodyweightReps)

        val weightedBw = SetWithStages(
            set = ExerciseSetEntity(
                id = 2,
                workoutExerciseId = 1,
                setNumber = 2,
                setType = SetType.BODYWEIGHT,
                additionalWeightKg = 10.0,
                reps = 8
            ),
            stages = emptyList()
        )
        val weightedRes = VolumeCalculator.calculateSetVolume(weightedBw, ExerciseLoadType.BODYWEIGHT)
        assertEquals(80.0, weightedRes.additionalWeightVolumeKg!!, 0.001)
        assertEquals(8, weightedRes.bodyweightReps)
    }

    @Test
    fun dumbbellVolumeMode_respectsSingleAsEnteredAndDoubleOptions() {
        val set = SetWithStages(
            set = ExerciseSetEntity(id = 1, workoutExerciseId = 1, setNumber = 1, weightKg = 17.5, reps = 10),
            stages = emptyList()
        )
        val asEntered = VolumeCalculator.calculateSetVolume(
            set,
            ExerciseLoadType.DUMBBELL_SINGLE,
            DumbbellVolumeMode.SINGLE_AS_ENTERED
        )
        assertEquals(175.0, asEntered.weightedVolumeKg!!, 0.001)

        val doubled = VolumeCalculator.calculateSetVolume(
            set,
            ExerciseLoadType.DUMBBELL_SINGLE,
            DumbbellVolumeMode.DOUBLE_PER_DUMBBELL
        )
        assertEquals(350.0, doubled.weightedVolumeKg!!, 0.001)
    }

    @Test
    fun exerciseWithNoPerformanceRecord_returnsNullVolume() {
        val we = WorkoutExerciseWithSets(
            workoutExercise = WorkoutExerciseEntity(
                id = 1,
                workoutId = 1,
                exerciseId = 1,
                exerciseNameSnapshot = "Cable Pullover",
                muscleGroupSnapshot = MuscleGroup.BACK,
                equipmentSnapshot = EquipmentType.CABLE,
                hasNoPerformanceRecord = true
            ),
            sets = emptyList()
        )
        assertNull(VolumeCalculator.calculateExerciseVolume(we))
        assertNull(VolumeCalculator.calculateExerciseTotalReps(we))
    }

    @Test
    fun bodyweightVolume_appliesOnlyToSuspendedBarAndDipDerivatives() {
        assertTrue(VolumeCalculator.countsBodyweightTowardVolume("Pull-ups"))
        assertTrue(VolumeCalculator.countsBodyweightTowardVolume("Dips"))
        assertTrue(VolumeCalculator.countsBodyweightTowardVolume("Muscle-up"))
        assertTrue(VolumeCalculator.countsBodyweightTowardVolume("Weighted Chin-ups"))
        assertTrue(VolumeCalculator.countsBodyweightTowardVolume("Ring Dips"))
        assertTrue(VolumeCalculator.countsBodyweightTowardVolume("Geniş Barfiks"))

        assertEquals(false, VolumeCalculator.countsBodyweightTowardVolume("Push-ups"))
        assertEquals(false, VolumeCalculator.countsBodyweightTowardVolume("Diamond Push-ups"))
        assertEquals(false, VolumeCalculator.countsBodyweightTowardVolume("45° Back Extension (Hyperextension)"))
        assertEquals(false, VolumeCalculator.countsBodyweightTowardVolume("Hanging Leg Raise"))
        assertEquals(false, VolumeCalculator.countsBodyweightTowardVolume("Ab Wheel Rollout"))
        assertEquals(false, VolumeCalculator.countsBodyweightTowardVolume("Decline Crunch"))
        assertEquals(false, VolumeCalculator.countsBodyweightTowardVolume("Incline Reverse Crunch"))
        assertEquals(false, VolumeCalculator.countsBodyweightTowardVolume("Dragon Flag"))
        assertEquals(false, VolumeCalculator.countsBodyweightTowardVolume("Hanging Knee Raise"))
        assertEquals(false, VolumeCalculator.countsBodyweightTowardVolume("Hanging Oblique Knee Raise"))
        assertEquals(false, VolumeCalculator.countsBodyweightTowardVolume("Hollow Body Hold"))
        assertEquals(false, VolumeCalculator.countsBodyweightTowardVolume("Bench Dips"))
        assertEquals(false, VolumeCalculator.countsBodyweightTowardVolume("Assisted Pull-ups"))

        val pureBwSet = SetWithStages(
            set = ExerciseSetEntity(id = 10, workoutExerciseId = 10, setNumber = 1, setType = SetType.BODYWEIGHT, reps = 10),
            stages = emptyList()
        )
        val weightedBwSet = SetWithStages(
            set = ExerciseSetEntity(
                id = 11,
                workoutExerciseId = 11,
                setNumber = 1,
                setType = SetType.BODYWEIGHT,
                additionalWeightKg = 10.0,
                reps = 12
            ),
            stages = emptyList()
        )

        val pullUps = WorkoutExerciseWithSets(
            workoutExercise = WorkoutExerciseEntity(
                id = 10,
                workoutId = 1,
                exerciseId = 1,
                exerciseNameSnapshot = "Pull-ups",
                muscleGroupSnapshot = MuscleGroup.BACK,
                equipmentSnapshot = EquipmentType.BODYWEIGHT,
                loadTypeSnapshot = ExerciseLoadType.BODYWEIGHT
            ),
            sets = listOf(pureBwSet)
        )
        assertEquals(790.0, VolumeCalculator.calculateExerciseVolume(pullUps, bodyweightKg = 79.0)!!, 0.001)

        val pushUps = pullUps.copy(
            workoutExercise = pullUps.workoutExercise.copy(exerciseNameSnapshot = "Push-ups")
        )
        assertNull(VolumeCalculator.calculateExerciseVolume(pushUps, bodyweightKg = 79.0))
        assertEquals("BW × 10 reps", VolumeCalculator.formatSetSummary(pureBwSet, ExerciseLoadType.BODYWEIGHT))

        val backExt = WorkoutExerciseWithSets(
            workoutExercise = WorkoutExerciseEntity(
                id = 11,
                workoutId = 1,
                exerciseId = 2,
                exerciseNameSnapshot = "45° Back Extension (Hyperextension)",
                muscleGroupSnapshot = MuscleGroup.BACK,
                equipmentSnapshot = EquipmentType.BODYWEIGHT,
                loadTypeSnapshot = ExerciseLoadType.BODYWEIGHT
            ),
            sets = listOf(weightedBwSet)
        )
        // Only the 10 kg plate counts toward volume, not the 79 kg bodyweight
        assertEquals(120.0, VolumeCalculator.calculateExerciseVolume(backExt, bodyweightKg = 79.0)!!, 0.001)
        assertEquals("BW + 10 kg × 12 reps", VolumeCalculator.formatSetSummary(weightedBwSet, ExerciseLoadType.BODYWEIGHT))
    }
}
