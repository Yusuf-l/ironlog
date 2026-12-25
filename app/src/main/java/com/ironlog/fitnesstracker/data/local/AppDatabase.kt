package com.ironlog.fitnesstracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.ironlog.fitnesstracker.data.local.dao.ExerciseDao
import com.ironlog.fitnesstracker.data.local.dao.PersonalRecordDao
import com.ironlog.fitnesstracker.data.local.dao.UserSettingsDao
import com.ironlog.fitnesstracker.data.local.dao.WorkoutDao
import com.ironlog.fitnesstracker.data.local.dao.WorkoutPlanDao
import com.ironlog.fitnesstracker.data.local.entity.DropSetStageEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseSetEntity
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordEntity
import com.ironlog.fitnesstracker.data.local.entity.UserSettingsEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutPlanEntity

@Database(
    entities = [
        ExerciseEntity::class,
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        ExerciseSetEntity::class,
        DropSetStageEntity::class,
        PersonalRecordEntity::class,
        UserSettingsEntity::class,
        WorkoutPlanEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun personalRecordDao(): PersonalRecordDao
    abstract fun userSettingsDao(): UserSettingsDao
    abstract fun workoutPlanDao(): WorkoutPlanDao

    companion object {
        const val DATABASE_NAME = "ironlog_fitness.db"
    }
}
