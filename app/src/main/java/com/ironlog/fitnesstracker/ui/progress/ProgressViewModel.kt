package com.ironlog.fitnesstracker.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordEntity
import com.ironlog.fitnesstracker.data.local.entity.TimeRangeFilter
import com.ironlog.fitnesstracker.data.repository.AnalyticsRepository
import com.ironlog.fitnesstracker.data.repository.ExerciseRepository
import com.ironlog.fitnesstracker.data.repository.WorkoutRepository
import com.ironlog.fitnesstracker.domain.engine.WeeklyAnatomySummary
import com.ironlog.fitnesstracker.domain.engine.WeeklyMuscleHeatmapEngine
import com.ironlog.fitnesstracker.domain.model.ExerciseProgressStats
import com.ironlog.fitnesstracker.domain.model.WorkoutFrequencyPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class ProgressTab(val label: String) {
    ANATOMY("Anatomy"),
    ANALYTICS("Charts"),
    PERSONAL_RECORDS("PRs"),
    FREQUENCY("Weekly")
}

data class ProgressUiState(
    val selectedTab: ProgressTab = ProgressTab.ANATOMY,
    val selectedRange: TimeRangeFilter = TimeRangeFilter.ALL_TIME,
    val weekOffset: Int = 0,
    val weeklyAnatomy: WeeklyAnatomySummary = WeeklyMuscleHeatmapEngine.compute(emptyList()),
    val exercises: List<ExerciseEntity> = emptyList(),
    val selectedExerciseId: Long? = null,
    val exerciseStats: ExerciseProgressStats? = null,
    val allPersonalRecords: List<PersonalRecordEntity> = emptyList(),
    val frequencyPoints: List<WorkoutFrequencyPoint> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    exerciseRepository: ExerciseRepository,
    workoutRepository: WorkoutRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(ProgressTab.ANATOMY)
    private val selectedRange = MutableStateFlow(TimeRangeFilter.ALL_TIME)
    private val weekOffset = MutableStateFlow(0)
    private val manualSelectedExerciseId = MutableStateFlow<Long?>(null)

    private val exercisesFlow = exerciseRepository.observeActiveExercises()
    private val prsFlow = workoutRepository.observeAllPersonalRecords()

    private val effectiveExerciseIdFlow = combine(
        exercisesFlow,
        prsFlow,
        manualSelectedExerciseId
    ) { exercises, prs, manual ->
        if (manual != null && exercises.any { it.id == manual }) {
            manual
        } else {
            prs.firstOrNull { pr -> exercises.any { it.id == pr.exerciseId } }?.exerciseId
                ?: exercises.firstOrNull()?.id
        }
    }

    private val statsFlow = combine(effectiveExerciseIdFlow, selectedRange) { id, range ->
        id to range
    }.flatMapLatest { (id, range) ->
        if (id == null) flowOf(null)
        else analyticsRepository.observeExerciseProgress(id, range)
    }

    private val frequencyFlow = selectedRange.flatMapLatest { range ->
        analyticsRepository.observeWorkoutFrequency(range)
    }

    private val anatomyFlow = weekOffset.flatMapLatest { offset ->
        analyticsRepository.observeWeeklyAnatomy(offset)
    }

    val uiState: StateFlow<ProgressUiState> = combine(
        selectedTab,
        selectedRange,
        weekOffset,
        anatomyFlow,
        exercisesFlow,
        effectiveExerciseIdFlow,
        statsFlow,
        prsFlow,
        frequencyFlow
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        ProgressUiState(
            selectedTab = arr[0] as ProgressTab,
            selectedRange = arr[1] as TimeRangeFilter,
            weekOffset = arr[2] as Int,
            weeklyAnatomy = arr[3] as WeeklyAnatomySummary,
            exercises = arr[4] as List<ExerciseEntity>,
            selectedExerciseId = arr[5] as Long?,
            exerciseStats = arr[6] as ExerciseProgressStats?,
            allPersonalRecords = arr[7] as List<PersonalRecordEntity>,
            frequencyPoints = arr[8] as List<WorkoutFrequencyPoint>
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgressUiState()
    )

    fun selectTab(tab: ProgressTab) {
        selectedTab.value = tab
    }

    fun selectRange(range: TimeRangeFilter) {
        selectedRange.value = range
    }

    fun selectExercise(exerciseId: Long) {
        manualSelectedExerciseId.value = exerciseId
    }

    fun stepWeek(delta: Int) {
        weekOffset.value = (weekOffset.value + delta).coerceAtMost(0)
    }
}
