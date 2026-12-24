package com.ironlog.fitnesstracker.domain.model

import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordType
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory

enum class DeltaDirection {
    IMPROVED,
    MAINTAINED,
    DECREASED,
    NEW,
    INCOMPLETE
}

data class SetComparison(
    val setNumber: Int,
    val previousWeightKg: Double?,
    val previousReps: Int?,
    val previousSummary: String?,
    val currentWeightKg: Double?,
    val currentReps: Int?,
    val currentSummary: String,
    val weightDeltaKg: Double?,
    val repsDelta: Int?,
    val direction: DeltaDirection
)

data class ExerciseComparison(
    val exerciseName: String,
    val previousWorkoutDateEpochDay: Long?,
    val hasPreviousRecord: Boolean,
    val previousSetsFormatted: List<String>,
    val setComparisons: List<SetComparison>,
    val previousVolumeKg: Double?,
    val currentVolumeKg: Double?,
    val volumeDeltaKg: Double?,
    val volumeDeltaPercent: Double?,
    val previousTotalReps: Int?,
    val currentTotalReps: Int?,
    val repsDeltaTotal: Int?,
    val achievedPrTypes: List<PersonalRecordType>
)

data class CycleStatus(
    val cycleOrder: List<WorkoutCategory>,
    val lastCompletedCategory: WorkoutCategory?,
    val lastCompletedDateEpochDay: Long?,
    val currentPositionIndex: Int, // 0, 1, 2
    val nextRecommendedCategory: WorkoutCategory
)

data class AchievedPrAlert(
    val exerciseId: Long,
    val exerciseName: String,
    val recordType: PersonalRecordType,
    val newValue: Double,
    val previousValue: Double?,
    val detailText: String
)
