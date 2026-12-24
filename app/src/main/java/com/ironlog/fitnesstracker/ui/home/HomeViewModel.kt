package com.ironlog.fitnesstracker.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.repository.AnalyticsRepository
import com.ironlog.fitnesstracker.data.repository.WorkoutRepository
import com.ironlog.fitnesstracker.domain.engine.WeeklyAnatomySummary
import com.ironlog.fitnesstracker.domain.engine.WeeklyMuscleHeatmapEngine
import com.ironlog.fitnesstracker.domain.engine.WorkoutCycleResolver
import com.ironlog.fitnesstracker.domain.model.DashboardSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    analyticsRepository: AnalyticsRepository,
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    val dashboardState: StateFlow<DashboardSummary> = analyticsRepository
        .observeDashboardSummary()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardSummary(
                cycleStatus = WorkoutCycleResolver.resolve(emptyList()),
                lastCompletedWorkoutId = null,
                lastCompletedCategory = null,
                lastCompletedDateEpochDay = null,
                lastCompletedExerciseCount = 0,
                lastCompletedVolumeKg = 0.0,
                workoutsThisWeek = 0,
                totalCompletedWorkouts = 0,
                weeklyTrainingVolumeKg = 0.0,
                recentPersonalRecords = emptyList(),
                recentImprovements = emptyList(),
                hasActiveWorkout = false,
                activeWorkoutCategory = null
            )
        )

    val weeklyAnatomyState: StateFlow<WeeklyAnatomySummary> = analyticsRepository
        .observeWeeklyAnatomy(weekOffset = 0)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WeeklyMuscleHeatmapEngine.compute(emptyList())
        )

    fun startRecommendedWorkout(category: WorkoutCategory, onStarted: () -> Unit) {
        viewModelScope.launch {
            workoutRepository.startWorkout(category = category, prefillFromLastSameCategory = true)
            onStarted()
        }
    }
}
