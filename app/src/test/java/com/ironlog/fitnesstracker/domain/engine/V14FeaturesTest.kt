package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.Converters
import com.ironlog.fitnesstracker.data.local.ExerciseMuscleCatalog
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseSetEntity
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.relation.SetWithStages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V14FeaturesTest {

    @Test
    fun catalogIncludesBicepsCurlMachineAndCableBicepsCurl() {
        val machine = ExerciseMuscleCatalog.findSpec("Biceps Curl Machine")
        assertNotNull(machine)
        assertEquals(EquipmentType.MACHINE, machine!!.equipment)
        assertEquals(WorkoutCategory.PULL, machine.category)
        assertTrue(TargetMuscle.BICEPS in machine.primaryMuscles)

        val cable = ExerciseMuscleCatalog.findSpec("Cable Biceps Curl")
        assertNotNull(cable)
        assertEquals(EquipmentType.CABLE, cable!!.equipment)
        assertEquals(WorkoutCategory.PULL, cable.category)
        assertTrue(TargetMuscle.BICEPS in cable.primaryMuscles)
    }

    @Test
    fun unilateralLoadTypeFormatsPerSideAndAlwaysDoublesTotalVolume() {
        val set = SetWithStages(
            set = ExerciseSetEntity(
                id = 1,
                workoutExerciseId = 1,
                setNumber = 1,
                setType = SetType.NORMAL,
                weightKg = 25.0,
                reps = 12,
                isCompleted = true
            ),
            stages = emptyList()
        )
        assertEquals("25 kg/side × 12", VolumeCalculator.formatSetSummary(set, ExerciseLoadType.UNILATERAL))
        // Unilateral L/R ALWAYS doubles volume (Left + Right = 25 * 12 * 2 = 600 kg)
        assertEquals(
            600.0,
            VolumeCalculator.calculateSetVolume(set, ExerciseLoadType.UNILATERAL, DumbbellVolumeMode.SINGLE_AS_ENTERED).weightedVolumeKg!!,
            0.001
        )
        assertEquals(
            600.0,
            VolumeCalculator.calculateSetVolume(set, ExerciseLoadType.UNILATERAL, DumbbellVolumeMode.DOUBLE_PER_DUMBBELL).weightedVolumeKg!!,
            0.001
        )
        // Dumbbell Single remains strictly controlled by DumbbellVolumeMode
        assertEquals(
            300.0,
            VolumeCalculator.calculateSetVolume(set, ExerciseLoadType.DUMBBELL_SINGLE, DumbbellVolumeMode.SINGLE_AS_ENTERED).weightedVolumeKg!!,
            0.001
        )
        assertEquals(
            600.0,
            VolumeCalculator.calculateSetVolume(set, ExerciseLoadType.DUMBBELL_SINGLE, DumbbellVolumeMode.DOUBLE_PER_DUMBBELL).weightedVolumeKg!!,
            0.001
        )
    }

    @Test
    fun convertersRoundTripLongListForWorkoutPlans() {
        val conv = Converters()
        val ids = listOf(1L, 14L, 27L)
        assertEquals(ids, conv.toLongList(conv.fromLongList(ids)))
        assertTrue(conv.toLongList("").isEmpty())
    }

    @Test
    fun bodyweightSettingCalculatesVolumeWhilePreservingBwDisplay() {
        val pureBw = SetWithStages(
            set = ExerciseSetEntity(
                id = 10,
                workoutExerciseId = 2,
                setNumber = 1,
                setType = SetType.BODYWEIGHT,
                weightKg = null,
                additionalWeightKg = null,
                reps = 12,
                isCompleted = true
            ),
            stages = emptyList()
        )
        assertEquals("BW × 12 reps", VolumeCalculator.formatSetSummary(pureBw, ExerciseLoadType.BODYWEIGHT))
        assertEquals(
            948.0,
            VolumeCalculator.calculateSetVolume(pureBw, ExerciseLoadType.BODYWEIGHT, DumbbellVolumeMode.SINGLE_AS_ENTERED, 79.0).weightedVolumeKg!!,
            0.001
        )

        val weightedBw = SetWithStages(
            set = pureBw.set.copy(additionalWeightKg = 10.0, reps = 10),
            stages = emptyList()
        )
        assertEquals("BW + 10 kg × 10 reps", VolumeCalculator.formatSetSummary(weightedBw, ExerciseLoadType.BODYWEIGHT))
        assertEquals(
            890.0,
            VolumeCalculator.calculateSetVolume(weightedBw, ExerciseLoadType.BODYWEIGHT, DumbbellVolumeMode.SINGLE_AS_ENTERED, 79.0).weightedVolumeKg!!,
            0.001
        )
    }
}
