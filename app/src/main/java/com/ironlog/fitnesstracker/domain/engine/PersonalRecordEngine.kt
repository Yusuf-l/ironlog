package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordEntity
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordType
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import com.ironlog.fitnesstracker.domain.model.AchievedPrAlert

object PersonalRecordEngine {

    /**
     * Deterministically recomputes all Personal Records across completed workouts.
     * Guarantees historical edits/deletions never leave stale PRs.
     */
    fun computeAllPersonalRecords(
        workouts: List<WorkoutWithExercises>,
        dumbbellVolumeMode: DumbbellVolumeMode = DumbbellVolumeMode.SINGLE_AS_ENTERED,
        bodyweightKg: Double? = null
    ): List<PersonalRecordEntity> {
        val bestByKey = LinkedHashMap<Pair<Long, PersonalRecordType>, PersonalRecordEntity>()

        val chronologicalWorkouts = workouts
            .filter { it.workout.status == WorkoutStatus.COMPLETED }
            .sortedWith(
                compareBy<WorkoutWithExercises> { it.workout.dateEpochDay }
                    .thenBy { it.workout.startedAtMillis }
            )

        for (workoutWithExercises in chronologicalWorkouts) {
            val workout = workoutWithExercises.workout
            for (we in workoutWithExercises.orderedExercises) {
                val exerciseId = we.workoutExercise.exerciseId ?: continue
                if (we.workoutExercise.hasNoPerformanceRecord) continue
                val loadType = we.workoutExercise.loadTypeSnapshot
                val exerciseName = we.workoutExercise.exerciseNameSnapshot

                for (setWithStages in we.orderedSets) {
                    val set = setWithStages.set
                    if (!set.isCompleted || set.setType == SetType.WARMUP) continue

                    // 1. Max Weight
                    val maxWeight = PreviousPerformanceComparator.extractMaxWeight(setWithStages, loadType)
                    if (maxWeight != null && maxWeight > 0.0) {
                        val repsAtWeight = if (set.setType == SetType.DROP_SET) {
                            setWithStages.orderedStages.firstOrNull { it.weightKg == maxWeight }?.reps
                        } else {
                            set.reps
                        }
                        considerRecord(
                            bestByKey,
                            PersonalRecordEntity(
                                exerciseId = exerciseId,
                                exerciseNameSnapshot = exerciseName,
                                recordType = PersonalRecordType.MAX_WEIGHT,
                                value = maxWeight,
                                weightKg = maxWeight,
                                reps = repsAtWeight,
                                workoutId = workout.id,
                                setId = set.id,
                                achievedDateEpochDay = workout.dateEpochDay,
                                achievedAtMillis = workout.finishedAtMillis ?: workout.startedAtMillis
                            )
                        )
                    }

                    // 2. Max Reps
                    val maxReps = PreviousPerformanceComparator.extractMaxReps(setWithStages)
                    if (maxReps != null && maxReps > 0) {
                        val weightAtReps = if (set.setType == SetType.DROP_SET) {
                            setWithStages.orderedStages.firstOrNull { it.reps == maxReps }?.weightKg
                        } else {
                            set.weightKg ?: set.additionalWeightKg
                        }
                        considerRecord(
                            bestByKey,
                            PersonalRecordEntity(
                                exerciseId = exerciseId,
                                exerciseNameSnapshot = exerciseName,
                                recordType = PersonalRecordType.MAX_REPS,
                                value = maxReps.toDouble(),
                                weightKg = weightAtReps,
                                reps = maxReps,
                                workoutId = workout.id,
                                setId = set.id,
                                achievedDateEpochDay = workout.dateEpochDay,
                                achievedAtMillis = workout.finishedAtMillis ?: workout.startedAtMillis
                            )
                        )
                    }

                    // 3. Max Set Volume
                    val setVolume = VolumeCalculator.calculateSetVolume(
                        setWithStages = setWithStages,
                        loadType = loadType,
                        dumbbellVolumeMode = dumbbellVolumeMode,
                        bodyweightKg = bodyweightKg,
                        includeBodyweightInVolume = VolumeCalculator.countsBodyweightTowardVolume(exerciseName)
                    ).weightedVolumeKg
                    if (setVolume != null && setVolume > 0.0) {
                        considerRecord(
                            bestByKey,
                            PersonalRecordEntity(
                                exerciseId = exerciseId,
                                exerciseNameSnapshot = exerciseName,
                                recordType = PersonalRecordType.MAX_SET_VOLUME,
                                value = setVolume,
                                weightKg = set.weightKg,
                                reps = set.reps,
                                workoutId = workout.id,
                                setId = set.id,
                                achievedDateEpochDay = workout.dateEpochDay,
                                achievedAtMillis = workout.finishedAtMillis ?: workout.startedAtMillis
                            )
                        )
                    }

                    // 4. Estimated 1RM
                    val est1Rm = OneRmCalculator.calculateBestSet1Rm(setWithStages, loadType)
                    if (est1Rm != null && est1Rm > 0.0) {
                        considerRecord(
                            bestByKey,
                            PersonalRecordEntity(
                                exerciseId = exerciseId,
                                exerciseNameSnapshot = exerciseName,
                                recordType = PersonalRecordType.ESTIMATED_1RM,
                                value = est1Rm,
                                weightKg = set.weightKg,
                                reps = set.reps,
                                workoutId = workout.id,
                                setId = set.id,
                                achievedDateEpochDay = workout.dateEpochDay,
                                achievedAtMillis = workout.finishedAtMillis ?: workout.startedAtMillis
                            )
                        )
                    }
                }
            }
        }

        return bestByKey.values.toList()
    }

    /**
     * Compares personal records before and after finishing a workout to generate PR alerts.
     */
    fun diffNewPersonalRecords(
        previousRecords: List<PersonalRecordEntity>,
        updatedRecords: List<PersonalRecordEntity>,
        targetWorkoutId: Long
    ): List<AchievedPrAlert> {
        val prevMap = previousRecords.associateBy { it.exerciseId to it.recordType }
        val alerts = mutableListOf<AchievedPrAlert>()

        for (updated in updatedRecords) {
            if (updated.workoutId != targetWorkoutId) continue
            val prev = prevMap[updated.exerciseId to updated.recordType]
            if (prev == null || updated.value > prev.value + 1e-6) {
                val isTimed = VolumeCalculator.isTimedHoldExercise(updated.exerciseNameSnapshot)
                val unit = when (updated.recordType) {
                    PersonalRecordType.MAX_WEIGHT -> "${VolumeCalculator.formatWeight(updated.value)} kg"
                    PersonalRecordType.MAX_REPS ->
                        if (isTimed) "${updated.value.toInt()}s" else "${updated.value.toInt()} reps"
                    PersonalRecordType.MAX_SET_VOLUME -> "${VolumeCalculator.formatWeight(updated.value)} kg vol"
                    PersonalRecordType.ESTIMATED_1RM -> "${VolumeCalculator.formatWeight(updated.value)} kg 1RM"
                }
                alerts.add(
                    AchievedPrAlert(
                        exerciseId = updated.exerciseId,
                        exerciseName = updated.exerciseNameSnapshot,
                        recordType = updated.recordType,
                        newValue = updated.value,
                        previousValue = prev?.value,
                        detailText = unit
                    )
                )
            }
        }
        return alerts
    }

    private fun considerRecord(
        map: MutableMap<Pair<Long, PersonalRecordType>, PersonalRecordEntity>,
        candidate: PersonalRecordEntity
    ) {
        val key = candidate.exerciseId to candidate.recordType
        val existing = map[key]
        if (existing == null || candidate.value > existing.value + 1e-6) {
            map[key] = candidate
        }
    }
}
