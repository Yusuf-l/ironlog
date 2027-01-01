package com.ironlog.fitnesstracker.ui.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.MuscleGroup
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordEntity
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.data.local.entity.UserSettingsEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.entity.WorkoutPlanEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import com.ironlog.fitnesstracker.data.repository.CreateExerciseResult
import com.ironlog.fitnesstracker.data.repository.DropStageDraft
import com.ironlog.fitnesstracker.data.repository.ExerciseRepository
import com.ironlog.fitnesstracker.data.repository.SettingsRepository
import com.ironlog.fitnesstracker.data.repository.WorkoutRepository
import com.ironlog.fitnesstracker.domain.engine.PreviousPerformanceComparator
import com.ironlog.fitnesstracker.domain.engine.VolumeCalculator
import com.ironlog.fitnesstracker.domain.engine.WorkoutCycleResolver
import com.ironlog.fitnesstracker.domain.model.AchievedPrAlert
import com.ironlog.fitnesstracker.domain.model.CycleStatus
import com.ironlog.fitnesstracker.domain.model.ExerciseComparison
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WorkoutUiState(
    val editingWorkoutId: Long? = null,
    val workout: WorkoutWithExercises? = null,
    val showLauncher: Boolean = false,
    val isHistoricalEdit: Boolean = false,
    val cycleStatus: CycleStatus = WorkoutCycleResolver.resolve(emptyList()),
    val exercises: List<ExerciseEntity> = emptyList(),
    val workoutPlans: List<WorkoutPlanEntity> = emptyList(),
    val settings: UserSettingsEntity = UserSettingsEntity(),
    val comparisonsByWeId: Map<Long, ExerciseComparison> = emptyMap(),
    val totalWorkoutVolumeKg: Double = 0.0,
    val totalSetsCount: Int = 0,
    val prAlerts: List<AchievedPrAlert> = emptyList(),
    val snackbarMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WorkoutViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val exerciseRepository: ExerciseRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val editingWorkoutId = MutableStateFlow<Long?>(null)
    private val showLauncher = MutableStateFlow(false)
    private val prAlerts = MutableStateFlow<List<AchievedPrAlert>>(emptyList())
    private val snackbarMessage = MutableStateFlow<String?>(null)

    private val currentWorkoutFlow = editingWorkoutId.flatMapLatest { id ->
        if (id != null) {
            workoutRepository.observeWorkoutById(id)
        } else {
            workoutRepository.observeActiveWorkout()
        }
    }

    private val auxFlow = combine(
        workoutRepository.observeWorkoutPlans(),
        showLauncher,
        prAlerts,
        snackbarMessage
    ) { plans, launcher, alerts, msg ->
        AuxWorkoutState(plans, launcher, alerts, msg)
    }

    private data class AuxWorkoutState(
        val plans: List<WorkoutPlanEntity>,
        val showLauncher: Boolean,
        val alerts: List<AchievedPrAlert>,
        val message: String?
    )

    val uiState: StateFlow<WorkoutUiState> = combine(
        editingWorkoutId,
        currentWorkoutFlow,
        workoutRepository.observeCompletedWorkouts(),
        exerciseRepository.observeActiveExercises(),
        workoutRepository.observeAllPersonalRecords(),
        settingsRepository.observeSettings(),
        auxFlow
    ) { values ->
        val editId = values[0] as Long?
        val workout = values[1] as WorkoutWithExercises?
        @Suppress("UNCHECKED_CAST")
        val completedWorkouts = values[2] as List<WorkoutWithExercises>
        @Suppress("UNCHECKED_CAST")
        val allExercises = values[3] as List<ExerciseEntity>
        @Suppress("UNCHECKED_CAST")
        val allPrs = values[4] as List<PersonalRecordEntity>
        val settings = values[5] as UserSettingsEntity
        val aux = values[6] as AuxWorkoutState

        val mode = settings.dumbbellVolumeMode
        val bwKg = settings.bodyweightKg
        val cycle = WorkoutCycleResolver.resolve(completedWorkouts.map { it.workout })
        val comparisons = if (workout != null) {
            buildComparisons(workout, completedWorkouts, allPrs, mode, bwKg)
        } else {
            emptyMap()
        }

        WorkoutUiState(
            editingWorkoutId = editId,
            workout = workout,
            showLauncher = aux.showLauncher && editId == null,
            isHistoricalEdit = editId != null && workout?.workout?.status == WorkoutStatus.COMPLETED,
            cycleStatus = cycle,
            exercises = allExercises,
            workoutPlans = aux.plans,
            settings = settings,
            comparisonsByWeId = comparisons,
            totalWorkoutVolumeKg = workout?.let { VolumeCalculator.calculateWorkoutVolume(it, mode, bwKg) } ?: 0.0,
            totalSetsCount = workout?.exercises?.sumOf { it.sets.size } ?: 0,
            prAlerts = aux.alerts,
            snackbarMessage = aux.message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WorkoutUiState()
    )

    fun openWorkoutForEdit(workoutId: Long?) {
        editingWorkoutId.value = workoutId
        showLauncher.value = false
    }

    fun pauseToLauncher() {
        showLauncher.value = true
    }

    fun continueActiveWorkout() {
        editingWorkoutId.value = null
        showLauncher.value = false
    }

    fun startWorkout(category: WorkoutCategory, prefillFromLast: Boolean) {
        viewModelScope.launch {
            editingWorkoutId.value = null
            showLauncher.value = false
            workoutRepository.startWorkout(
                category = category,
                prefillFromLastSameCategory = prefillFromLast
            )
            snackbarMessage.value = "Started ${category.displayName} workout"
        }
    }

    fun startWorkoutFromPlan(plan: WorkoutPlanEntity) {
        viewModelScope.launch {
            editingWorkoutId.value = null
            showLauncher.value = false
            workoutRepository.startWorkoutFromPlan(plan, uiState.value.exercises)
            snackbarMessage.value = "Started plan: ${plan.name}"
        }
    }

    fun saveWorkoutPlan(plan: WorkoutPlanEntity) {
        viewModelScope.launch {
            workoutRepository.saveWorkoutPlan(plan)
            snackbarMessage.value = "Saved workout plan: ${plan.name}"
        }
    }

    fun deleteWorkoutPlan(planId: Long) {
        viewModelScope.launch {
            workoutRepository.deleteWorkoutPlan(planId)
            snackbarMessage.value = "Workout plan deleted"
        }
    }

    fun addExerciseToCurrentWorkout(exercise: ExerciseEntity) {
        val workoutId = uiState.value.workout?.workout?.id ?: return
        viewModelScope.launch {
            workoutRepository.addExerciseToWorkout(workoutId, exercise, autoSuggestFirstSet = true)
        }
    }

    fun createAndAddCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: EquipmentType,
        category: WorkoutCategory,
        loadType: ExerciseLoadType,
        primaryMuscles: List<TargetMuscle>,
        secondaryMuscles: List<TargetMuscle>
    ) {
        val workoutId = uiState.value.workout?.workout?.id
        viewModelScope.launch {
            when (
                val res = exerciseRepository.createExercise(
                    name = name,
                    muscleGroup = muscleGroup,
                    equipment = equipment,
                    category = category,
                    loadType = loadType,
                    primaryMuscles = primaryMuscles,
                    secondaryMuscles = secondaryMuscles
                )
            ) {
                is CreateExerciseResult.Created -> {
                    if (workoutId != null) {
                        workoutRepository.addExerciseToWorkout(workoutId, res.exercise, autoSuggestFirstSet = true)
                    }
                    snackbarMessage.value = "Added ${res.exercise.name}"
                }
                is CreateExerciseResult.Duplicate -> {
                    if (workoutId != null) {
                        workoutRepository.addExerciseToWorkout(workoutId, res.existing, autoSuggestFirstSet = true)
                    }
                    snackbarMessage.value = "${res.existing.name} already exists — selected it"
                }
                is CreateExerciseResult.Invalid -> {
                    snackbarMessage.value = res.reason
                }
            }
        }
    }

    fun removeExercise(workoutExerciseId: Long) {
        val workoutId = uiState.value.workout?.workout?.id ?: return
        viewModelScope.launch {
            workoutRepository.removeExerciseFromWorkout(workoutId, workoutExerciseId)
        }
    }

    fun moveExercise(workoutExerciseId: Long, moveUp: Boolean) {
        val workoutId = uiState.value.workout?.workout?.id ?: return
        viewModelScope.launch {
            workoutRepository.moveExerciseOrder(workoutId, workoutExerciseId, moveUp)
        }
    }

    fun updateExerciseNotes(workoutExerciseId: Long, notes: String) {
        viewModelScope.launch {
            workoutRepository.updateWorkoutExerciseMeta(workoutExerciseId, notes = notes)
        }
    }

    fun toggleNoPerformanceRecord(workoutExerciseId: Long, noRecord: Boolean) {
        viewModelScope.launch {
            workoutRepository.updateWorkoutExerciseMeta(workoutExerciseId, hasNoPerformanceRecord = noRecord)
        }
    }

    fun updateExerciseLoadType(workoutExerciseId: Long, loadType: ExerciseLoadType) {
        viewModelScope.launch {
            workoutRepository.updateWorkoutExerciseMeta(workoutExerciseId, loadTypeSnapshot = loadType)
        }
    }

    fun addQuickSet(workoutExerciseId: Long, asDropSet: Boolean = false) {
        viewModelScope.launch {
            workoutRepository.addQuickSet(workoutExerciseId, asDropSet = asDropSet)
        }
    }

    fun duplicateSet(workoutExerciseId: Long, setId: Long) {
        viewModelScope.launch {
            workoutRepository.duplicateSet(workoutExerciseId, setId)
        }
    }

    fun updateNormalSet(
        setId: Long,
        weightKg: Double?,
        additionalWeightKg: Double?,
        reps: Int?,
        setType: SetType,
        isApproximate: Boolean = false,
        isCompleted: Boolean = true,
        notes: String = ""
    ) {
        viewModelScope.launch {
            workoutRepository.updateNormalSet(
                setId = setId,
                weightKg = weightKg,
                additionalWeightKg = additionalWeightKg,
                reps = reps,
                setType = setType,
                isApproximate = isApproximate,
                isCompleted = isCompleted,
                notes = notes
            )
        }
    }

    fun updateCardioSet(
        setId: Long,
        durationSeconds: Int?,
        speedKmh: Double?,
        inclinePercent: Double?,
        distanceKm: Double?,
        reps: Int?,
        notes: String = ""
    ) {
        viewModelScope.launch {
            workoutRepository.updateCardioSet(
                setId = setId,
                durationSeconds = durationSeconds,
                speedKmh = speedKmh,
                inclinePercent = inclinePercent,
                distanceKm = distanceKm,
                reps = reps,
                notes = notes
            )
        }
    }

    fun saveDropSetStages(setId: Long, stages: List<DropStageDraft>, notes: String = "") {
        viewModelScope.launch {
            workoutRepository.saveDropSetStages(setId, stages, notes)
        }
    }

    fun deleteSet(workoutExerciseId: Long, setId: Long) {
        viewModelScope.launch {
            workoutRepository.deleteSet(workoutExerciseId, setId)
        }
    }

    fun reorderSet(workoutExerciseId: Long, setId: Long, moveUp: Boolean) {
        viewModelScope.launch {
            workoutRepository.reorderSet(workoutExerciseId, setId, moveUp)
        }
    }

    fun updateWorkoutNotes(notes: String) {
        val workoutId = uiState.value.workout?.workout?.id ?: return
        viewModelScope.launch {
            workoutRepository.updateWorkoutMeta(workoutId, notes = notes)
        }
    }

    fun updateWorkoutCategory(category: WorkoutCategory) {
        val workoutId = uiState.value.workout?.workout?.id ?: return
        viewModelScope.launch {
            workoutRepository.updateWorkoutMeta(workoutId, category = category)
        }
    }

    fun updateWorkoutDate(dateEpochDay: Long) {
        val workoutId = uiState.value.workout?.workout?.id ?: return
        viewModelScope.launch {
            workoutRepository.updateWorkoutMeta(workoutId, dateEpochDay = dateEpochDay)
        }
    }

    fun finishCurrentWorkout() {
        val workout = uiState.value.workout ?: return
        viewModelScope.launch {
            val alerts = workoutRepository.finishWorkout(workout.workout.id)
            editingWorkoutId.value = null
            if (alerts.isNotEmpty()) {
                prAlerts.value = alerts
            } else {
                snackbarMessage.value = "${workout.workout.category.displayName} workout saved!"
            }
        }
    }

    fun discardCurrentWorkout() {
        val workout = uiState.value.workout ?: return
        viewModelScope.launch {
            workoutRepository.deleteWorkout(workout.workout.id)
            editingWorkoutId.value = null
            snackbarMessage.value = "Workout deleted"
        }
    }

    fun dismissPrAlerts() {
        prAlerts.value = emptyList()
    }

    fun consumeSnackbar() {
        snackbarMessage.value = null
    }

    private fun buildComparisons(
        currentWorkout: WorkoutWithExercises,
        completedWorkouts: List<WorkoutWithExercises>,
        allPrs: List<PersonalRecordEntity>,
        mode: DumbbellVolumeMode,
        bodyweightKg: Double?
    ): Map<Long, ExerciseComparison> {
        val priorCompleted = completedWorkouts
            .filter { w ->
                w.workout.id != currentWorkout.workout.id &&
                    (w.workout.dateEpochDay < currentWorkout.workout.dateEpochDay ||
                        (w.workout.dateEpochDay == currentWorkout.workout.dateEpochDay &&
                            w.workout.startedAtMillis < currentWorkout.workout.startedAtMillis))
            }
            .sortedWith(
                compareByDescending<WorkoutWithExercises> { it.workout.dateEpochDay }
                    .thenByDescending { it.workout.startedAtMillis }
            )

        val prsByExId = allPrs.groupBy { it.exerciseId }

        return currentWorkout.orderedExercises.associate { we ->
            val normalizedName = ExerciseEntity.normalizeExerciseName(we.workoutExercise.exerciseNameSnapshot)
            var matchedWorkoutDate: Long? = null
            var matchedPrevExercise: com.ironlog.fitnesstracker.data.local.relation.WorkoutExerciseWithSets? = null

            for (pw in priorCompleted) {
                val found = pw.orderedExercises.firstOrNull { prevWe ->
                    (we.workoutExercise.exerciseId != null && prevWe.workoutExercise.exerciseId == we.workoutExercise.exerciseId) ||
                        ExerciseEntity.normalizeExerciseName(prevWe.workoutExercise.exerciseNameSnapshot) == normalizedName
                }
                if (found != null) {
                    matchedWorkoutDate = pw.workout.dateEpochDay
                    matchedPrevExercise = found
                    break
                }
            }

            val existingPrs = we.workoutExercise.exerciseId?.let { prsByExId[it] }.orEmpty()
            we.workoutExercise.id to PreviousPerformanceComparator.compare(
                current = we,
                previous = matchedPrevExercise,
                previousWorkoutDateEpochDay = matchedWorkoutDate,
                existingRecords = existingPrs,
                dumbbellVolumeMode = mode,
                bodyweightKg = bodyweightKg
            )
        }
    }
}
