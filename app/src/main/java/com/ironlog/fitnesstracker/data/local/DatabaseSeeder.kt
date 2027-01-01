package com.ironlog.fitnesstracker.data.local

import androidx.room.withTransaction
import com.ironlog.fitnesstracker.data.local.entity.DropSetStageEntity
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseSetEntity
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.UserSettingsEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.entity.WorkoutEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus
import com.ironlog.fitnesstracker.domain.engine.PersonalRecordEngine
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Seeds the offline SQLite database on first launch with:
 * 1. Core Push / Pull / Leg & Abs exercise library with full primary/secondary anatomical muscles.
 * 2. Real historical workout sessions:
 *    - December 18, 2026 – Pull
 *    - December 20, 2026 – Push
 * 3. Initial Personal Records computed deterministically from the seeded sessions.
 */
@Singleton
class DatabaseSeeder @Inject constructor(
    private val database: AppDatabase
) {
    suspend fun ensureSeeded() {
        val settingsDao = database.userSettingsDao()
        val existingSettings = settingsDao.getSettings()
        if (existingSettings?.isSeedInitialized == true) {
            ensureNewBuiltInExercisesPresent()
            return
        }

        database.withTransaction {
            val currentSettings = settingsDao.getSettings()
            if (currentSettings?.isSeedInitialized == true) return@withTransaction

            val exerciseDao = database.exerciseDao()
            val workoutDao = database.workoutDao()
            val prDao = database.personalRecordDao()

            // Guard: if user already restored data before seeding ran, don't overwrite
            if (exerciseDao.countAll() > 0 || workoutDao.countAllWorkouts() > 0) {
                settingsDao.upsert((currentSettings ?: UserSettingsEntity()).copy(isSeedInitialized = true))
                return@withTransaction
            }

            val seedTime = LocalDate.of(2026, 12, 18)
                .atTime(18, 0)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()

            val byName = mutableMapOf<String, ExerciseEntity>()
            for (spec in ExerciseMuscleCatalog.BUILT_IN_EXERCISES) {
                val entity = ExerciseEntity(
                    name = spec.name,
                    normalizedName = spec.normalizedName,
                    muscleGroup = spec.muscleGroup,
                    equipment = spec.equipment,
                    category = spec.category,
                    loadType = spec.loadType,
                    isCustom = false,
                    notes = spec.notes,
                    createdAt = seedTime,
                    updatedAt = seedTime,
                    primaryMuscles = spec.primaryMuscles,
                    secondaryMuscles = spec.secondaryMuscles
                )
                val id = exerciseDao.insert(entity)
                byName[spec.name] = entity.copy(id = id)
            }

            fun req(name: String): ExerciseEntity =
                byName[name] ?: error("Missing seeded exercise: $name")

            // =========================================================================
            // WORKOUT 1: December 18, 2026 – Pull
            // =========================================================================
            val dec18Date = LocalDate.of(2026, 12, 18)
            val dec18Start = dec18Date.atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val dec18End = dec18Date.atTime(19, 10).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

            val pullWorkoutId = workoutDao.insertWorkout(
                WorkoutEntity(
                    dateEpochDay = dec18Date.toEpochDay(),
                    startedAtMillis = dec18Start,
                    finishedAtMillis = dec18End,
                    category = WorkoutCategory.PULL,
                    status = WorkoutStatus.COMPLETED,
                    notes = "Initial logged Pull session.",
                    createdAt = dec18Start,
                    updatedAt = dec18End
                )
            )

            suspend fun addWe(
                workoutId: Long,
                ex: ExerciseEntity,
                order: Int,
                notes: String = "",
                noRecord: Boolean = false
            ): Long = workoutDao.insertWorkoutExercise(
                WorkoutExerciseEntity(
                    workoutId = workoutId,
                    exerciseId = ex.id,
                    exerciseNameSnapshot = ex.name,
                    muscleGroupSnapshot = ex.muscleGroup,
                    equipmentSnapshot = ex.equipment,
                    loadTypeSnapshot = ex.loadType,
                    orderIndex = order,
                    notes = notes,
                    hasNoPerformanceRecord = noRecord,
                    primaryMusclesSnapshot = ex.effectivePrimaryMuscles,
                    secondaryMusclesSnapshot = ex.secondaryMuscles
                )
            )

            // 1. Pull-ups: 12, 12, 11 reps (bodyweight)
            val wePullUps = addWe(pullWorkoutId, req("Pull-ups"), 0)
            listOf(12, 12, 11).forEachIndexed { idx, reps ->
                workoutDao.insertSet(
                    ExerciseSetEntity(
                        workoutExerciseId = wePullUps,
                        setNumber = idx + 1,
                        setType = SetType.BODYWEIGHT,
                        weightKg = null,
                        additionalWeightKg = null,
                        reps = reps,
                        createdAt = dec18Start + idx * 120_000L
                    )
                )
            }

            // 2. Seated Row: 40x12, 40x12, 45x10
            val weSeatedRow = addWe(pullWorkoutId, req("Seated Row"), 1)
            listOf(40.0 to 12, 40.0 to 12, 45.0 to 10).forEachIndexed { idx, (w, r) ->
                workoutDao.insertSet(
                    ExerciseSetEntity(
                        workoutExerciseId = weSeatedRow,
                        setNumber = idx + 1,
                        setType = SetType.NORMAL,
                        weightKg = w,
                        reps = r,
                        createdAt = dec18Start + (idx + 3) * 120_000L
                    )
                )
            }

            // 3. Cable Pullover: First attempt. Form was not satisfactory. No performance record.
            addWe(
                workoutId = pullWorkoutId,
                ex = req("Cable Pullover"),
                order = 2,
                notes = "First attempt. Form was not satisfactory. No performance record.",
                noRecord = true
            )

            // 4. Face Pull: 57.5x11, 57.5x11, 57.5x10
            val weFacePull = addWe(pullWorkoutId, req("Face Pull"), 3)
            listOf(57.5 to 11, 57.5 to 11, 57.5 to 10).forEachIndexed { idx, (w, r) ->
                workoutDao.insertSet(
                    ExerciseSetEntity(
                        workoutExerciseId = weFacePull,
                        setNumber = idx + 1,
                        setType = SetType.NORMAL,
                        weightKg = w,
                        reps = r,
                        createdAt = dec18Start + (idx + 7) * 120_000L
                    )
                )
            }

            // 5. Z-Bar Biceps Curl: 25x12, 30x8, 35x4 -> Drop set 25x5 (continuation of Set 3)
            val weZBar = addWe(pullWorkoutId, req("Z-Bar Biceps Curl"), 4)
            workoutDao.insertSet(
                ExerciseSetEntity(
                    workoutExerciseId = weZBar,
                    setNumber = 1,
                    setType = SetType.NORMAL,
                    weightKg = 25.0,
                    reps = 12,
                    createdAt = dec18Start + 10 * 120_000L
                )
            )
            workoutDao.insertSet(
                ExerciseSetEntity(
                    workoutExerciseId = weZBar,
                    setNumber = 2,
                    setType = SetType.NORMAL,
                    weightKg = 30.0,
                    reps = 8,
                    createdAt = dec18Start + 11 * 120_000L
                )
            )
            val zBarDropSetId = workoutDao.insertSet(
                ExerciseSetEntity(
                    workoutExerciseId = weZBar,
                    setNumber = 3,
                    setType = SetType.DROP_SET,
                    weightKg = 35.0,
                    reps = 4,
                    createdAt = dec18Start + 12 * 120_000L
                )
            )
            workoutDao.insertDropSetStages(
                listOf(
                    DropSetStageEntity(setId = zBarDropSetId, stageOrder = 1, weightKg = 35.0, reps = 4),
                    DropSetStageEntity(setId = zBarDropSetId, stageOrder = 2, weightKg = 25.0, reps = 5)
                )
            )

            // 6. Cable Hammer Curl: Approximately 45 kg. Future records will use dumbbells.
            val weCableHammer = addWe(
                workoutId = pullWorkoutId,
                ex = req("Cable Hammer Curl"),
                order = 5,
                notes = "Approximately 45 kg. Future records will use dumbbells."
            )
            workoutDao.insertSet(
                ExerciseSetEntity(
                    workoutExerciseId = weCableHammer,
                    setNumber = 1,
                    setType = SetType.NORMAL,
                    weightKg = 45.0,
                    reps = null,
                    isApproximate = true,
                    notes = "Approximately 45 kg; reps not logged.",
                    createdAt = dec18Start + 14 * 120_000L
                )
            )

            // =========================================================================
            // WORKOUT 2: December 20, 2026 – Push
            // =========================================================================
            val dec20Date = LocalDate.of(2026, 12, 20)
            val dec20Start = dec20Date.atTime(17, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val dec20End = dec20Date.atTime(18, 45).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

            val pushWorkoutId = workoutDao.insertWorkout(
                WorkoutEntity(
                    dateEpochDay = dec20Date.toEpochDay(),
                    startedAtMillis = dec20Start,
                    finishedAtMillis = dec20End,
                    category = WorkoutCategory.PUSH,
                    status = WorkoutStatus.COMPLETED,
                    notes = "Initial logged Push session.",
                    createdAt = dec20Start,
                    updatedAt = dec20End
                )
            )

            // 1. Chest Press: 110x10, 120x8, 130x6
            val weChestPress = addWe(pushWorkoutId, req("Chest Press"), 0)
            listOf(110.0 to 10, 120.0 to 8, 130.0 to 6).forEachIndexed { idx, (w, r) ->
                workoutDao.insertSet(
                    ExerciseSetEntity(
                        workoutExerciseId = weChestPress,
                        setNumber = idx + 1,
                        setType = SetType.NORMAL,
                        weightKg = w,
                        reps = r,
                        createdAt = dec20Start + idx * 120_000L
                    )
                )
            }

            // 2. Dumbbell Shoulder Press (Single DB): 15x9, 17.5x9, 17.5x13
            val weShoulderPress = addWe(pushWorkoutId, req("Dumbbell Shoulder Press"), 1)
            listOf(15.0 to 9, 17.5 to 9, 17.5 to 13).forEachIndexed { idx, (w, r) ->
                workoutDao.insertSet(
                    ExerciseSetEntity(
                        workoutExerciseId = weShoulderPress,
                        setNumber = idx + 1,
                        setType = SetType.NORMAL,
                        weightKg = w,
                        reps = r,
                        createdAt = dec20Start + (idx + 3) * 120_000L
                    )
                )
            }

            // 3. Lateral Raise (Single DB): 7.5x12, 7.5x13, 7.5x15
            val weLateralRaise = addWe(pushWorkoutId, req("Lateral Raise"), 2)
            listOf(7.5 to 12, 7.5 to 13, 7.5 to 15).forEachIndexed { idx, (w, r) ->
                workoutDao.insertSet(
                    ExerciseSetEntity(
                        workoutExerciseId = weLateralRaise,
                        setNumber = idx + 1,
                        setType = SetType.NORMAL,
                        weightKg = w,
                        reps = r,
                        createdAt = dec20Start + (idx + 6) * 120_000L
                    )
                )
            }

            // 4. Rear Delt Fly: 25x24; 40x20 -> 25 kg drop; 40x20 -> 25 kg drop
            val weRearDelt = addWe(pushWorkoutId, req("Rear Delt Fly"), 3)
            workoutDao.insertSet(
                ExerciseSetEntity(
                    workoutExerciseId = weRearDelt,
                    setNumber = 1,
                    setType = SetType.NORMAL,
                    weightKg = 25.0,
                    reps = 24,
                    createdAt = dec20Start + 9 * 120_000L
                )
            )
            listOf(2, 3).forEach { setNum ->
                val dropId = workoutDao.insertSet(
                    ExerciseSetEntity(
                        workoutExerciseId = weRearDelt,
                        setNumber = setNum,
                        setType = SetType.DROP_SET,
                        weightKg = 40.0,
                        reps = 20,
                        createdAt = dec20Start + (8 + setNum) * 120_000L
                    )
                )
                workoutDao.insertDropSetStages(
                    listOf(
                        DropSetStageEntity(setId = dropId, stageOrder = 1, weightKg = 40.0, reps = 20),
                        DropSetStageEntity(setId = dropId, stageOrder = 2, weightKg = 25.0, reps = null)
                    )
                )
            }

            // 5. Back Triceps: 30x15, 45x14
            val weBackTriceps = addWe(pushWorkoutId, req("Back Triceps"), 4)
            listOf(30.0 to 15, 45.0 to 14).forEachIndexed { idx, (w, r) ->
                workoutDao.insertSet(
                    ExerciseSetEntity(
                        workoutExerciseId = weBackTriceps,
                        setNumber = idx + 1,
                        setType = SetType.NORMAL,
                        weightKg = w,
                        reps = r,
                        createdAt = dec20Start + (idx + 12) * 120_000L
                    )
                )
            }

            // 6. Triceps Pushdown: 45x12, 50x14
            val wePushdown = addWe(pushWorkoutId, req("Triceps Pushdown"), 5)
            listOf(45.0 to 12, 50.0 to 14).forEachIndexed { idx, (w, r) ->
                workoutDao.insertSet(
                    ExerciseSetEntity(
                        workoutExerciseId = wePushdown,
                        setNumber = idx + 1,
                        setType = SetType.NORMAL,
                        weightKg = w,
                        reps = r,
                        createdAt = dec20Start + (idx + 14) * 120_000L
                    )
                )
            }

            // Compute initial Personal Records from seeded workouts
            val seededWorkouts = workoutDao.getAllWorkoutsWithDetails()
            val initialPrs = PersonalRecordEngine.computeAllPersonalRecords(
                workouts = seededWorkouts,
                dumbbellVolumeMode = DumbbellVolumeMode.SINGLE_AS_ENTERED
            )
            prDao.deleteAll()
            prDao.insertAll(initialPrs)

            // Persist initialized settings
            settingsDao.upsert(
                UserSettingsEntity(
                    id = 1,
                    weightIncrementKg = 2.5,
                    fineWeightIncrementKg = 1.25,
                    dumbbellVolumeMode = DumbbellVolumeMode.SINGLE_AS_ENTERED,
                    isSeedInitialized = true
                )
            )
        }
    }

    private suspend fun ensureNewBuiltInExercisesPresent() {
        val exerciseDao = database.exerciseDao()
        val now = System.currentTimeMillis()

        // v1.5.6 in-place correction: rename v1.5.5 "Seated Cable Row (Lower Back)" -> "Seated Cable Row (Low Pull / Lats)"
        // and update its anatomical primary/secondary muscles without losing any logged history.
        val lowPullSpec = ExerciseMuscleCatalog.findSpec("Seated Cable Row (Low Pull / Lats)")
        if (lowPullSpec != null) {
            val legacyRow = exerciseDao.findByNormalizedNameAndCategory(
                ExerciseEntity.normalizeExerciseName("Seated Cable Row (Lower Back)"),
                WorkoutCategory.PULL
            )
            val updatedRow = exerciseDao.findByNormalizedNameAndCategory(
                lowPullSpec.normalizedName,
                WorkoutCategory.PULL
            )
            if (legacyRow != null && !legacyRow.isCustom && updatedRow == null) {
                runCatching {
                    exerciseDao.update(
                        legacyRow.copy(
                            name = lowPullSpec.name,
                            normalizedName = lowPullSpec.normalizedName,
                            primaryMuscles = lowPullSpec.primaryMuscles,
                            secondaryMuscles = lowPullSpec.secondaryMuscles,
                            notes = lowPullSpec.notes,
                            updatedAt = now
                        )
                    )
                }
            }
        }

        // v1.6.0 ONE-TIME in-place migration: rename existing "Cable Chest Fly" -> "Machine Chest Fly (Pec Deck)"
        // along with all historical workout_exercises & PR snapshots, so old machine-fly sessions become Machine Chest Fly,
        // and the loop below inserts a fresh "Cable Chest Fly" as a brand-new exercise.
        val workoutDao = database.workoutDao()
        val prDao = database.personalRecordDao()
        val machineFlySpec = ExerciseMuscleCatalog.findSpec("Machine Chest Fly (Pec Deck)")
        if (machineFlySpec != null) {
            val existingMachineFly = exerciseDao.findByNormalizedNameAndCategory(
                machineFlySpec.normalizedName,
                WorkoutCategory.PUSH
            )
            val existingCableFly = exerciseDao.findByNormalizedNameAndCategory(
                ExerciseEntity.normalizeExerciseName("Cable Chest Fly"),
                WorkoutCategory.PUSH
            )
            if (existingMachineFly == null && existingCableFly != null && !existingCableFly.isCustom) {
                runCatching {
                    exerciseDao.update(
                        existingCableFly.copy(
                            name = machineFlySpec.name,
                            normalizedName = machineFlySpec.normalizedName,
                            equipment = machineFlySpec.equipment,
                            primaryMuscles = machineFlySpec.primaryMuscles,
                            secondaryMuscles = machineFlySpec.secondaryMuscles,
                            notes = machineFlySpec.notes,
                            updatedAt = now
                        )
                    )
                    val allWe = workoutDao.getAllWorkoutExerciseEntities()
                    val cableNorm = ExerciseEntity.normalizeExerciseName("Cable Chest Fly")
                    val flyHistoryToUpdate = allWe.filter {
                        it.exerciseId == existingCableFly.id ||
                            ExerciseEntity.normalizeExerciseName(it.exerciseNameSnapshot) == cableNorm
                    }.map {
                        it.copy(
                            exerciseNameSnapshot = machineFlySpec.name,
                            equipmentSnapshot = machineFlySpec.equipment,
                            primaryMusclesSnapshot = machineFlySpec.primaryMuscles,
                            secondaryMusclesSnapshot = machineFlySpec.secondaryMuscles
                        )
                    }
                    if (flyHistoryToUpdate.isNotEmpty()) {
                        workoutDao.updateWorkoutExercises(flyHistoryToUpdate)
                    }
                    prDao.updateExerciseNameSnapshot(existingCableFly.id, machineFlySpec.name)
                }
            }
        }

        // v1.5.6 & v1.5.10 & v1.6.0 anatomical corrections: keep built-in catalog AND historical
        // workout_exercises snapshots aligned so Muscle Anatomy reflects newly added secondary muscles
        // (e.g. LOWER_CHEST on Chest Press / Barbell Bench Press, LOWER_BACK on Seated Row).
        val specsToSyncMuscles = listOf(
            "Seated Row" to WorkoutCategory.PULL,
            "Chest Press" to WorkoutCategory.PUSH,
            "Barbell Bench Press" to WorkoutCategory.PUSH
        )
        val allHistoricalWe = runCatching { workoutDao.getAllWorkoutExerciseEntities() }.getOrDefault(emptyList())
        val historicalUpdates = mutableListOf<WorkoutExerciseEntity>()
        for ((exerciseName, cat) in specsToSyncMuscles) {
            val catalogSpec = ExerciseMuscleCatalog.findSpec(exerciseName) ?: continue
            val existingRow = exerciseDao.findByNormalizedNameAndCategory(catalogSpec.normalizedName, cat)
            if (existingRow != null && !existingRow.isCustom &&
                (existingRow.primaryMuscles != catalogSpec.primaryMuscles ||
                    existingRow.secondaryMuscles != catalogSpec.secondaryMuscles)
            ) {
                runCatching {
                    exerciseDao.update(
                        existingRow.copy(
                            primaryMuscles = catalogSpec.primaryMuscles,
                            secondaryMuscles = catalogSpec.secondaryMuscles,
                            updatedAt = now
                        )
                    )
                }
            }
            for (we in allHistoricalWe) {
                val matches = (existingRow != null && we.exerciseId == existingRow.id) ||
                    ExerciseEntity.normalizeExerciseName(we.exerciseNameSnapshot) == catalogSpec.normalizedName
                if (matches &&
                    (we.primaryMusclesSnapshot != catalogSpec.primaryMuscles ||
                        we.secondaryMusclesSnapshot != catalogSpec.secondaryMuscles)
                ) {
                    historicalUpdates.add(
                        we.copy(
                            primaryMusclesSnapshot = catalogSpec.primaryMuscles,
                            secondaryMusclesSnapshot = catalogSpec.secondaryMuscles
                        )
                    )
                }
            }
        }
        if (historicalUpdates.isNotEmpty()) {
            runCatching { workoutDao.updateWorkoutExercises(historicalUpdates) }
        }

        for (spec in ExerciseMuscleCatalog.BUILT_IN_EXERCISES) {
            val existing = exerciseDao.findByNormalizedNameAndCategory(spec.normalizedName, spec.category)
            if (existing == null) {
                runCatching {
                    exerciseDao.insert(
                        ExerciseEntity(
                            name = spec.name,
                            normalizedName = spec.normalizedName,
                            muscleGroup = spec.muscleGroup,
                            equipment = spec.equipment,
                            category = spec.category,
                            loadType = spec.loadType,
                            isCustom = false,
                            notes = spec.notes,
                            createdAt = now,
                            updatedAt = now,
                            primaryMuscles = spec.primaryMuscles,
                            secondaryMuscles = spec.secondaryMuscles
                        )
                    )
                }
            }
        }
    }
}
