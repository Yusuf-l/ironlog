package com.ironlog.fitnesstracker.data.export

import androidx.room.withTransaction
import com.ironlog.fitnesstracker.data.local.AppDatabase
import com.ironlog.fitnesstracker.data.local.ExerciseMuscleCatalog
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.ImportConflictPolicy
import com.ironlog.fitnesstracker.data.local.entity.UserSettingsEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutEntity
import com.ironlog.fitnesstracker.domain.engine.PersonalRecordEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JsonBackupManager @Inject constructor(
    private val database: AppDatabase,
    private val json: Json
) {
    suspend fun createFullBackupJson(appVersion: String = "1.0.0"): String {
        val exerciseDao = database.exerciseDao()
        val workoutDao = database.workoutDao()
        val prDao = database.personalRecordDao()
        val settingsDao = database.userSettingsDao()

        val payload = IronLogBackupPayload(
            schemaVersion = IronLogBackupPayload.CURRENT_SCHEMA_VERSION,
            appVersion = appVersion,
            exportedAtIso = Instant.now().toString(),
            exercises = exerciseDao.getAllExercises(),
            workouts = workoutDao.getAllWorkoutEntities(),
            workoutExercises = workoutDao.getAllWorkoutExerciseEntities(),
            exerciseSets = workoutDao.getAllSetEntities(),
            dropSetStages = workoutDao.getAllDropSetStageEntities(),
            personalRecords = prDao.getAllPersonalRecords(),
            settings = settingsDao.getSettings()
        )
        return json.encodeToString(payload)
    }

    suspend fun createFilteredExportJson(
        range: ExportDateRange,
        appVersion: String = "1.0.0"
    ): String {
        val allWorkouts = database.workoutDao().getAllWorkoutEntities().filter { w ->
            (range.startEpochDay == null || w.dateEpochDay >= range.startEpochDay) &&
                (range.endEpochDay == null || w.dateEpochDay <= range.endEpochDay)
        }
        val workoutIds = allWorkouts.map { it.id }.toSet()
        val wes = database.workoutDao().getAllWorkoutExerciseEntities().filter { it.workoutId in workoutIds }
        val weIds = wes.map { it.id }.toSet()
        val sets = database.workoutDao().getAllSetEntities().filter { it.workoutExerciseId in weIds }
        val setIds = sets.map { it.id }.toSet()
        val stages = database.workoutDao().getAllDropSetStageEntities().filter { it.setId in setIds }
        val exercises = database.exerciseDao().getAllExercises()
        val prs = database.personalRecordDao().getAllPersonalRecords()
            .filter { it.workoutId == null || it.workoutId in workoutIds }

        val payload = IronLogBackupPayload(
            schemaVersion = IronLogBackupPayload.CURRENT_SCHEMA_VERSION,
            appVersion = appVersion,
            exportedAtIso = Instant.now().toString(),
            exercises = exercises,
            workouts = allWorkouts,
            workoutExercises = wes,
            exerciseSets = sets,
            dropSetStages = stages,
            personalRecords = prs,
            settings = database.userSettingsDao().getSettings()
        )
        return json.encodeToString(payload)
    }

    fun parseBackupJson(rawJson: String): Result<IronLogBackupPayload> {
        return runCatching {
            val payload = json.decodeFromString<IronLogBackupPayload>(rawJson)
            require(payload.schemaVersion in 1..IronLogBackupPayload.CURRENT_SCHEMA_VERSION) {
                "Unsupported backup schema version: ${payload.schemaVersion}"
            }
            payload
        }
    }

    suspend fun inspectBackup(payload: IronLogBackupPayload): BackupPreviewSummary {
        val existingWorkouts = database.workoutDao().getAllWorkoutEntities()
        val existingSignatures = existingWorkouts.map { workoutSignature(it) }.toSet()
        val conflicts = payload.workouts.count { workoutSignature(it) in existingSignatures }
        return BackupPreviewSummary(
            schemaVersion = payload.schemaVersion,
            exportedAtIso = payload.exportedAtIso,
            exerciseCount = payload.exercises.size,
            workoutCount = payload.workouts.size,
            setCount = payload.exerciseSets.size,
            dropStageCount = payload.dropSetStages.size,
            existingWorkoutCount = existingWorkouts.size,
            conflictingWorkoutCount = conflicts
        )
    }

    suspend fun restoreBackup(
        payload: IronLogBackupPayload,
        policy: ImportConflictPolicy
    ): RestoreSummary {
        return database.withTransaction {
            val exerciseDao = database.exerciseDao()
            val workoutDao = database.workoutDao()
            val prDao = database.personalRecordDao()
            val settingsDao = database.userSettingsDao()

            if (policy == ImportConflictPolicy.REPLACE_ALL) {
                prDao.deleteAll()
                workoutDao.deleteAllWorkouts()
                exerciseDao.deleteAll()
            }

            // 1. Reconcile exercises and build oldId -> newId map
            val existingExercises = exerciseDao.getAllExercises()
            val existingExByKey = existingExercises.associateBy {
                ExerciseEntity.normalizeExerciseName(it.name) to it.category
            }.toMutableMap()

            val exerciseIdMap = mutableMapOf<Long, Long>()
            var exercisesImported = 0

            for (incoming in payload.exercises) {
                val key = ExerciseEntity.normalizeExerciseName(incoming.name) to incoming.category
                val existing = existingExByKey[key]
                val enrichedPrimary = incoming.primaryMuscles.ifEmpty {
                    ExerciseMuscleCatalog.defaultPrimaryFor(incoming.name, incoming.muscleGroup)
                }
                val enrichedSecondary = incoming.secondaryMuscles.ifEmpty {
                    ExerciseMuscleCatalog.defaultSecondaryFor(incoming.name)
                }
                if (existing == null) {
                    val insertedId = exerciseDao.insert(
                        incoming.copy(
                            id = 0,
                            normalizedName = ExerciseEntity.normalizeExerciseName(incoming.name),
                            primaryMuscles = enrichedPrimary,
                            secondaryMuscles = enrichedSecondary
                        )
                    )
                    exerciseIdMap[incoming.id] = insertedId
                    existingExByKey[key] = incoming.copy(
                        id = insertedId,
                        primaryMuscles = enrichedPrimary,
                        secondaryMuscles = enrichedSecondary
                    )
                    exercisesImported++
                } else {
                    exerciseIdMap[incoming.id] = existing.id
                    if (policy == ImportConflictPolicy.UPDATE_MATCHING) {
                        exerciseDao.update(
                            existing.copy(
                                muscleGroup = incoming.muscleGroup,
                                equipment = incoming.equipment,
                                loadType = incoming.loadType,
                                primaryMuscles = enrichedPrimary,
                                secondaryMuscles = enrichedSecondary,
                                notes = incoming.notes.ifBlank { existing.notes },
                                isArchived = incoming.isArchived,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }
                }
            }

            // 2. Group child entities by parent IDs for fast relational reconstruction
            val weByWorkout = payload.workoutExercises.groupBy { it.workoutId }
            val setsByWe = payload.exerciseSets.groupBy { it.workoutExerciseId }
            val stagesBySet = payload.dropSetStages.groupBy { it.setId }

            val existingWorkouts = workoutDao.getAllWorkoutEntities()
            val existingBySignature = existingWorkouts.associateBy { workoutSignature(it) }

            var workoutsImported = 0
            var workoutsSkipped = 0
            var workoutsUpdated = 0
            var setsImported = 0

            for (incomingWorkout in payload.workouts) {
                val sig = workoutSignature(incomingWorkout)
                val existingMatch = existingBySignature[sig]

                if (existingMatch != null) {
                    when (policy) {
                        ImportConflictPolicy.SKIP_DUPLICATES -> {
                            workoutsSkipped++
                            continue
                        }
                        ImportConflictPolicy.UPDATE_MATCHING -> {
                            workoutDao.deleteWorkoutById(existingMatch.id)
                            workoutsUpdated++
                        }
                        ImportConflictPolicy.REPLACE_ALL -> {
                            // Already cleared above
                        }
                    }
                } else {
                    workoutsImported++
                }

                val newWorkoutId = workoutDao.insertWorkout(incomingWorkout.copy(id = 0))
                val incomingWes = weByWorkout[incomingWorkout.id].orEmpty().sortedBy { it.orderIndex }
                for (incomingWe in incomingWes) {
                    val mappedExerciseId = incomingWe.exerciseId?.let { exerciseIdMap[it] }
                    val wePrimary = incomingWe.primaryMusclesSnapshot.ifEmpty {
                        ExerciseMuscleCatalog.defaultPrimaryFor(
                            incomingWe.exerciseNameSnapshot,
                            incomingWe.muscleGroupSnapshot
                        )
                    }
                    val weSecondary = incomingWe.secondaryMusclesSnapshot.ifEmpty {
                        ExerciseMuscleCatalog.defaultSecondaryFor(incomingWe.exerciseNameSnapshot)
                    }
                    val newWeId = workoutDao.insertWorkoutExercise(
                        incomingWe.copy(
                            id = 0,
                            workoutId = newWorkoutId,
                            exerciseId = mappedExerciseId,
                            primaryMusclesSnapshot = wePrimary,
                            secondaryMusclesSnapshot = weSecondary
                        )
                    )
                    val incomingSets = setsByWe[incomingWe.id].orEmpty().sortedBy { it.setNumber }
                    for (incomingSet in incomingSets) {
                        val newSetId = workoutDao.insertSet(
                            incomingSet.copy(
                                id = 0,
                                workoutExerciseId = newWeId
                            )
                        )
                        setsImported++
                        val incomingStages = stagesBySet[incomingSet.id].orEmpty().sortedBy { it.stageOrder }
                        if (incomingStages.isNotEmpty()) {
                            workoutDao.insertDropSetStages(
                                incomingStages.map { st ->
                                    st.copy(id = 0, setId = newSetId)
                                }
                            )
                        }
                    }
                }
            }

            // 3. Restore settings if replacing all or not yet initialized
            val currentSettings = settingsDao.getSettings()
            val restoredSettings = when {
                policy == ImportConflictPolicy.REPLACE_ALL && payload.settings != null ->
                    payload.settings.copy(id = 1, isSeedInitialized = true)
                currentSettings == null ->
                    (payload.settings ?: UserSettingsEntity()).copy(id = 1, isSeedInitialized = true)
                else -> currentSettings.copy(isSeedInitialized = true)
            }
            settingsDao.upsert(restoredSettings)

            // 4. Recompute PRs cleanly from the final restored dataset
            val allWorkouts = workoutDao.getAllWorkoutsWithDetails()
            val recomputedPrs = PersonalRecordEngine.computeAllPersonalRecords(
                workouts = allWorkouts,
                dumbbellVolumeMode = restoredSettings.dumbbellVolumeMode
            )
            prDao.deleteAll()
            prDao.insertAll(recomputedPrs)

            RestoreSummary(
                exercisesImported = exercisesImported,
                workoutsImported = workoutsImported,
                workoutsSkipped = workoutsSkipped,
                workoutsUpdated = workoutsUpdated,
                setsImported = setsImported
            )
        }
    }

    private fun workoutSignature(workout: WorkoutEntity): String {
        return "${workout.dateEpochDay}|${workout.category.name}|${workout.startedAtMillis}"
    }
}
