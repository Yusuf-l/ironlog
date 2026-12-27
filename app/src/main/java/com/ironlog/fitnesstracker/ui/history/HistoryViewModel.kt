package com.ironlog.fitnesstracker.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import com.ironlog.fitnesstracker.data.repository.SettingsRepository
import com.ironlog.fitnesstracker.data.repository.WorkoutRepository
import com.ironlog.fitnesstracker.ui.components.DateFormatters
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class HistoryUiState(
    val workouts: List<WorkoutWithExercises> = emptyList(),
    val selectedCategory: WorkoutCategory? = null,
    val searchQuery: String = "",
    val dumbbellVolumeMode: DumbbellVolumeMode = DumbbellVolumeMode.SINGLE_AS_ENTERED,
    val bodyweightKg: Double? = null
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val selectedCategory = MutableStateFlow<WorkoutCategory?>(null)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<HistoryUiState> = combine(
        workoutRepository.observeCompletedWorkouts(),
        selectedCategory,
        searchQuery,
        settingsRepository.observeSettings()
    ) { completed, cat, query, settings ->
        val q = query.trim()
        val filtered = completed.filter { w ->
            val catOk = cat == null || w.workout.category == cat
            val dateStr = DateFormatters.formatEpochDay(w.workout.dateEpochDay)
            val isoDate = LocalDate.ofEpochDay(w.workout.dateEpochDay).format(DateTimeFormatter.ISO_LOCAL_DATE)
            val qOk = q.isBlank() ||
                dateStr.contains(q, ignoreCase = true) ||
                isoDate.contains(q, ignoreCase = true) ||
                w.workout.category.displayName.contains(q, ignoreCase = true) ||
                w.workout.notes.contains(q, ignoreCase = true) ||
                w.exercises.any { it.workoutExercise.exerciseNameSnapshot.contains(q, ignoreCase = true) }
            catOk && qOk
        }
        HistoryUiState(
            workouts = filtered,
            selectedCategory = cat,
            searchQuery = query,
            dumbbellVolumeMode = settings.dumbbellVolumeMode,
            bodyweightKg = settings.bodyweightKg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun setCategoryFilter(category: WorkoutCategory?) {
        selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun deleteWorkout(workoutId: Long) {
        viewModelScope.launch {
            workoutRepository.deleteWorkout(workoutId)
        }
    }
}
