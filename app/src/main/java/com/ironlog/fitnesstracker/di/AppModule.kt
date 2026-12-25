package com.ironlog.fitnesstracker.di

import android.content.Context
import androidx.room.Room
import com.ironlog.fitnesstracker.data.local.AppDatabase
import com.ironlog.fitnesstracker.data.local.DatabaseMigrations
import com.ironlog.fitnesstracker.data.local.dao.ExerciseDao
import com.ironlog.fitnesstracker.data.local.dao.PersonalRecordDao
import com.ironlog.fitnesstracker.data.local.dao.UserSettingsDao
import com.ironlog.fitnesstracker.data.local.dao.WorkoutDao
import com.ironlog.fitnesstracker.data.local.dao.WorkoutPlanDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .build()
    }

    @Provides
    fun provideExerciseDao(db: AppDatabase): ExerciseDao = db.exerciseDao()

    @Provides
    fun provideWorkoutDao(db: AppDatabase): WorkoutDao = db.workoutDao()

    @Provides
    fun providePersonalRecordDao(db: AppDatabase): PersonalRecordDao = db.personalRecordDao()

    @Provides
    fun provideUserSettingsDao(db: AppDatabase): UserSettingsDao = db.userSettingsDao()

    @Provides
    fun provideWorkoutPlanDao(db: AppDatabase): WorkoutPlanDao = db.workoutPlanDao()

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
}
