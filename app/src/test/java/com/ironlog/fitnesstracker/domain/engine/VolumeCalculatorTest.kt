package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.ExerciseMuscleCatalog
import com.ironlog.fitnesstracker.data.local.entity.DropSetStageEntity
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseSetEntity
import com.ironlog.fitnesstracker.data.local.entity.MuscleGroup
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.data.local.entity.WorkoutExerciseEntity
import com.ironlog.fitnesstracker.data.local.relation.SetWithStages
import com.ironlog.fitnesstracker.data.local.relation.WorkoutExerciseWithSets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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

    @Test
    fun chestCatalog_includesLowerChestSecondariesAndSmithMachineDeclinePress() {
        val chestPress = ExerciseMuscleCatalog.findSpec("Chest Press")
        val benchPress = ExerciseMuscleCatalog.findSpec("Barbell Bench Press")
        val smithDecline = ExerciseMuscleCatalog.findSpec("Smith Machine Decline Press")

        assertNotNull(chestPress)
        assertTrue(TargetMuscle.LOWER_CHEST in chestPress!!.secondaryMuscles)

        assertNotNull(benchPress)
        assertTrue(TargetMuscle.LOWER_CHEST in benchPress!!.secondaryMuscles)

        assertNotNull(smithDecline)
        assertEquals(EquipmentType.SMITH_MACHINE, smithDecline!!.equipment)
        assertEquals(listOf(TargetMuscle.LOWER_CHEST, TargetMuscle.MID_CHEST), smithDecline.primaryMuscles)
        assertEquals(
            listOf(TargetMuscle.FRONT_DELTS, TargetMuscle.TRICEPS_LATERAL_MEDIAL),
            smithDecline.secondaryMuscles
        )
    }

    @Test
    fun timedHoldExercises_formatSecondsInSummaries() {
        assertTrue(VolumeCalculator.isTimedHoldExercise("Hollow Body Hold"))
        assertTrue(VolumeCalculator.isTimedHoldExercise("Side Plank"))
        assertFalse(VolumeCalculator.isTimedHoldExercise("Pull-ups"))
        assertFalse(VolumeCalculator.isTimedHoldExercise("Decline Crunch"))

        val pureHold = SetWithStages(
            set = ExerciseSetEntity(id = 20, workoutExerciseId = 20, setNumber = 1, setType = SetType.BODYWEIGHT, reps = 35),
            stages = emptyList()
        )
        assertEquals("BW × 35s", VolumeCalculator.formatSetSummary(pureHold, ExerciseLoadType.BODYWEIGHT, isTimed = true))

        val weightedHold = SetWithStages(
            set = ExerciseSetEntity(
                id = 21,
                workoutExerciseId = 20,
                setNumber = 2,
                setType = SetType.BODYWEIGHT,
                additionalWeightKg = 10.0,
                reps = 30
            ),
            stages = emptyList()
        )
        assertEquals("BW + 10 kg × 30s", VolumeCalculator.formatSetSummary(weightedHold, ExerciseLoadType.BODYWEIGHT, isTimed = true))
    }

    @Test
    fun bodyweightDropSet_formatsAndCalculatesVolumePrsAnd1RmAcrossStages() {
        // BW + 10 kg x 8 -> BW x 6
        val bwDrop = SetWithStages(
            set = ExerciseSetEntity(
                id = 30,
                workoutExerciseId = 30,
                setNumber = 1,
                setType = SetType.DROP_SET,
                weightKg = null,
                additionalWeightKg = 10.0,
                reps = 8
            ),
            stages = listOf(
                DropSetStageEntity(id = 1, setId = 30, stageOrder = 1, weightKg = 10.0, reps = 8),
                DropSetStageEntity(id = 2, setId = 30, stageOrder = 2, weightKg = 0.0, reps = 6)
            )
        )

        assertEquals("BW + 10 kg × 8 → BW × 6", VolumeCalculator.formatSetSummary(bwDrop, ExerciseLoadType.BODYWEIGHT))
        assertEquals("BW + 10 kg × 8s → BW × 6s", VolumeCalculator.formatSetSummary(bwDrop, ExerciseLoadType.BODYWEIGHT, isTimed = true))

        // Pull-ups (full BW counted): (79 + 10)*8 + 79*6 = 712 + 474 = 1186 kg
        val pullUpsWe = WorkoutExerciseWithSets(
            workoutExercise = WorkoutExerciseEntity(
                id = 30,
                workoutId = 1,
                exerciseId = 1,
                exerciseNameSnapshot = "Pull-ups",
                muscleGroupSnapshot = MuscleGroup.BACK,
                equipmentSnapshot = EquipmentType.BODYWEIGHT,
                loadTypeSnapshot = ExerciseLoadType.BODYWEIGHT
            ),
            sets = listOf(bwDrop)
        )
        assertEquals(1186.0, VolumeCalculator.calculateExerciseVolume(pullUpsWe, bodyweightKg = 79.0)!!, 0.001)

        // Decline Crunch (BW NOT added): only extra 10*8 = 80 kg; 0 kg pure BW stage is NOT incomplete
        val crunchRes = VolumeCalculator.calculateSetVolume(
            setWithStages = bwDrop,
            loadType = ExerciseLoadType.BODYWEIGHT,
            bodyweightKg = 79.0,
            includeBodyweightInVolume = false
        )
        assertEquals(80.0, crunchRes.weightedVolumeKg!!, 0.001)
        assertEquals(14, crunchRes.bodyweightReps)
        assertFalse(crunchRes.hasIncompleteData)

        // extractMaxWeight, extractPrimaryWeight, calculateBestSet1Rm read from stages
        assertEquals(10.0, PreviousPerformanceComparator.extractMaxWeight(bwDrop, ExerciseLoadType.BODYWEIGHT)!!, 0.001)
        assertEquals(10.0, PreviousPerformanceComparator.extractPrimaryWeight(bwDrop, ExerciseLoadType.BODYWEIGHT)!!, 0.001)
        assertEquals(10.0 * (1.0 + 8.0 / 30.0), OneRmCalculator.calculateBestSet1Rm(bwDrop, ExerciseLoadType.BODYWEIGHT)!!, 0.001)
    }

    @Test
    fun machineChestFlyAndCableChestFly_bothExistWithDistinctMusclesAndEquipment() {
        val machineFly = ExerciseMuscleCatalog.findSpec("Machine Chest Fly (Pec Deck)")
        val cableFly = ExerciseMuscleCatalog.findSpec("Cable Chest Fly")

        assertNotNull(machineFly)
        assertEquals(EquipmentType.MACHINE, machineFly!!.equipment)
        assertEquals(listOf(TargetMuscle.MID_CHEST), machineFly.primaryMuscles)
        assertTrue(TargetMuscle.LOWER_CHEST in machineFly.secondaryMuscles)

        assertNotNull(cableFly)
        assertEquals(EquipmentType.CABLE, cableFly!!.equipment)
        assertEquals(listOf(TargetMuscle.MID_CHEST, TargetMuscle.LOWER_CHEST), cableFly.primaryMuscles)
    }

    @Test
    fun cardioExercises_detectTypeFormatMetricsAndSkipStrengthCycle() {
        assertEquals(CardioExerciseType.INDOOR_RUNNING, VolumeCalculator.detectCardioType("Indoor Running"))
        assertEquals(CardioExerciseType.OUTDOOR_RUNNING, VolumeCalculator.detectCardioType("Outdoor Running"))
        assertEquals(CardioExerciseType.JUMP_ROPE, VolumeCalculator.detectCardioType("Jump Rope"))

        val indoor = SetWithStages(
            set = ExerciseSetEntity(
                id = 40,
                workoutExerciseId = 40,
                setNumber = 1,
                durationSeconds = 20 * 60,
                speedKmh = 10.5,
                inclinePercent = 6.0
            ),
            stages = emptyList()
        )
        assertEquals(
            "20 min · 10.5 km/h · 6% incl",
            VolumeCalculator.formatSetSummary(indoor, ExerciseLoadType.STANDARD, cardioType = CardioExerciseType.INDOOR_RUNNING)
        )
        assertNull(VolumeCalculator.calculateSetVolume(indoor, ExerciseLoadType.STANDARD).weightedVolumeKg)

        val outdoor = SetWithStages(
            set = ExerciseSetEntity(
                id = 41,
                workoutExerciseId = 41,
                setNumber = 1,
                durationSeconds = 30 * 60,
                speedKmh = 9.5,
                distanceKm = 4.75
            ),
            stages = emptyList()
        )
        assertEquals(
            "30 min · 9.5 km/h · 4.75 km",
            VolumeCalculator.formatSetSummary(outdoor, ExerciseLoadType.BODYWEIGHT, cardioType = CardioExerciseType.OUTDOOR_RUNNING)
        )

        val jumpRope = SetWithStages(
            set = ExerciseSetEntity(
                id = 42,
                workoutExerciseId = 42,
                setNumber = 1,
                setType = SetType.BODYWEIGHT,
                reps = 120,
                durationSeconds = 60
            ),
            stages = emptyList()
        )
        assertEquals(
            "120 reps · 1 min",
            VolumeCalculator.formatSetSummary(jumpRope, ExerciseLoadType.BODYWEIGHT, cardioType = CardioExerciseType.JUMP_ROPE)
        )

        // Cardio sessions do NOT break Push -> Pull -> Leg & Abs rotation
        val pushW = com.ironlog.fitnesstracker.data.local.entity.WorkoutEntity(
            id = 1,
            dateEpochDay = 20000,
            startedAtMillis = 1000,
            finishedAtMillis = 2000,
            category = com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory.PUSH,
            status = com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus.COMPLETED
        )
        val cardioW = pushW.copy(
            id = 2,
            dateEpochDay = 20001,
            category = com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory.CARDIO
        )
        val resolved = WorkoutCycleResolver.resolve(listOf(pushW, cardioW))
        assertEquals(com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory.PULL, resolved.nextRecommendedCategory)
    }

    @Test
    fun cardioUnits_convertSpeedAndDistanceCleanlyBetweenMetricAndImperial() {
        val speedKmh = 16.09344 // exact 10 mph
        val distKm = 1.609344 // exact 1 mi = 1609.344 m
        val set = SetWithStages(
            set = ExerciseSetEntity(
                id = 50,
                workoutExerciseId = 50,
                setNumber = 1,
                durationSeconds = 30 * 60,
                speedKmh = speedKmh,
                distanceKm = distKm
            ),
            stages = emptyList()
        )
        assertEquals(
            "30 min · 10 mph · 1 mi",
            VolumeCalculator.formatSetSummary(
                set,
                ExerciseLoadType.BODYWEIGHT,
                cardioType = CardioExerciseType.OUTDOOR_RUNNING,
                speedUnit = com.ironlog.fitnesstracker.data.local.entity.CardioSpeedUnit.MPH,
                distanceUnit = com.ironlog.fitnesstracker.data.local.entity.CardioDistanceUnit.MI
            )
        )
        val msSet = SetWithStages(
            set = ExerciseSetEntity(
                id = 51,
                workoutExerciseId = 51,
                setNumber = 1,
                durationSeconds = 10 * 60,
                speedKmh = 10.8, // exact 3 m/s
                distanceKm = 1.8 // exact 1800 m
            ),
            stages = emptyList()
        )
        assertEquals(
            "10 min · 3 m/s · 1800 m",
            VolumeCalculator.formatSetSummary(
                msSet,
                ExerciseLoadType.BODYWEIGHT,
                cardioType = CardioExerciseType.OUTDOOR_RUNNING,
                speedUnit = com.ironlog.fitnesstracker.data.local.entity.CardioSpeedUnit.MS,
                distanceUnit = com.ironlog.fitnesstracker.data.local.entity.CardioDistanceUnit.M
            )
        )
    }
}
