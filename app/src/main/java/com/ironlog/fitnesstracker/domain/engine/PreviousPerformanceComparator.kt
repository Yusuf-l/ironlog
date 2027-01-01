package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordEntity
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordType
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.relation.SetWithStages
import com.ironlog.fitnesstracker.data.local.relation.WorkoutExerciseWithSets
import com.ironlog.fitnesstracker.domain.model.DeltaDirection
import com.ironlog.fitnesstracker.domain.model.ExerciseComparison
import com.ironlog.fitnesstracker.domain.model.SetComparison

object PreviousPerformanceComparator {

    fun compare(
        current: WorkoutExerciseWithSets,
        previous: WorkoutExerciseWithSets?,
        previousWorkoutDateEpochDay: Long?,
        existingRecords: List<PersonalRecordEntity>,
        dumbbellVolumeMode: DumbbellVolumeMode = DumbbellVolumeMode.SINGLE_AS_ENTERED,
        bodyweightKg: Double? = null
    ): ExerciseComparison {
        val loadType = current.workoutExercise.loadTypeSnapshot
        val prevLoadType = previous?.workoutExercise?.loadTypeSnapshot ?: loadType
        val isTimed = VolumeCalculator.isTimedHoldExercise(current.workoutExercise.exerciseNameSnapshot)
        val cardioType = VolumeCalculator.detectCardioType(current.workoutExercise.exerciseNameSnapshot)

        val prevSets = previous?.orderedSets?.filter { it.set.setType != SetType.WARMUP }.orEmpty()
        val currSets = current.orderedSets.filter { it.set.setType != SetType.WARMUP }

        val previousFormatted = if (previous == null) {
            emptyList()
        } else if (previous.workoutExercise.hasNoPerformanceRecord || prevSets.isEmpty()) {
            listOf("No performance record (${previous.workoutExercise.notes.ifBlank { "notes only" }})")
        } else {
            prevSets.map { VolumeCalculator.formatSetSummary(it, prevLoadType, isTimed, cardioType) }
        }

        val setComparisons = currSets.mapIndexed { index, currSet ->
            val prevSet = prevSets.getOrNull(index)
            compareSetPair(
                setNumber = currSet.set.setNumber,
                currentSet = currSet,
                previousSet = prevSet,
                loadType = loadType,
                prevLoadType = prevLoadType,
                isTimed = isTimed,
                cardioType = cardioType
            )
        }

        val prevVol = previous?.let { VolumeCalculator.calculateExerciseVolume(it, dumbbellVolumeMode, bodyweightKg) }
        val currVol = VolumeCalculator.calculateExerciseVolume(current, dumbbellVolumeMode, bodyweightKg)
        val volDelta = if (prevVol != null && currVol != null) currVol - prevVol else null
        val volPct = if (prevVol != null && prevVol > 0.0 && volDelta != null) {
            (volDelta / prevVol) * 100.0
        } else null

        val prevReps = previous?.let { VolumeCalculator.calculateExerciseTotalReps(it) }
        val currReps = VolumeCalculator.calculateExerciseTotalReps(current)
        val repsDelta = if (prevReps != null && currReps != null) currReps - prevReps else null

        val achievedPrTypes = detectLivePrs(current, existingRecords, dumbbellVolumeMode, bodyweightKg)

        return ExerciseComparison(
            exerciseName = current.workoutExercise.exerciseNameSnapshot,
            previousWorkoutDateEpochDay = previousWorkoutDateEpochDay,
            hasPreviousRecord = previous != null,
            previousSetsFormatted = previousFormatted,
            setComparisons = setComparisons,
            previousVolumeKg = prevVol,
            currentVolumeKg = currVol,
            volumeDeltaKg = volDelta,
            volumeDeltaPercent = volPct,
            previousTotalReps = prevReps,
            currentTotalReps = currReps,
            repsDeltaTotal = repsDelta,
            achievedPrTypes = achievedPrTypes
        )
    }

    internal fun extractPrimaryWeight(set: SetWithStages, loadType: ExerciseLoadType): Double? {
        if (set.set.setType == SetType.DROP_SET && set.stages.isNotEmpty()) {
            return set.orderedStages.firstOrNull()?.weightKg
        }
        if (loadType == ExerciseLoadType.BODYWEIGHT || set.set.setType == SetType.BODYWEIGHT) {
            return set.set.additionalWeightKg
        }
        return set.set.weightKg
    }

    private fun extractPrimaryReps(set: SetWithStages): Int? {
        return if (set.set.setType == SetType.DROP_SET && set.stages.isNotEmpty()) {
            set.orderedStages.firstOrNull()?.reps
        } else {
            set.set.reps
        }
    }

    private fun compareSetPair(
        setNumber: Int,
        currentSet: SetWithStages,
        previousSet: SetWithStages?,
        loadType: ExerciseLoadType,
        prevLoadType: ExerciseLoadType,
        isTimed: Boolean = false,
        cardioType: CardioExerciseType = CardioExerciseType.NONE
    ): SetComparison {
        val currW = extractPrimaryWeight(currentSet, loadType)
        val currR = extractPrimaryReps(currentSet)
        val prevW = previousSet?.let { extractPrimaryWeight(it, prevLoadType) }
        val prevR = previousSet?.let { extractPrimaryReps(it) }

        val wDelta = if (currW != null && prevW != null) currW - prevW else null
        val rDelta = if (currR != null && prevR != null) currR - prevR else null

        val direction = when {
            previousSet == null -> DeltaDirection.NEW
            currR == null && currW == null -> DeltaDirection.INCOMPLETE
            loadType == ExerciseLoadType.BODYWEIGHT -> when {
                wDelta != null && wDelta > 0.0 -> DeltaDirection.IMPROVED
                rDelta != null && rDelta > 0 -> DeltaDirection.IMPROVED
                wDelta != null && wDelta < 0.0 -> DeltaDirection.DECREASED
                rDelta != null && rDelta < 0 -> DeltaDirection.DECREASED
                rDelta == 0 -> DeltaDirection.MAINTAINED
                else -> DeltaDirection.INCOMPLETE
            }
            wDelta != null && rDelta != null -> when {
                wDelta > 0.0 || (wDelta == 0.0 && rDelta > 0) -> DeltaDirection.IMPROVED
                wDelta == 0.0 && rDelta == 0 -> DeltaDirection.MAINTAINED
                else -> DeltaDirection.DECREASED
            }
            wDelta != null -> when {
                wDelta > 0.0 -> DeltaDirection.IMPROVED
                wDelta == 0.0 -> DeltaDirection.MAINTAINED
                else -> DeltaDirection.DECREASED
            }
            else -> DeltaDirection.INCOMPLETE
        }

        return SetComparison(
            setNumber = setNumber,
            previousWeightKg = prevW,
            previousReps = prevR,
            previousSummary = previousSet?.let { VolumeCalculator.formatSetSummary(it, prevLoadType, isTimed, cardioType) },
            currentWeightKg = currW,
            currentReps = currR,
            currentSummary = VolumeCalculator.formatSetSummary(currentSet, loadType, isTimed, cardioType),
            weightDeltaKg = wDelta,
            repsDelta = rDelta,
            direction = direction
        )
    }

    private fun detectLivePrs(
        current: WorkoutExerciseWithSets,
        existingRecords: List<PersonalRecordEntity>,
        dumbbellVolumeMode: DumbbellVolumeMode,
        bodyweightKg: Double?
    ): List<PersonalRecordType> {
        if (current.workoutExercise.hasNoPerformanceRecord || current.sets.isEmpty()) return emptyList()
        val loadType = current.workoutExercise.loadTypeSnapshot
        val byType = existingRecords.associateBy { it.recordType }
        val result = mutableSetOf<PersonalRecordType>()

        for (setWithStages in current.orderedSets) {
            if (!setWithStages.set.isCompleted || setWithStages.set.setType == SetType.WARMUP) continue

            val bestWeight = extractMaxWeight(setWithStages, loadType)
            val prevMaxWeight = byType[PersonalRecordType.MAX_WEIGHT]?.value
            if (bestWeight != null && prevMaxWeight != null && bestWeight > prevMaxWeight) {
                result.add(PersonalRecordType.MAX_WEIGHT)
            }

            val bestReps = extractMaxReps(setWithStages)
            val prevMaxReps = byType[PersonalRecordType.MAX_REPS]?.value
            if (bestReps != null && prevMaxReps != null && bestReps.toDouble() > prevMaxReps) {
                result.add(PersonalRecordType.MAX_REPS)
            }

            val setVol = VolumeCalculator.calculateSetVolume(
                setWithStages = setWithStages,
                loadType = loadType,
                dumbbellVolumeMode = dumbbellVolumeMode,
                bodyweightKg = bodyweightKg,
                includeBodyweightInVolume = VolumeCalculator.countsBodyweightTowardVolume(
                    current.workoutExercise.exerciseNameSnapshot
                )
            ).weightedVolumeKg
            val prevMaxVol = byType[PersonalRecordType.MAX_SET_VOLUME]?.value
            if (setVol != null && prevMaxVol != null && setVol > prevMaxVol) {
                result.add(PersonalRecordType.MAX_SET_VOLUME)
            }

            val est1Rm = OneRmCalculator.calculateBestSet1Rm(setWithStages, loadType)
            val prev1Rm = byType[PersonalRecordType.ESTIMATED_1RM]?.value
            if (est1Rm != null && prev1Rm != null && est1Rm > prev1Rm) {
                result.add(PersonalRecordType.ESTIMATED_1RM)
            }
        }
        return result.toList()
    }

    internal fun extractMaxWeight(setWithStages: SetWithStages, loadType: ExerciseLoadType): Double? {
        val set = setWithStages.set
        if (set.setType == SetType.DROP_SET && setWithStages.stages.isNotEmpty()) {
            return setWithStages.orderedStages.mapNotNull { it.weightKg?.takeIf { w -> w > 0.0 } }.maxOrNull()
        }
        if (loadType == ExerciseLoadType.BODYWEIGHT || set.setType == SetType.BODYWEIGHT) {
            return set.additionalWeightKg?.takeIf { it > 0.0 }
        }
        // For approximate entries without reps (e.g. Cable Hammer Curl ~45 kg), do not crown as PR
        if (set.isApproximate && set.reps == null) return null
        return set.weightKg?.takeIf { it > 0.0 }
    }

    internal fun extractMaxReps(setWithStages: SetWithStages): Int? {
        val set = setWithStages.set
        if (set.setType == SetType.DROP_SET && setWithStages.stages.isNotEmpty()) {
            return setWithStages.orderedStages.mapNotNull { it.reps?.takeIf { r -> r > 0 } }.maxOrNull()
        }
        return set.reps?.takeIf { it > 0 }
    }
}
