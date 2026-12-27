package com.ironlog.fitnesstracker.data.repository

import com.ironlog.fitnesstracker.data.local.dao.ExerciseDao
import com.ironlog.fitnesstracker.data.local.dao.PersonalRecordDao
import com.ironlog.fitnesstracker.data.local.dao.UserSettingsDao
import com.ironlog.fitnesstracker.data.local.dao.WorkoutDao
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordEntity
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.TimeRangeFilter
import com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus
import com.ironlog.fitnesstracker.data.local.relation.WorkoutExerciseWithSets
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import com.ironlog.fitnesstracker.domain.engine.OneRmCalculator
import com.ironlog.fitnesstracker.domain.engine.AnatomyPeriodMode
import com.ironlog.fitnesstracker.domain.engine.PreviousPerformanceComparator
import com.ironlog.fitnesstracker.domain.engine.VolumeCalculator
import com.ironlog.fitnesstracker.domain.engine.WeeklyAnatomySummary
import com.ironlog.fitnesstracker.domain.engine.WeeklyMuscleHeatmapEngine
import com.ironlog.fitnesstracker.domain.engine.WorkoutCycleResolver
import com.ironlog.fitnesstracker.domain.model.ChartPoint
import com.ironlog.fitnesstracker.domain.model.DashboardSummary
import com.ironlog.fitnesstracker.domain.model.ExerciseProgressStats
import com.ironlog.fitnesstracker.domain.model.RecentImprovement
import com.ironlog.fitnesstracker.domain.model.WorkoutFrequencyPoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalyticsRepository @Inject constructor(
    private val workoutDao: WorkoutDao,
    private val exerciseDao: ExerciseDao,
    private val personalRecordDao: PersonalRecordDao,
    private val userSettingsDao: UserSettingsDao
) {
    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)

    fun observeDashboardSummary(): Flow<DashboardSummary> {
        return combine(
            workoutDao.observeAllWorkoutsWithDetails(),
            personalRecordDao.observeAllPersonalRecords(),
            userSettingsDao.observeSettings()
        ) { allWorkouts, allPrs, settings ->
            val mode = settings?.dumbbellVolumeMode ?: DumbbellVolumeMode.SINGLE_AS_ENTERED
            val bwKg = settings?.bodyweightKg
            val completed = allWorkouts
                .filter { it.workout.status == WorkoutStatus.COMPLETED }
                .sortedWith(
                    compareByDescending<WorkoutWithExercises> { it.workout.dateEpochDay }
                        .thenByDescending { it.workout.finishedAtMillis ?: it.workout.startedAtMillis }
                )
            val active = allWorkouts.firstOrNull { it.workout.status == WorkoutStatus.IN_PROGRESS }

            val cycleStatus = WorkoutCycleResolver.resolve(completed.map { it.workout })
            val lastCompleted = completed.firstOrNull()

            // Rolling 7-day weekly window (inclusive of today) so Monday morning still reflects recent week activity
            val today = LocalDate.now()
            val sevenDaysAgo = today.minusDays(6)
            val thisWeekWorkouts = completed.filter {
                val d = LocalDate.ofEpochDay(it.workout.dateEpochDay)
                !d.isBefore(sevenDaysAgo) && !d.isAfter(today)
            }
            val weeklyVolume = thisWeekWorkouts.sumOf { VolumeCalculator.calculateWorkoutVolume(it, mode, bwKg) }

            val improvements = computeRecentImprovements(completed, mode, bwKg)

            DashboardSummary(
                cycleStatus = cycleStatus,
                lastCompletedWorkoutId = lastCompleted?.workout?.id,
                lastCompletedCategory = lastCompleted?.workout?.category,
                lastCompletedDateEpochDay = lastCompleted?.workout?.dateEpochDay,
                lastCompletedExerciseCount = lastCompleted?.exercises?.size ?: 0,
                lastCompletedVolumeKg = lastCompleted?.let { VolumeCalculator.calculateWorkoutVolume(it, mode, bwKg) } ?: 0.0,
                workoutsThisWeek = thisWeekWorkouts.size,
                totalCompletedWorkouts = completed.size,
                weeklyTrainingVolumeKg = weeklyVolume,
                recentPersonalRecords = allPrs.take(6),
                recentImprovements = improvements.take(5),
                hasActiveWorkout = active != null,
                activeWorkoutCategory = active?.workout?.category
            )
        }
    }

    fun observeExerciseProgress(
        exerciseId: Long,
        range: TimeRangeFilter
    ): Flow<ExerciseProgressStats?> {
        return combine(
            workoutDao.observeWorkoutsByStatus(WorkoutStatus.COMPLETED),
            exerciseDao.observeActiveExercises(),
            personalRecordDao.observePersonalRecordsForExercise(exerciseId),
            userSettingsDao.observeSettings()
        ) { completedWorkouts, exercises, prs, settings ->
            val mode = settings?.dumbbellVolumeMode ?: DumbbellVolumeMode.SINGLE_AS_ENTERED
            val bwKg = settings?.bodyweightKg
            val exercise = exercises.firstOrNull { it.id == exerciseId }
                ?: exerciseDao.getById(exerciseId)
                ?: return@combine null

            buildExerciseProgressStats(
                exercise = exercise,
                completedWorkouts = completedWorkouts,
                prs = prs,
                range = range,
                mode = mode,
                bodyweightKg = bwKg
            )
        }
    }

    fun observeWeeklyAnatomy(
        weekOffset: Int,
        periodMode: AnatomyPeriodMode = AnatomyPeriodMode.WEEK
    ): Flow<WeeklyAnatomySummary> {
        return workoutDao.observeWorkoutsByStatus(WorkoutStatus.COMPLETED).map { completed ->
            WeeklyMuscleHeatmapEngine.compute(
                completedWorkouts = completed,
                referenceDate = LocalDate.now(),
                weekOffset = weekOffset,
                periodMode = periodMode
            )
        }
    }

    fun observeWorkoutFrequency(range: TimeRangeFilter): Flow<List<WorkoutFrequencyPoint>> {
        return combine(
            workoutDao.observeWorkoutsByStatus(WorkoutStatus.COMPLETED),
            userSettingsDao.observeSettings()
        ) { completedWorkouts, settings ->
            val mode = settings?.dumbbellVolumeMode ?: DumbbellVolumeMode.SINGLE_AS_ENTERED
            val bwKg = settings?.bodyweightKg
            val filtered = filterByRange(completedWorkouts, range)
            val grouped = filtered.groupBy { w ->
                LocalDate.ofEpochDay(w.workout.dateEpochDay)
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .toEpochDay()
            }
            grouped.entries
                .sortedBy { it.key }
                .map { (weekEpoch, list) ->
                    val weekDate = LocalDate.ofEpochDay(weekEpoch)
                    WorkoutFrequencyPoint(
                        weekStartEpochDay = weekEpoch,
                        weekLabel = weekDate.format(shortDateFormatter),
                        workoutCount = list.size,
                        totalVolumeKg = list.sumOf { VolumeCalculator.calculateWorkoutVolume(it, mode, bwKg) }
                    )
                }
        }
    }

    fun buildExerciseProgressStats(
        exercise: ExerciseEntity,
        completedWorkouts: List<WorkoutWithExercises>,
        prs: List<PersonalRecordEntity>,
        range: TimeRangeFilter,
        mode: DumbbellVolumeMode,
        bodyweightKg: Double? = null
    ): ExerciseProgressStats {
        val filtered = filterByRange(completedWorkouts, range)
            .sortedWith(
                compareBy<WorkoutWithExercises> { it.workout.dateEpochDay }
                    .thenBy { it.workout.startedAtMillis }
            )

        val weightPoints = mutableListOf<ChartPoint>()
        val repsPoints = mutableListOf<ChartPoint>()
        val volumePoints = mutableListOf<ChartPoint>()
        val oneRmPoints = mutableListOf<ChartPoint>()
        var sessionCount = 0
        var totalValidSets = 0

        for (workout in filtered) {
            val matching = workout.orderedExercises.filter { we ->
                we.workoutExercise.exerciseId == exercise.id ||
                    ExerciseEntity.normalizeExerciseName(we.workoutExercise.exerciseNameSnapshot) == exercise.normalizedName
            }
            if (matching.isEmpty()) continue

            val date = LocalDate.ofEpochDay(workout.workout.dateEpochDay)
            val label = date.format(shortDateFormatter)

            for (we in matching) {
                sessionCount++
                if (we.workoutExercise.hasNoPerformanceRecord) continue
                val loadType = we.workoutExercise.loadTypeSnapshot
                val validSets = we.orderedSets.filter { it.set.isCompleted && it.set.setType != SetType.WARMUP }

                var maxWeight: Double? = null
                var max1Rm: Double? = null
                var validCountThisSession = 0

                for (s in validSets) {
                    val w = PreviousPerformanceComparator.extractMaxWeight(s, loadType)
                    if (w != null) {
                        maxWeight = maxOf(maxWeight ?: 0.0, w)
                        validCountThisSession++
                    } else if (loadType == ExerciseLoadType.BODYWEIGHT && s.set.reps != null) {
                        validCountThisSession++
                    }
                    val e1rm = OneRmCalculator.calculateBestSet1Rm(s, loadType)
                    if (e1rm != null) {
                        max1Rm = maxOf(max1Rm ?: 0.0, e1rm)
                    }
                }
                totalValidSets += validCountThisSession

                val totalReps = VolumeCalculator.calculateExerciseTotalReps(we)
                val totalVol = VolumeCalculator.calculateExerciseVolume(we, mode, bodyweightKg)

                if (maxWeight != null) {
                    weightPoints.add(
                        ChartPoint(
                            dateEpochDay = workout.workout.dateEpochDay,
                            label = label,
                            value = maxWeight,
                            detail = "${VolumeCalculator.formatWeight(maxWeight)} kg max"
                        )
                    )
                }
                if (totalReps != null) {
                    repsPoints.add(
                        ChartPoint(
                            dateEpochDay = workout.workout.dateEpochDay,
                            label = label,
                            value = totalReps.toDouble(),
                            detail = "$totalReps total reps"
                        )
                    )
                }
                if (totalVol != null) {
                    volumePoints.add(
                        ChartPoint(
                            dateEpochDay = workout.workout.dateEpochDay,
                            label = label,
                            value = totalVol,
                            detail = "${VolumeCalculator.formatWeight(totalVol)} kg vol"
                        )
                    )
                }
                if (max1Rm != null) {
                    oneRmPoints.add(
                        ChartPoint(
                            dateEpochDay = workout.workout.dateEpochDay,
                            label = label,
                            value = max1Rm,
                            detail = "${VolumeCalculator.formatWeight(max1Rm)} kg est. 1RM"
                        )
                    )
                }
            }
        }

        return ExerciseProgressStats(
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            loadType = exercise.loadType,
            sessionCount = sessionCount,
            totalValidSets = totalValidSets,
            weightProgression = weightPoints,
            repsProgression = repsPoints,
            volumeProgression = volumePoints,
            estimated1RmProgression = oneRmPoints,
            personalRecords = prs,
            latestMaxWeightKg = weightPoints.lastOrNull()?.value,
            latestTotalVolumeKg = volumePoints.lastOrNull()?.value,
            latestBest1RmKg = oneRmPoints.lastOrNull()?.value,
            latestTotalReps = repsPoints.lastOrNull()?.value?.toInt()
        )
    }

    private fun filterByRange(
        workouts: List<WorkoutWithExercises>,
        range: TimeRangeFilter
    ): List<WorkoutWithExercises> {
        val months = range.months ?: return workouts
        val latestDate = workouts.maxOfOrNull { it.workout.dateEpochDay }
            ?.let { maxOf(it, LocalDate.now().toEpochDay()) }
            ?: LocalDate.now().toEpochDay()
        val cutoff = LocalDate.ofEpochDay(latestDate).minusMonths(months).toEpochDay()
        return workouts.filter { it.workout.dateEpochDay >= cutoff }
    }

    private fun computeRecentImprovements(
        completedDesc: List<WorkoutWithExercises>,
        mode: DumbbellVolumeMode,
        bodyweightKg: Double? = null
    ): List<RecentImprovement> {
        val improvements = mutableListOf<RecentImprovement>()
        val chronological = completedDesc.reversed()
        val lastSeenByKey = mutableMapOf<String, Pair<Long, WorkoutExerciseWithSets>>()

        for (w in chronological) {
            for (we in w.orderedExercises) {
                if (we.workoutExercise.hasNoPerformanceRecord) continue
                val key = we.workoutExercise.exerciseId?.toString()
                    ?: ExerciseEntity.normalizeExerciseName(we.workoutExercise.exerciseNameSnapshot)
                val prev = lastSeenByKey[key]
                if (prev != null) {
                    val comparison = PreviousPerformanceComparator.compare(
                        current = we,
                        previous = prev.second,
                        previousWorkoutDateEpochDay = prev.first,
                        existingRecords = emptyList(),
                        dumbbellVolumeMode = mode,
                        bodyweightKg = bodyweightKg
                    )
                    val volDelta = comparison.volumeDeltaKg
                    val repsDelta = comparison.repsDeltaTotal
                    when {
                        volDelta != null && volDelta > 0.0 -> {
                            val pct = comparison.volumeDeltaPercent?.let {
                                String.format(Locale.US, " (+%.1f%%)", it)
                            }.orEmpty()
                            improvements.add(
                                RecentImprovement(
                                    exerciseName = we.workoutExercise.exerciseNameSnapshot,
                                    workoutDateEpochDay = w.workout.dateEpochDay,
                                    summary = "Volume increased vs previous session",
                                    deltaText = "+${VolumeCalculator.formatWeight(volDelta)} kg$pct"
                                )
                            )
                        }
                        repsDelta != null && repsDelta > 0 -> {
                            improvements.add(
                                RecentImprovement(
                                    exerciseName = we.workoutExercise.exerciseNameSnapshot,
                                    workoutDateEpochDay = w.workout.dateEpochDay,
                                    summary = "Total reps increased vs previous session",
                                    deltaText = "+$repsDelta reps"
                                )
                            )
                        }
                    }
                }
                lastSeenByKey[key] = w.workout.dateEpochDay to we
            }
        }
        return improvements.reversed()
    }
}
