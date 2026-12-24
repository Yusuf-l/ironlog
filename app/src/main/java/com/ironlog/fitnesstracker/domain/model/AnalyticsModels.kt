package com.ironlog.fitnesstracker.domain.model

import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory

data class ChartPoint(
    val dateEpochDay: Long,
    val label: String,
    val value: Double,
    val detail: String
)

data class ExerciseProgressStats(
    val exerciseId: Long,
    val exerciseName: String,
    val loadType: ExerciseLoadType,
    val sessionCount: Int,
    val totalValidSets: Int,
    val weightProgression: List<ChartPoint>,
    val repsProgression: List<ChartPoint>,
    val volumeProgression: List<ChartPoint>,
    val estimated1RmProgression: List<ChartPoint>,
    val personalRecords: List<PersonalRecordEntity>,
    val latestMaxWeightKg: Double?,
    val latestTotalVolumeKg: Double?,
    val latestBest1RmKg: Double?,
    val latestTotalReps: Int?
)

data class WorkoutFrequencyPoint(
    val weekStartEpochDay: Long,
    val weekLabel: String,
    val workoutCount: Int,
    val totalVolumeKg: Double
)

data class RecentImprovement(
    val exerciseName: String,
    val workoutDateEpochDay: Long,
    val summary: String,
    val deltaText: String
)

data class DashboardSummary(
    val cycleStatus: CycleStatus,
    val lastCompletedWorkoutId: Long?,
    val lastCompletedCategory: WorkoutCategory?,
    val lastCompletedDateEpochDay: Long?,
    val lastCompletedExerciseCount: Int,
    val lastCompletedVolumeKg: Double,
    val workoutsThisWeek: Int,
    val totalCompletedWorkouts: Int,
    val weeklyTrainingVolumeKg: Double,
    val recentPersonalRecords: List<PersonalRecordEntity>,
    val recentImprovements: List<RecentImprovement>,
    val hasActiveWorkout: Boolean,
    val activeWorkoutCategory: WorkoutCategory?
)
