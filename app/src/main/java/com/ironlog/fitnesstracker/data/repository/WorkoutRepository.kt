package com.ironlog.fitnesstracker.data.repository

import androidx.room.withTransaction
import com.ironlog.fitnesstracker.data.local.AppDatabase
import com.ironlog.fitnesstracker.data.local.dao.PersonalRecordDao
import com.ironlog.fitnesstracker.data.local.dao.UserSettingsDao
import com.ironlog.fitnesstracker.data.local.dao.WorkoutDao
import com.ironlog.fitnesstracker.data.local.dao.WorkoutPlanDao
import com.ironlog.fitnesstracker.data.local.entity.DropSetStageEntity
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseSetEntity
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordEntity
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.entity.WorkoutEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutPlanEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus
import com.ironlog.fitnesstracker.data.local.relation.SetWithStages
import com.ironlog.fitnesstracker.data.local.relation.WorkoutExerciseWithSets
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import com.ironlog.fitnesstracker.domain.engine.CardioExerciseType
import com.ironlog.fitnesstracker.domain.engine.PersonalRecordEngine
import com.ironlog.fitnesstracker.domain.engine.VolumeCalculator
import com.ironlog.fitnesstracker.domain.model.AchievedPrAlert
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class PreviousExerciseRecord(
    val workoutId: Long,
    val workoutDateEpochDay: Long,
    val exerciseWithSets: WorkoutExerciseWithSets
)

data class DropStageDraft(
    val weightKg: Double?,
    val reps: Int?,
    val isApproximate: Boolean = false
)

@Singleton
class WorkoutRepository @Inject constructor(
    private val database: AppDatabase,
    private val workoutDao: WorkoutDao,
    private val workoutPlanDao: WorkoutPlanDao,
    private val personalRecordDao: PersonalRecordDao,
    private val userSettingsDao: UserSettingsDao
) {
    fun observeWorkoutPlans(): Flow<List<WorkoutPlanEntity>> =
        workoutPlanDao.observeAllPlans()

    suspend fun saveWorkoutPlan(plan: WorkoutPlanEntity): Long {
        val now = System.currentTimeMillis()
        return if (plan.id == 0L) {
            workoutPlanDao.insert(plan.copy(createdAt = now, updatedAt = now))
        } else {
            workoutPlanDao.update(plan.copy(updatedAt = now))
            plan.id
        }
    }

    suspend fun deleteWorkoutPlan(planId: Long) {
        workoutPlanDao.deleteById(planId)
    }

    suspend fun startWorkoutFromPlan(
        plan: WorkoutPlanEntity,
        allExercises: List<ExerciseEntity>,
        dateEpochDay: Long = LocalDate.now().toEpochDay()
    ): Long {
        val now = System.currentTimeMillis()
        val exById = allExercises.associateBy { it.id }
        return database.withTransaction {
            val workoutId = workoutDao.insertWorkout(
                WorkoutEntity(
                    dateEpochDay = dateEpochDay,
                    startedAtMillis = now,
                    category = plan.category,
                    customSplitLabel = plan.customSplitLabel,
                    status = WorkoutStatus.IN_PROGRESS,
                    notes = "Plan: ${plan.name}",
                    createdAt = now,
                    updatedAt = now
                )
            )
            plan.exerciseIds.mapNotNull { exById[it] }.forEachIndexed { idx, ex ->
                val weId = workoutDao.insertWorkoutExercise(
                    WorkoutExerciseEntity(
                        workoutId = workoutId,
                        exerciseId = ex.id,
                        exerciseNameSnapshot = ex.name,
                        muscleGroupSnapshot = ex.muscleGroup,
                        equipmentSnapshot = ex.equipment,
                        loadTypeSnapshot = ex.loadType,
                        orderIndex = idx,
                        primaryMusclesSnapshot = ex.effectivePrimaryMuscles,
                        secondaryMusclesSnapshot = ex.secondaryMuscles
                    )
                )
                val prev = findPreviousExerciseRecordInternal(
                    exerciseId = ex.id,
                    normalizedName = ex.normalizedName,
                    excludeWorkoutId = workoutId
                )
                val suggestedFirst = prev?.exerciseWithSets?.orderedSets?.firstOrNull()
                if (suggestedFirst != null) {
                    insertCopiedSet(weId, setNumber = 1, source = suggestedFirst)
                } else {
                    workoutDao.insertSet(
                        ExerciseSetEntity(
                            workoutExerciseId = weId,
                            setNumber = 1,
                            setType = if (ex.loadType == ExerciseLoadType.BODYWEIGHT) SetType.BODYWEIGHT else SetType.NORMAL,
                            weightKg = if (ex.loadType == ExerciseLoadType.BODYWEIGHT) null else 0.0,
                            reps = 10
                        )
                    )
                }
            }
            workoutId
        }
    }
    fun observeAllWorkouts(): Flow<List<WorkoutWithExercises>> =
        workoutDao.observeAllWorkoutsWithDetails()

    fun observeCompletedWorkouts(): Flow<List<WorkoutWithExercises>> =
        workoutDao.observeWorkoutsByStatus(WorkoutStatus.COMPLETED)

    fun observeActiveWorkout(): Flow<WorkoutWithExercises?> =
        workoutDao.observeActiveWorkout()

    fun observeWorkoutById(workoutId: Long): Flow<WorkoutWithExercises?> =
        workoutDao.observeWorkoutById(workoutId)

    fun observeAllPersonalRecords(): Flow<List<PersonalRecordEntity>> =
        personalRecordDao.observeAllPersonalRecords()

    suspend fun getWorkoutById(workoutId: Long): WorkoutWithExercises? =
        workoutDao.getWorkoutWithDetails(workoutId)

    suspend fun startWorkout(
        category: WorkoutCategory,
        dateEpochDay: Long = LocalDate.now().toEpochDay(),
        prefillFromLastSameCategory: Boolean = false
    ): Long {
        val now = System.currentTimeMillis()
        return database.withTransaction {
            val workoutId = workoutDao.insertWorkout(
                WorkoutEntity(
                    dateEpochDay = dateEpochDay,
                    startedAtMillis = now,
                    category = category,
                    status = WorkoutStatus.IN_PROGRESS,
                    createdAt = now,
                    updatedAt = now
                )
            )
            if (prefillFromLastSameCategory) {
                val previousSame = workoutDao.getCompletedWorkoutsWithDetails()
                    .firstOrNull { it.workout.category == category }
                previousSame?.orderedExercises?.forEachIndexed { idx, prevEx ->
                    workoutDao.insertWorkoutExercise(
                        WorkoutExerciseEntity(
                            workoutId = workoutId,
                            exerciseId = prevEx.workoutExercise.exerciseId,
                            exerciseNameSnapshot = prevEx.workoutExercise.exerciseNameSnapshot,
                            muscleGroupSnapshot = prevEx.workoutExercise.muscleGroupSnapshot,
                            equipmentSnapshot = prevEx.workoutExercise.equipmentSnapshot,
                            loadTypeSnapshot = prevEx.workoutExercise.loadTypeSnapshot,
                            orderIndex = idx,
                            primaryMusclesSnapshot = prevEx.workoutExercise.effectivePrimaryMuscles,
                            secondaryMusclesSnapshot = prevEx.workoutExercise.secondaryMusclesSnapshot
                        )
                    )
                }
            }
            workoutId
        }
    }

    suspend fun addExerciseToWorkout(
        workoutId: Long,
        exercise: ExerciseEntity,
        autoSuggestFirstSet: Boolean = true
    ): Long {
        return database.withTransaction {
            val nextOrder = workoutDao.getMaxExerciseOrderIndex(workoutId) + 1
            val weId = workoutDao.insertWorkoutExercise(
                WorkoutExerciseEntity(
                    workoutId = workoutId,
                    exerciseId = exercise.id,
                    exerciseNameSnapshot = exercise.name,
                    muscleGroupSnapshot = exercise.muscleGroup,
                    equipmentSnapshot = exercise.equipment,
                    loadTypeSnapshot = exercise.loadType,
                    orderIndex = nextOrder,
                    primaryMusclesSnapshot = exercise.effectivePrimaryMuscles,
                    secondaryMusclesSnapshot = exercise.secondaryMuscles
                )
            )
            if (autoSuggestFirstSet) {
                val prev = findPreviousExerciseRecordInternal(
                    exerciseId = exercise.id,
                    normalizedName = exercise.normalizedName,
                    excludeWorkoutId = workoutId
                )
                val suggestedFirst = prev?.exerciseWithSets?.orderedSets?.firstOrNull()
                if (suggestedFirst != null) {
                    insertCopiedSet(weId, setNumber = 1, source = suggestedFirst)
                } else {
                    val cardioType = VolumeCalculator.detectCardioType(exercise.name, exercise.category)
                    workoutDao.insertSet(defaultInitialSetFor(weId, 1, exercise.loadType, cardioType))
                }
            }
            touchWorkout(workoutId)
            weId
        }
    }

    suspend fun removeExerciseFromWorkout(workoutId: Long, workoutExerciseId: Long) {
        database.withTransaction {
            workoutDao.deleteWorkoutExerciseById(workoutExerciseId)
            val remaining = workoutDao.getWorkoutExercisesForWorkout(workoutId)
            remaining.forEachIndexed { idx, item ->
                if (item.orderIndex != idx) {
                    workoutDao.updateWorkoutExercise(item.copy(orderIndex = idx))
                }
            }
            touchWorkout(workoutId)
            recomputePersonalRecordsIfCompleted(workoutId)
        }
    }

    suspend fun moveExerciseOrder(workoutId: Long, workoutExerciseId: Long, moveUp: Boolean) {
        database.withTransaction {
            val list = workoutDao.getWorkoutExercisesForWorkout(workoutId).toMutableList()
            val idx = list.indexOfFirst { it.id == workoutExerciseId }
            if (idx == -1) return@withTransaction
            val targetIdx = if (moveUp) idx - 1 else idx + 1
            if (targetIdx !in list.indices) return@withTransaction
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            list.forEachIndexed { i, we ->
                workoutDao.updateWorkoutExercise(we.copy(orderIndex = i))
            }
            touchWorkout(workoutId)
        }
    }

    suspend fun updateWorkoutExerciseMeta(
        workoutExerciseId: Long,
        notes: String? = null,
        hasNoPerformanceRecord: Boolean? = null,
        loadTypeSnapshot: ExerciseLoadType? = null
    ) {
        database.withTransaction {
            val existing = workoutDao.getWorkoutExerciseById(workoutExerciseId) ?: return@withTransaction
            val updated = existing.copy(
                notes = notes ?: existing.notes,
                hasNoPerformanceRecord = hasNoPerformanceRecord ?: existing.hasNoPerformanceRecord,
                loadTypeSnapshot = loadTypeSnapshot ?: existing.loadTypeSnapshot
            )
            workoutDao.updateWorkoutExercise(updated)
            touchWorkout(existing.workoutId)
            recomputePersonalRecordsIfCompleted(existing.workoutId)
        }
    }

    /**
     * Quick-logging: Adds a new set with one tap.
     * Automatically suggests weight & reps from the matching set index of the previous workout,
     * or duplicates the last set of the current exercise if no matching previous set exists.
     */
    suspend fun addQuickSet(workoutExerciseId: Long, asDropSet: Boolean = false): Long {
        return database.withTransaction {
            val we = workoutDao.getWorkoutExerciseById(workoutExerciseId)
                ?: throw IllegalStateException("Workout exercise not found")
            val currentSets = workoutDao.getSetsForWorkoutExercise(workoutExerciseId)
            val nextSetNum = (currentSets.maxOfOrNull { it.setNumber } ?: 0) + 1

            val prev = findPreviousExerciseRecordInternal(
                exerciseId = we.exerciseId,
                normalizedName = ExerciseEntity.normalizeExerciseName(we.exerciseNameSnapshot),
                excludeWorkoutId = we.workoutId
            )
            val prevMatchingSet = prev?.exerciseWithSets?.orderedSets?.getOrNull(nextSetNum - 1)
            val lastCurrentSet = currentSets.lastOrNull()

            val newSetId = if (asDropSet) {
                val isBw = we.loadTypeSnapshot == ExerciseLoadType.BODYWEIGHT
                val baseWeight = if (isBw) {
                    lastCurrentSet?.additionalWeightKg
                        ?: prevMatchingSet?.set?.additionalWeightKg
                        ?: 0.0
                } else {
                    lastCurrentSet?.weightKg
                        ?: prevMatchingSet?.set?.weightKg
                        ?: 20.0
                }
                val baseReps = lastCurrentSet?.reps
                    ?: prevMatchingSet?.set?.reps
                    ?: 10
                val dropWeight = if (isBw) {
                    (baseWeight - 10.0).coerceAtLeast(0.0)
                } else {
                    (baseWeight - 10.0).coerceAtLeast(2.5)
                }
                val setId = workoutDao.insertSet(
                    ExerciseSetEntity(
                        workoutExerciseId = workoutExerciseId,
                        setNumber = nextSetNum,
                        setType = SetType.DROP_SET,
                        weightKg = if (isBw) null else baseWeight,
                        additionalWeightKg = if (isBw) baseWeight.takeIf { it > 0.0 } else null,
                        reps = baseReps
                    )
                )
                workoutDao.insertDropSetStages(
                    listOf(
                        DropSetStageEntity(setId = setId, stageOrder = 1, weightKg = baseWeight, reps = baseReps),
                        DropSetStageEntity(setId = setId, stageOrder = 2, weightKg = dropWeight, reps = 8)
                    )
                )
                setId
            } else if (prevMatchingSet != null && currentSets.size < (prev.exerciseWithSets.orderedSets.size)) {
                insertCopiedSet(workoutExerciseId, nextSetNum, prevMatchingSet)
            } else if (lastCurrentSet != null) {
                val lastStages = workoutDao.getStagesForSet(lastCurrentSet.id)
                insertCopiedSet(workoutExerciseId, nextSetNum, SetWithStages(lastCurrentSet, lastStages))
            } else {
                val workout = workoutDao.getWorkoutWithDetails(we.workoutId)?.workout
                val cardioType = VolumeCalculator.detectCardioType(we.exerciseNameSnapshot, workout?.category)
                workoutDao.insertSet(defaultInitialSetFor(workoutExerciseId, nextSetNum, we.loadTypeSnapshot, cardioType))
            }

            if (we.hasNoPerformanceRecord) {
                workoutDao.updateWorkoutExercise(we.copy(hasNoPerformanceRecord = false))
            }
            touchWorkout(we.workoutId)
            recomputePersonalRecordsIfCompleted(we.workoutId)
            newSetId
        }
    }

    suspend fun duplicateSet(workoutExerciseId: Long, sourceSetId: Long): Long {
        return database.withTransaction {
            val we = workoutDao.getWorkoutExerciseById(workoutExerciseId)
                ?: throw IllegalStateException("Workout exercise not found")
            val source = workoutDao.getSetById(sourceSetId)
                ?: throw IllegalStateException("Set not found")
            val stages = workoutDao.getStagesForSet(sourceSetId)
            val nextSetNum = workoutDao.getMaxSetNumber(workoutExerciseId) + 1
            val newId = insertCopiedSet(workoutExerciseId, nextSetNum, SetWithStages(source, stages))
            touchWorkout(we.workoutId)
            recomputePersonalRecordsIfCompleted(we.workoutId)
            newId
        }
    }

    suspend fun updateNormalSet(
        setId: Long,
        weightKg: Double?,
        additionalWeightKg: Double?,
        reps: Int?,
        setType: SetType,
        isApproximate: Boolean = false,
        isCompleted: Boolean = true,
        notes: String = ""
    ) {
        database.withTransaction {
            val existing = workoutDao.getSetById(setId) ?: return@withTransaction
            val we = workoutDao.getWorkoutExerciseById(existing.workoutExerciseId) ?: return@withTransaction
            workoutDao.updateSet(
                existing.copy(
                    weightKg = weightKg,
                    additionalWeightKg = additionalWeightKg,
                    reps = reps,
                    setType = setType,
                    isApproximate = isApproximate,
                    isCompleted = isCompleted,
                    notes = notes
                )
            )
            if (setType != SetType.DROP_SET) {
                workoutDao.deleteStagesForSet(setId)
            }
            touchWorkout(we.workoutId)
            recomputePersonalRecordsIfCompleted(we.workoutId)
        }
    }

    suspend fun updateCardioSet(
        setId: Long,
        durationSeconds: Int?,
        speedKmh: Double?,
        inclinePercent: Double?,
        distanceKm: Double?,
        reps: Int?,
        notes: String = ""
    ) {
        database.withTransaction {
            val existing = workoutDao.getSetById(setId) ?: return@withTransaction
            val we = workoutDao.getWorkoutExerciseById(existing.workoutExerciseId) ?: return@withTransaction
            workoutDao.updateSet(
                existing.copy(
                    weightKg = null,
                    additionalWeightKg = null,
                    durationSeconds = durationSeconds?.takeIf { it > 0 },
                    speedKmh = speedKmh?.takeIf { it > 0.0 },
                    inclinePercent = inclinePercent?.takeIf { it >= 0.0 },
                    distanceKm = distanceKm?.takeIf { it > 0.0 },
                    reps = reps?.takeIf { it > 0 },
                    notes = notes
                )
            )
            touchWorkout(we.workoutId)
            recomputePersonalRecordsIfCompleted(we.workoutId)
        }
    }

    private fun defaultInitialSetFor(
        workoutExerciseId: Long,
        setNumber: Int,
        loadType: ExerciseLoadType,
        cardioType: CardioExerciseType
    ): ExerciseSetEntity = when (cardioType) {
        CardioExerciseType.INDOOR_RUNNING -> ExerciseSetEntity(
            workoutExerciseId = workoutExerciseId,
            setNumber = setNumber,
            setType = SetType.NORMAL,
            durationSeconds = 20 * 60,
            speedKmh = 8.0,
            inclinePercent = 1.0
        )
        CardioExerciseType.OUTDOOR_RUNNING -> ExerciseSetEntity(
            workoutExerciseId = workoutExerciseId,
            setNumber = setNumber,
            setType = SetType.NORMAL,
            durationSeconds = 20 * 60,
            speedKmh = 9.0,
            distanceKm = 3.0
        )
        CardioExerciseType.JUMP_ROPE -> ExerciseSetEntity(
            workoutExerciseId = workoutExerciseId,
            setNumber = setNumber,
            setType = SetType.BODYWEIGHT,
            reps = 100,
            durationSeconds = 60
        )
        CardioExerciseType.GENERAL_CARDIO -> ExerciseSetEntity(
            workoutExerciseId = workoutExerciseId,
            setNumber = setNumber,
            setType = SetType.NORMAL,
            durationSeconds = 15 * 60
        )
        CardioExerciseType.NONE -> ExerciseSetEntity(
            workoutExerciseId = workoutExerciseId,
            setNumber = setNumber,
            setType = if (loadType == ExerciseLoadType.BODYWEIGHT) SetType.BODYWEIGHT else SetType.NORMAL,
            weightKg = if (loadType == ExerciseLoadType.BODYWEIGHT) null else 20.0,
            reps = 10
        )
    }

    suspend fun saveDropSetStages(
        setId: Long,
        stages: List<DropStageDraft>,
        notes: String = ""
    ) {
        database.withTransaction {
            val existing = workoutDao.getSetById(setId) ?: return@withTransaction
            val we = workoutDao.getWorkoutExerciseById(existing.workoutExerciseId) ?: return@withTransaction
            val isBw = we.loadTypeSnapshot == ExerciseLoadType.BODYWEIGHT
            val cleanedStages = stages.ifEmpty {
                listOf(DropStageDraft(if (isBw) existing.additionalWeightKg else existing.weightKg, existing.reps))
            }
            val primary = cleanedStages.first()
            val isStillDrop = cleanedStages.size > 1
            workoutDao.updateSet(
                existing.copy(
                    setType = when {
                        isStillDrop -> SetType.DROP_SET
                        isBw -> SetType.BODYWEIGHT
                        else -> SetType.NORMAL
                    },
                    weightKg = if (isBw) null else primary.weightKg,
                    additionalWeightKg = if (isBw) primary.weightKg?.takeIf { it > 0.0 } else existing.additionalWeightKg,
                    reps = primary.reps,
                    isApproximate = primary.isApproximate,
                    notes = notes
                )
            )
            workoutDao.deleteStagesForSet(setId)
            if (isStillDrop) {
                workoutDao.insertDropSetStages(
                    cleanedStages.mapIndexed { idx, draft ->
                        DropSetStageEntity(
                            setId = setId,
                            stageOrder = idx + 1,
                            weightKg = draft.weightKg,
                            reps = draft.reps,
                            isApproximate = draft.isApproximate
                        )
                    }
                )
            }
            touchWorkout(we.workoutId)
            recomputePersonalRecordsIfCompleted(we.workoutId)
        }
    }

    suspend fun deleteSet(workoutExerciseId: Long, setId: Long) {
        database.withTransaction {
            val we = workoutDao.getWorkoutExerciseById(workoutExerciseId) ?: return@withTransaction
            workoutDao.deleteSetById(setId)
            val remaining = workoutDao.getSetsForWorkoutExercise(workoutExerciseId)
            remaining.forEachIndexed { idx, s ->
                if (s.setNumber != idx + 1) {
                    workoutDao.updateSet(s.copy(setNumber = idx + 1))
                }
            }
            touchWorkout(we.workoutId)
            recomputePersonalRecordsIfCompleted(we.workoutId)
        }
    }

    suspend fun reorderSet(workoutExerciseId: Long, setId: Long, moveUp: Boolean) {
        database.withTransaction {
            val we = workoutDao.getWorkoutExerciseById(workoutExerciseId) ?: return@withTransaction
            val sets = workoutDao.getSetsForWorkoutExercise(workoutExerciseId).toMutableList()
            val idx = sets.indexOfFirst { it.id == setId }
            if (idx == -1) return@withTransaction
            val targetIdx = if (moveUp) idx - 1 else idx + 1
            if (targetIdx !in sets.indices) return@withTransaction
            val moved = sets.removeAt(idx)
            sets.add(targetIdx, moved)
            sets.forEachIndexed { i, s ->
                workoutDao.updateSet(s.copy(setNumber = i + 1))
            }
            touchWorkout(we.workoutId)
        }
    }

    suspend fun updateWorkoutMeta(
        workoutId: Long,
        category: WorkoutCategory? = null,
        dateEpochDay: Long? = null,
        notes: String? = null
    ) {
        database.withTransaction {
            val existing = workoutDao.getWorkoutWithDetails(workoutId)?.workout ?: return@withTransaction
            workoutDao.updateWorkout(
                existing.copy(
                    category = category ?: existing.category,
                    dateEpochDay = dateEpochDay ?: existing.dateEpochDay,
                    notes = notes ?: existing.notes,
                    updatedAt = System.currentTimeMillis()
                )
            )
            recomputePersonalRecordsIfCompleted(workoutId)
        }
    }

    suspend fun finishWorkout(workoutId: Long): List<AchievedPrAlert> {
        return database.withTransaction {
            val beforePrs = personalRecordDao.getAllPersonalRecords()
            val details = workoutDao.getWorkoutWithDetails(workoutId) ?: return@withTransaction emptyList()
            val now = System.currentTimeMillis()
            workoutDao.updateWorkout(
                details.workout.copy(
                    status = WorkoutStatus.COMPLETED,
                    finishedAtMillis = details.workout.finishedAtMillis ?: now,
                    updatedAt = now
                )
            )
            val updatedPrs = recomputeAllPersonalRecordsInternal()
            PersonalRecordEngine.diffNewPersonalRecords(beforePrs, updatedPrs, workoutId)
        }
    }

    suspend fun deleteWorkout(workoutId: Long) {
        database.withTransaction {
            workoutDao.deleteWorkoutById(workoutId)
            recomputeAllPersonalRecordsInternal()
        }
    }

    suspend fun findPreviousExerciseRecord(
        exerciseId: Long?,
        exerciseName: String,
        excludeWorkoutId: Long
    ): PreviousExerciseRecord? {
        return findPreviousExerciseRecordInternal(
            exerciseId = exerciseId,
            normalizedName = ExerciseEntity.normalizeExerciseName(exerciseName),
            excludeWorkoutId = excludeWorkoutId
        )
    }

    suspend fun recomputeAllPersonalRecords(): List<PersonalRecordEntity> {
        return database.withTransaction {
            recomputeAllPersonalRecordsInternal()
        }
    }

    private suspend fun findPreviousExerciseRecordInternal(
        exerciseId: Long?,
        normalizedName: String,
        excludeWorkoutId: Long
    ): PreviousExerciseRecord? {
        val currentWorkout = workoutDao.getWorkoutWithDetails(excludeWorkoutId)?.workout
        val completed = workoutDao.getCompletedWorkoutsWithDetails()
            .filter { w ->
                w.workout.id != excludeWorkoutId &&
                    (currentWorkout == null ||
                        w.workout.dateEpochDay < currentWorkout.dateEpochDay ||
                        (w.workout.dateEpochDay == currentWorkout.dateEpochDay &&
                            w.workout.startedAtMillis < currentWorkout.startedAtMillis))
            }

        for (workout in completed) {
            val match = workout.orderedExercises.firstOrNull { we ->
                (exerciseId != null && we.workoutExercise.exerciseId == exerciseId) ||
                    ExerciseEntity.normalizeExerciseName(we.workoutExercise.exerciseNameSnapshot) == normalizedName
            }
            if (match != null) {
                return PreviousExerciseRecord(
                    workoutId = workout.workout.id,
                    workoutDateEpochDay = workout.workout.dateEpochDay,
                    exerciseWithSets = match
                )
            }
        }
        return null
    }

    private suspend fun insertCopiedSet(
        workoutExerciseId: Long,
        setNumber: Int,
        source: SetWithStages
    ): Long {
        val newSetId = workoutDao.insertSet(
            source.set.copy(
                id = 0,
                workoutExerciseId = workoutExerciseId,
                setNumber = setNumber,
                isCompleted = true,
                createdAt = System.currentTimeMillis()
            )
        )
        if (source.set.setType == SetType.DROP_SET && source.stages.isNotEmpty()) {
            workoutDao.insertDropSetStages(
                source.orderedStages.map { st ->
                    st.copy(id = 0, setId = newSetId)
                }
            )
        }
        return newSetId
    }

    private suspend fun touchWorkout(workoutId: Long) {
        val existing = workoutDao.getWorkoutWithDetails(workoutId)?.workout ?: return
        workoutDao.updateWorkout(existing.copy(updatedAt = System.currentTimeMillis()))
    }

    private suspend fun recomputePersonalRecordsIfCompleted(workoutId: Long) {
        val w = workoutDao.getWorkoutWithDetails(workoutId)?.workout ?: return
        if (w.status == WorkoutStatus.COMPLETED) {
            recomputeAllPersonalRecordsInternal()
        }
    }

    private suspend fun recomputeAllPersonalRecordsInternal(): List<PersonalRecordEntity> {
        val settings = userSettingsDao.getSettings()
        val mode = settings?.dumbbellVolumeMode ?: DumbbellVolumeMode.SINGLE_AS_ENTERED
        val bwKg = settings?.bodyweightKg
        val allWorkouts = workoutDao.getAllWorkoutsWithDetails()
        val computed = PersonalRecordEngine.computeAllPersonalRecords(allWorkouts, mode, bwKg)
        personalRecordDao.deleteAll()
        personalRecordDao.insertAll(computed)
        return computed
    }
}
