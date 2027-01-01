package com.ironlog.fitnesstracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ironlog.fitnesstracker.data.local.entity.DropSetStageEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseSetEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Transaction
    @Query("SELECT * FROM workouts ORDER BY dateEpochDay DESC, startedAtMillis DESC")
    fun observeAllWorkoutsWithDetails(): Flow<List<WorkoutWithExercises>>

    @Transaction
    @Query("SELECT * FROM workouts WHERE status = :status ORDER BY dateEpochDay DESC, startedAtMillis DESC")
    fun observeWorkoutsByStatus(status: WorkoutStatus): Flow<List<WorkoutWithExercises>>

    @Transaction
    @Query("SELECT * FROM workouts WHERE status = 'IN_PROGRESS' ORDER BY startedAtMillis DESC LIMIT 1")
    fun observeActiveWorkout(): Flow<WorkoutWithExercises?>

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :workoutId LIMIT 1")
    fun observeWorkoutById(workoutId: Long): Flow<WorkoutWithExercises?>

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :workoutId LIMIT 1")
    suspend fun getWorkoutWithDetails(workoutId: Long): WorkoutWithExercises?

    @Transaction
    @Query("SELECT * FROM workouts ORDER BY dateEpochDay DESC, startedAtMillis DESC")
    suspend fun getAllWorkoutsWithDetails(): List<WorkoutWithExercises>

    @Transaction
    @Query("SELECT * FROM workouts WHERE status = 'COMPLETED' ORDER BY dateEpochDay DESC, startedAtMillis DESC")
    suspend fun getCompletedWorkoutsWithDetails(): List<WorkoutWithExercises>

    @Transaction
    @Query("SELECT * FROM workouts WHERE status = 'COMPLETED' ORDER BY dateEpochDay DESC, startedAtMillis DESC LIMIT 1")
    suspend fun getLastCompletedWorkout(): WorkoutWithExercises?

    @Query("SELECT COUNT(*) FROM workouts")
    suspend fun countAllWorkouts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Update
    suspend fun updateWorkout(workout: WorkoutEntity)

    @Query("DELETE FROM workouts WHERE id = :workoutId")
    suspend fun deleteWorkoutById(workoutId: Long)

    @Query("DELETE FROM workouts")
    suspend fun deleteAllWorkouts()

    // WorkoutExercise operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutExercise(workoutExercise: WorkoutExerciseEntity): Long

    @Update
    suspend fun updateWorkoutExercise(workoutExercise: WorkoutExerciseEntity)

    @Query("SELECT * FROM workout_exercises WHERE id = :id LIMIT 1")
    suspend fun getWorkoutExerciseById(id: Long): WorkoutExerciseEntity?

    @Query("SELECT * FROM workout_exercises WHERE workoutId = :workoutId ORDER BY orderIndex ASC")
    suspend fun getWorkoutExercisesForWorkout(workoutId: Long): List<WorkoutExerciseEntity>

    @Query("DELETE FROM workout_exercises WHERE id = :id")
    suspend fun deleteWorkoutExerciseById(id: Long)

    @Query("SELECT COALESCE(MAX(orderIndex), -1) FROM workout_exercises WHERE workoutId = :workoutId")
    suspend fun getMaxExerciseOrderIndex(workoutId: Long): Int

    // ExerciseSet operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: ExerciseSetEntity): Long

    @Update
    suspend fun updateSet(set: ExerciseSetEntity)

    @Query("SELECT * FROM exercise_sets WHERE id = :setId LIMIT 1")
    suspend fun getSetById(setId: Long): ExerciseSetEntity?

    @Query("SELECT * FROM exercise_sets WHERE workoutExerciseId = :workoutExerciseId ORDER BY setNumber ASC")
    suspend fun getSetsForWorkoutExercise(workoutExerciseId: Long): List<ExerciseSetEntity>

    @Query("DELETE FROM exercise_sets WHERE id = :setId")
    suspend fun deleteSetById(setId: Long)

    @Query("SELECT COALESCE(MAX(setNumber), 0) FROM exercise_sets WHERE workoutExerciseId = :workoutExerciseId")
    suspend fun getMaxSetNumber(workoutExerciseId: Long): Int

    // DropSetStage operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDropSetStage(stage: DropSetStageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDropSetStages(stages: List<DropSetStageEntity>)

    @Query("SELECT * FROM drop_set_stages WHERE setId = :setId ORDER BY stageOrder ASC")
    suspend fun getStagesForSet(setId: Long): List<DropSetStageEntity>

    @Query("DELETE FROM drop_set_stages WHERE setId = :setId")
    suspend fun deleteStagesForSet(setId: Long)

    // Raw table getters for full backup
    @Query("SELECT * FROM workouts ORDER BY id ASC")
    suspend fun getAllWorkoutEntities(): List<WorkoutEntity>

    @Query("SELECT * FROM workout_exercises ORDER BY id ASC")
    suspend fun getAllWorkoutExerciseEntities(): List<WorkoutExerciseEntity>

    @Update
    suspend fun updateWorkoutExercises(items: List<WorkoutExerciseEntity>)

    @Query("SELECT * FROM exercise_sets ORDER BY id ASC")
    suspend fun getAllSetEntities(): List<ExerciseSetEntity>

    @Query("SELECT * FROM drop_set_stages ORDER BY id ASC")
    suspend fun getAllDropSetStageEntities(): List<DropSetStageEntity>
}
