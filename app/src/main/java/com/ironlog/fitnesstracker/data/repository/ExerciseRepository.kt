package com.ironlog.fitnesstracker.data.repository

import com.ironlog.fitnesstracker.data.local.dao.ExerciseDao
import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.MuscleGroup
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

sealed interface CreateExerciseResult {
    data class Created(val exercise: ExerciseEntity) : CreateExerciseResult
    data class Duplicate(val existing: ExerciseEntity) : CreateExerciseResult
    data class Invalid(val reason: String) : CreateExerciseResult
}

@Singleton
class ExerciseRepository @Inject constructor(
    private val exerciseDao: ExerciseDao
) {
    fun observeActiveExercises(): Flow<List<ExerciseEntity>> = exerciseDao.observeActiveExercises()

    suspend fun getAllExercises(): List<ExerciseEntity> = exerciseDao.getAllExercises()

    suspend fun getById(id: Long): ExerciseEntity? = exerciseDao.getById(id)

    suspend fun createExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: EquipmentType,
        category: WorkoutCategory,
        loadType: ExerciseLoadType,
        primaryMuscles: List<TargetMuscle> = TargetMuscle.defaultForGroup(muscleGroup),
        secondaryMuscles: List<TargetMuscle> = emptyList(),
        notes: String = "",
        isCustom: Boolean = true
    ): CreateExerciseResult {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) {
            return CreateExerciseResult.Invalid("Exercise name cannot be empty.")
        }
        val effectivePrimary = primaryMuscles.distinct().ifEmpty { TargetMuscle.defaultForGroup(muscleGroup) }
        val effectiveSecondary = secondaryMuscles.distinct().filterNot { it in effectivePrimary }
        val normalized = ExerciseEntity.normalizeExerciseName(cleaned)
        val duplicate = exerciseDao.findByNormalizedNameAndCategory(normalized, category)
        if (duplicate != null) {
            if (duplicate.isArchived) {
                val restored = duplicate.copy(
                    name = cleaned,
                    muscleGroup = muscleGroup,
                    equipment = equipment,
                    loadType = loadType,
                    primaryMuscles = effectivePrimary,
                    secondaryMuscles = effectiveSecondary,
                    notes = notes.trim(),
                    isArchived = false,
                    updatedAt = System.currentTimeMillis()
                )
                exerciseDao.update(restored)
                return CreateExerciseResult.Created(restored)
            }
            return CreateExerciseResult.Duplicate(duplicate)
        }

        val now = System.currentTimeMillis()
        val entity = ExerciseEntity(
            name = cleaned,
            normalizedName = normalized,
            muscleGroup = muscleGroup,
            equipment = equipment,
            category = category,
            loadType = loadType,
            isCustom = isCustom,
            notes = notes.trim(),
            createdAt = now,
            updatedAt = now,
            primaryMuscles = effectivePrimary,
            secondaryMuscles = effectiveSecondary
        )
        val id = exerciseDao.insert(entity)
        return CreateExerciseResult.Created(entity.copy(id = id))
    }

    suspend fun updateExercise(exercise: ExerciseEntity): Result<Unit> {
        val cleaned = exercise.name.trim()
        if (cleaned.isEmpty()) {
            return Result.failure(IllegalArgumentException("Exercise name cannot be empty."))
        }
        val normalized = ExerciseEntity.normalizeExerciseName(cleaned)
        val existing = exerciseDao.findByNormalizedNameAndCategory(normalized, exercise.category)
        if (existing != null && existing.id != exercise.id) {
            return Result.failure(IllegalStateException("An exercise with the same name and category already exists."))
        }
        val effectivePrimary = exercise.primaryMuscles.distinct().ifEmpty { TargetMuscle.defaultForGroup(exercise.muscleGroup) }
        val effectiveSecondary = exercise.secondaryMuscles.distinct().filterNot { it in effectivePrimary }
        exerciseDao.update(
            exercise.copy(
                name = cleaned,
                normalizedName = normalized,
                primaryMuscles = effectivePrimary,
                secondaryMuscles = effectiveSecondary,
                updatedAt = System.currentTimeMillis()
            )
        )
        return Result.success(Unit)
    }

    suspend fun archiveExercise(id: Long) {
        exerciseDao.setArchived(id, archived = true)
    }
}
