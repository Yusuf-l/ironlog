package com.ironlog.fitnesstracker.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ironlog.fitnesstracker.data.local.entity.MuscleGroup
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle

/**
 * Explicit Room migration registry.
 * Preserves 100% of existing workouts, sets, drop-set stages, notes, custom exercises, and PRs.
 */
object DatabaseMigrations {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Add primary & secondary muscle columns non-destructively
            db.execSQL("ALTER TABLE exercises ADD COLUMN primaryMuscles TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE exercises ADD COLUMN secondaryMuscles TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE workout_exercises ADD COLUMN primaryMusclesSnapshot TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE workout_exercises ADD COLUMN secondaryMusclesSnapshot TEXT NOT NULL DEFAULT ''")

            // 2. Rename legacy "Overhead Triceps Extension" -> "Overhead Cable Triceps Extension" if not already present
            db.execSQL(
                """
                UPDATE exercises
                SET name = 'Overhead Cable Triceps Extension',
                    normalizedName = 'overhead cable triceps extension',
                    notes = CASE WHEN notes = '' THEN 'Facing away from cable stack, overhead pull' ELSE notes END
                WHERE normalizedName = 'overhead triceps extension'
                  AND category = 'PUSH'
                  AND NOT EXISTS (
                      SELECT 1 FROM exercises
                      WHERE normalizedName = 'overhead cable triceps extension' AND category = 'PUSH'
                  )
                """.trimIndent()
            )

            // 3. Backfill detailed anatomical muscles on all existing exercises (built-in + custom fallback)
            val exerciseCursor = db.query("SELECT id, name, muscleGroup FROM exercises")
            exerciseCursor.use { c ->
                val updates = mutableListOf<Triple<Long, String, String>>()
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val name = c.getString(1)
                    val group = runCatching { MuscleGroup.valueOf(c.getString(2)) }
                        .getOrDefault(MuscleGroup.FULL_BODY)
                    val primary = ExerciseMuscleCatalog.defaultPrimaryFor(name, group)
                    val secondary = ExerciseMuscleCatalog.defaultSecondaryFor(name)
                    updates.add(
                        Triple(
                            id,
                            ExerciseMuscleCatalog.encodeMuscles(primary),
                            ExerciseMuscleCatalog.encodeMuscles(secondary)
                        )
                    )
                }
                for ((id, p, s) in updates) {
                    db.execSQL(
                        "UPDATE exercises SET primaryMuscles = ?, secondaryMuscles = ? WHERE id = ?",
                        arrayOf<Any>(p, s, id)
                    )
                }
            }

            // 4. Backfill detailed anatomical snapshots on all existing historical workout_exercises
            val weCursor = db.query("SELECT id, exerciseNameSnapshot, muscleGroupSnapshot FROM workout_exercises")
            weCursor.use { c ->
                val updates = mutableListOf<Triple<Long, String, String>>()
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val name = c.getString(1)
                    val group = runCatching { MuscleGroup.valueOf(c.getString(2)) }
                        .getOrDefault(MuscleGroup.FULL_BODY)
                    val primary = ExerciseMuscleCatalog.defaultPrimaryFor(name, group)
                    val secondary = ExerciseMuscleCatalog.defaultSecondaryFor(name)
                    updates.add(
                        Triple(
                            id,
                            ExerciseMuscleCatalog.encodeMuscles(primary),
                            ExerciseMuscleCatalog.encodeMuscles(secondary)
                        )
                    )
                }
                for ((id, p, s) in updates) {
                    db.execSQL(
                        "UPDATE workout_exercises SET primaryMusclesSnapshot = ?, secondaryMusclesSnapshot = ? WHERE id = ?",
                        arrayOf<Any>(p, s, id)
                    )
                }
            }

            // 5. Add new built-in exercises (Plate-Loaded Seated Row, Machine Shoulder Press,
            //    Overhead Cable/Dumbbell Triceps Extension) without ever touching existing entries
            val now = System.currentTimeMillis()
            val newSpecs = listOf(
                "Plate-Loaded Seated Row",
                "Machine Shoulder Press",
                "Overhead Cable Triceps Extension",
                "Overhead Dumbbell Triceps Extension"
            ).mapNotNull { ExerciseMuscleCatalog.findSpec(it) }

            for (spec in newSpecs) {
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO exercises (
                        name, normalizedName, muscleGroup, equipment, category, loadType,
                        isCustom, isArchived, notes, createdAt, updatedAt,
                        primaryMuscles, secondaryMuscles
                    ) VALUES (?, ?, ?, ?, ?, ?, 0, 0, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                    arrayOf<Any>(
                        spec.name,
                        spec.normalizedName,
                        spec.muscleGroup.name,
                        spec.equipment.name,
                        spec.category.name,
                        spec.loadType.name,
                        spec.notes,
                        now,
                        now,
                        ExerciseMuscleCatalog.encodeMuscles(spec.primaryMuscles),
                        ExerciseMuscleCatalog.encodeMuscles(spec.secondaryMuscles)
                    )
                )
            }
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Add custom reusable workout_plans table without altering any existing workout tables
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `workout_plans` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `category` TEXT NOT NULL,
                    `exerciseIds` TEXT NOT NULL,
                    `notes` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )

            // 2. Add new built-in biceps exercises safely if not already present
            val now = System.currentTimeMillis()
            val v14Specs = listOf(
                "Biceps Curl Machine",
                "Cable Biceps Curl"
            ).mapNotNull { ExerciseMuscleCatalog.findSpec(it) }

            for (spec in v14Specs) {
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO exercises (
                        name, normalizedName, muscleGroup, equipment, category, loadType,
                        isCustom, isArchived, notes, createdAt, updatedAt,
                        primaryMuscles, secondaryMuscles
                    ) VALUES (?, ?, ?, ?, ?, ?, 0, 0, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                    arrayOf<Any>(
                        spec.name,
                        spec.normalizedName,
                        spec.muscleGroup.name,
                        spec.equipment.name,
                        spec.category.name,
                        spec.loadType.name,
                        spec.notes,
                        now,
                        now,
                        ExerciseMuscleCatalog.encodeMuscles(spec.primaryMuscles),
                        ExerciseMuscleCatalog.encodeMuscles(spec.secondaryMuscles)
                    )
                )
            }
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `workout_plans` ADD COLUMN `customSplitLabel` TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE `workouts` ADD COLUMN `customSplitLabel` TEXT NOT NULL DEFAULT ''")
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `exercise_sets` ADD COLUMN `durationSeconds` INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE `exercise_sets` ADD COLUMN `speedKmh` REAL DEFAULT NULL")
            db.execSQL("ALTER TABLE `exercise_sets` ADD COLUMN `inclinePercent` REAL DEFAULT NULL")
            db.execSQL("ALTER TABLE `exercise_sets` ADD COLUMN `distanceKm` REAL DEFAULT NULL")
        }
    }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        MIGRATION_1_2,
        MIGRATION_2_3,
        MIGRATION_3_4,
        MIGRATION_4_5
    )
}
