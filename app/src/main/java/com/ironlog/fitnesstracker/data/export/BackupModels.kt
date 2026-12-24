package com.ironlog.fitnesstracker.data.export

import com.ironlog.fitnesstracker.data.local.entity.DropSetStageEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseSetEntity
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordEntity
import com.ironlog.fitnesstracker.data.local.entity.UserSettingsEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutExerciseEntity
import kotlinx.serialization.Serializable

@Serializable
data class IronLogBackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val appVersion: String = "1.0.0",
    val exportedAtIso: String,
    val exercises: List<ExerciseEntity>,
    val workouts: List<WorkoutEntity>,
    val workoutExercises: List<WorkoutExerciseEntity>,
    val exerciseSets: List<ExerciseSetEntity>,
    val dropSetStages: List<DropSetStageEntity>,
    val personalRecords: List<PersonalRecordEntity> = emptyList(),
    val settings: UserSettingsEntity? = null
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
    }
}

data class BackupPreviewSummary(
    val schemaVersion: Int,
    val exportedAtIso: String,
    val exerciseCount: Int,
    val workoutCount: Int,
    val setCount: Int,
    val dropStageCount: Int,
    val existingWorkoutCount: Int,
    val conflictingWorkoutCount: Int
)

data class RestoreSummary(
    val exercisesImported: Int,
    val workoutsImported: Int,
    val workoutsSkipped: Int,
    val workoutsUpdated: Int,
    val setsImported: Int
)

enum class PdfReportPeriod(val label: String) {
    MONTHLY("Monthly Report"),
    YEARLY("Yearly Report"),
    CUSTOM_RANGE("Custom Range Report")
}

data class ExportDateRange(
    val startEpochDay: Long?,
    val endEpochDay: Long?
)
