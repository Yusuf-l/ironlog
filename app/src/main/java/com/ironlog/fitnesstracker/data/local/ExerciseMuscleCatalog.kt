package com.ironlog.fitnesstracker.data.local

import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.MuscleGroup
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle.*
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory

data class BuiltInExerciseSpec(
    val name: String,
    val muscleGroup: MuscleGroup,
    val primaryMuscles: List<TargetMuscle>,
    val secondaryMuscles: List<TargetMuscle>,
    val equipment: EquipmentType,
    val category: WorkoutCategory,
    val loadType: ExerciseLoadType = ExerciseLoadType.STANDARD,
    val notes: String = ""
) {
    val normalizedName: String
        get() = ExerciseEntity.normalizeExerciseName(name)
}

/**
 * Single source of truth for anatomical primary/secondary muscle mappings across all built-in exercises.
 * Used by DatabaseSeeder (fresh install), DatabaseMigrations (v1 -> v2 in-place upgrade), and v1 backup restore.
 */
object ExerciseMuscleCatalog {

    val BUILT_IN_EXERCISES: List<BuiltInExerciseSpec> = listOf(
        // ==================== PULL ====================
        BuiltInExerciseSpec(
            name = "Pull-ups",
            muscleGroup = MuscleGroup.BACK,
            primaryMuscles = listOf(LATS),
            secondaryMuscles = listOf(BICEPS, FOREARMS, MID_BACK, OBLIQUES_CORE),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.PULL,
            loadType = ExerciseLoadType.BODYWEIGHT
        ),
        BuiltInExerciseSpec(
            name = "Seated Row",
            muscleGroup = MuscleGroup.BACK,
            primaryMuscles = listOf(MID_BACK, LATS),
            secondaryMuscles = listOf(REAR_DELTS, LOWER_BACK, BICEPS, FOREARMS),
            equipment = EquipmentType.CABLE,
            category = WorkoutCategory.PULL
        ),
        BuiltInExerciseSpec(
            name = "Seated Cable Row (Low Pull / Lats)",
            muscleGroup = MuscleGroup.BACK,
            primaryMuscles = listOf(LATS),
            secondaryMuscles = listOf(MID_BACK, LOWER_BACK, REAR_DELTS, BICEPS, FOREARMS),
            equipment = EquipmentType.CABLE,
            category = WorkoutCategory.PULL,
            notes = "Low pull toward lower abdomen / waist (lat-focused; lower back stabilizes)"
        ),
        BuiltInExerciseSpec(
            name = "45° Back Extension (Hyperextension)",
            muscleGroup = MuscleGroup.BACK,
            primaryMuscles = listOf(LOWER_BACK, GLUTES),
            secondaryMuscles = listOf(HAMSTRINGS),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.PULL,
            loadType = ExerciseLoadType.BODYWEIGHT,
            notes = "45° bench hyperextension; add plate weight via BW + extra kg"
        ),
        BuiltInExerciseSpec(
            name = "Cable Pull-Through",
            muscleGroup = MuscleGroup.BACK,
            primaryMuscles = listOf(LOWER_BACK, GLUTES),
            secondaryMuscles = listOf(HAMSTRINGS),
            equipment = EquipmentType.CABLE,
            category = WorkoutCategory.PULL,
            notes = "Cable rope hip hinge between legs; spine-friendly lower back & glute builder"
        ),
        BuiltInExerciseSpec(
            name = "Plate-Loaded Seated Row",
            muscleGroup = MuscleGroup.BACK,
            primaryMuscles = listOf(MID_BACK, LATS),
            secondaryMuscles = listOf(REAR_DELTS, BICEPS, FOREARMS),
            equipment = EquipmentType.MACHINE,
            category = WorkoutCategory.PULL
        ),
        BuiltInExerciseSpec(
            name = "Cable Pullover",
            muscleGroup = MuscleGroup.BACK,
            primaryMuscles = listOf(LATS),
            secondaryMuscles = listOf(TRICEPS_LONG_HEAD, OBLIQUES_CORE, LOWER_CHEST),
            equipment = EquipmentType.CABLE,
            category = WorkoutCategory.PULL
        ),
        BuiltInExerciseSpec(
            name = "Face Pull",
            muscleGroup = MuscleGroup.SHOULDERS,
            primaryMuscles = listOf(REAR_DELTS, EXTERNAL_ROTATORS),
            secondaryMuscles = listOf(MID_BACK, UPPER_TRAPS),
            equipment = EquipmentType.CABLE,
            category = WorkoutCategory.PULL
        ),
        BuiltInExerciseSpec(
            name = "Z-Bar Biceps Curl",
            muscleGroup = MuscleGroup.BICEPS,
            primaryMuscles = listOf(BICEPS),
            secondaryMuscles = listOf(BRACHIALIS, FOREARMS),
            equipment = EquipmentType.EZ_BAR,
            category = WorkoutCategory.PULL
        ),
        BuiltInExerciseSpec(
            name = "Cable Hammer Curl",
            muscleGroup = MuscleGroup.BICEPS,
            primaryMuscles = listOf(BRACHIALIS, FOREARMS),
            secondaryMuscles = listOf(BICEPS),
            equipment = EquipmentType.CABLE,
            category = WorkoutCategory.PULL
        ),
        BuiltInExerciseSpec(
            name = "Dumbbell Hammer Curl",
            muscleGroup = MuscleGroup.BICEPS,
            primaryMuscles = listOf(BRACHIALIS, FOREARMS),
            secondaryMuscles = listOf(BICEPS),
            equipment = EquipmentType.DUMBBELL,
            category = WorkoutCategory.PULL,
            loadType = ExerciseLoadType.DUMBBELL_SINGLE
        ),
        BuiltInExerciseSpec(
            name = "Lat Pulldown",
            muscleGroup = MuscleGroup.BACK,
            primaryMuscles = listOf(LATS),
            secondaryMuscles = listOf(MID_BACK, BICEPS, FOREARMS),
            equipment = EquipmentType.CABLE,
            category = WorkoutCategory.PULL
        ),
        BuiltInExerciseSpec(
            name = "Barbell Row",
            muscleGroup = MuscleGroup.BACK,
            primaryMuscles = listOf(MID_BACK, LATS),
            secondaryMuscles = listOf(REAR_DELTS, LOWER_BACK, BICEPS, FOREARMS),
            equipment = EquipmentType.BARBELL,
            category = WorkoutCategory.PULL
        ),
        BuiltInExerciseSpec(
            name = "Single-Arm Dumbbell Row",
            muscleGroup = MuscleGroup.BACK,
            primaryMuscles = listOf(LATS, MID_BACK),
            secondaryMuscles = listOf(REAR_DELTS, BICEPS, FOREARMS),
            equipment = EquipmentType.DUMBBELL,
            category = WorkoutCategory.PULL,
            loadType = ExerciseLoadType.DUMBBELL_SINGLE
        ),
        BuiltInExerciseSpec(
            name = "Incline Dumbbell Curl",
            muscleGroup = MuscleGroup.BICEPS,
            primaryMuscles = listOf(BICEPS),
            secondaryMuscles = listOf(BRACHIALIS, FOREARMS),
            equipment = EquipmentType.DUMBBELL,
            category = WorkoutCategory.PULL,
            loadType = ExerciseLoadType.DUMBBELL_SINGLE
        ),
        BuiltInExerciseSpec(
            name = "Biceps Curl Machine",
            muscleGroup = MuscleGroup.BICEPS,
            primaryMuscles = listOf(BICEPS),
            secondaryMuscles = listOf(BRACHIALIS, FOREARMS),
            equipment = EquipmentType.MACHINE,
            category = WorkoutCategory.PULL
        ),
        BuiltInExerciseSpec(
            name = "Cable Biceps Curl",
            muscleGroup = MuscleGroup.BICEPS,
            primaryMuscles = listOf(BICEPS),
            secondaryMuscles = listOf(BRACHIALIS, FOREARMS),
            equipment = EquipmentType.CABLE,
            category = WorkoutCategory.PULL
        ),
        BuiltInExerciseSpec(
            name = "Muscle-up",
            muscleGroup = MuscleGroup.BACK,
            primaryMuscles = listOf(LATS, MID_CHEST, TRICEPS_LATERAL_MEDIAL),
            secondaryMuscles = listOf(FRONT_DELTS, BICEPS, FOREARMS, OBLIQUES_CORE),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.PULL,
            loadType = ExerciseLoadType.BODYWEIGHT
        ),

        // ==================== PUSH ====================
        BuiltInExerciseSpec(
            name = "Chest Press",
            muscleGroup = MuscleGroup.CHEST,
            primaryMuscles = listOf(MID_CHEST),
            secondaryMuscles = listOf(LOWER_CHEST, FRONT_DELTS, TRICEPS_LATERAL_MEDIAL),
            equipment = EquipmentType.MACHINE,
            category = WorkoutCategory.PUSH
        ),
        BuiltInExerciseSpec(
            name = "Dumbbell Shoulder Press",
            muscleGroup = MuscleGroup.SHOULDERS,
            primaryMuscles = listOf(FRONT_DELTS, SIDE_DELTS),
            secondaryMuscles = listOf(TRICEPS_LATERAL_MEDIAL, UPPER_TRAPS),
            equipment = EquipmentType.DUMBBELL,
            category = WorkoutCategory.PUSH,
            loadType = ExerciseLoadType.DUMBBELL_SINGLE
        ),
        BuiltInExerciseSpec(
            name = "Machine Shoulder Press",
            muscleGroup = MuscleGroup.SHOULDERS,
            primaryMuscles = listOf(FRONT_DELTS, SIDE_DELTS),
            secondaryMuscles = listOf(TRICEPS_LATERAL_MEDIAL, UPPER_TRAPS),
            equipment = EquipmentType.MACHINE,
            category = WorkoutCategory.PUSH
        ),
        BuiltInExerciseSpec(
            name = "Lateral Raise",
            muscleGroup = MuscleGroup.SHOULDERS,
            primaryMuscles = listOf(SIDE_DELTS),
            secondaryMuscles = listOf(UPPER_TRAPS),
            equipment = EquipmentType.DUMBBELL,
            category = WorkoutCategory.PUSH,
            loadType = ExerciseLoadType.DUMBBELL_SINGLE
        ),
        BuiltInExerciseSpec(
            name = "Rear Delt Fly",
            muscleGroup = MuscleGroup.SHOULDERS,
            primaryMuscles = listOf(REAR_DELTS),
            secondaryMuscles = listOf(MID_BACK, EXTERNAL_ROTATORS),
            equipment = EquipmentType.MACHINE,
            category = WorkoutCategory.PUSH
        ),
        BuiltInExerciseSpec(
            name = "Back Triceps",
            muscleGroup = MuscleGroup.TRICEPS,
            primaryMuscles = listOf(TRICEPS_LONG_HEAD),
            secondaryMuscles = listOf(TRICEPS_LATERAL_MEDIAL),
            equipment = EquipmentType.CABLE,
            category = WorkoutCategory.PUSH,
            notes = "Facing-away overhead cable triceps extension"
        ),
        BuiltInExerciseSpec(
            name = "Overhead Cable Triceps Extension",
            muscleGroup = MuscleGroup.TRICEPS,
            primaryMuscles = listOf(TRICEPS_LONG_HEAD),
            secondaryMuscles = listOf(TRICEPS_LATERAL_MEDIAL),
            equipment = EquipmentType.CABLE,
            category = WorkoutCategory.PUSH,
            notes = "Facing away from cable stack, overhead pull"
        ),
        BuiltInExerciseSpec(
            name = "Overhead Dumbbell Triceps Extension",
            muscleGroup = MuscleGroup.TRICEPS,
            primaryMuscles = listOf(TRICEPS_LONG_HEAD),
            secondaryMuscles = listOf(TRICEPS_LATERAL_MEDIAL),
            equipment = EquipmentType.DUMBBELL,
            category = WorkoutCategory.PUSH,
            loadType = ExerciseLoadType.DUMBBELL_SINGLE
        ),
        BuiltInExerciseSpec(
            name = "Triceps Pushdown",
            muscleGroup = MuscleGroup.TRICEPS,
            primaryMuscles = listOf(TRICEPS_LATERAL_MEDIAL),
            secondaryMuscles = listOf(TRICEPS_LONG_HEAD),
            equipment = EquipmentType.CABLE,
            category = WorkoutCategory.PUSH
        ),
        BuiltInExerciseSpec(
            name = "Incline Dumbbell Press",
            muscleGroup = MuscleGroup.CHEST,
            primaryMuscles = listOf(UPPER_CHEST),
            secondaryMuscles = listOf(FRONT_DELTS, TRICEPS_LATERAL_MEDIAL),
            equipment = EquipmentType.DUMBBELL,
            category = WorkoutCategory.PUSH,
            loadType = ExerciseLoadType.DUMBBELL_SINGLE
        ),
        BuiltInExerciseSpec(
            name = "Incline Dumbbell Chest Press",
            muscleGroup = MuscleGroup.CHEST,
            primaryMuscles = listOf(UPPER_CHEST, MID_CHEST),
            secondaryMuscles = listOf(FRONT_DELTS, TRICEPS_LATERAL_MEDIAL),
            equipment = EquipmentType.DUMBBELL,
            category = WorkoutCategory.PUSH,
            loadType = ExerciseLoadType.DUMBBELL_SINGLE
        ),
        BuiltInExerciseSpec(
            name = "Barbell Bench Press",
            muscleGroup = MuscleGroup.CHEST,
            primaryMuscles = listOf(MID_CHEST),
            secondaryMuscles = listOf(UPPER_CHEST, LOWER_CHEST, FRONT_DELTS, TRICEPS_LATERAL_MEDIAL),
            equipment = EquipmentType.BARBELL,
            category = WorkoutCategory.PUSH
        ),
        BuiltInExerciseSpec(
            name = "Smith Machine Decline Press",
            muscleGroup = MuscleGroup.CHEST,
            primaryMuscles = listOf(LOWER_CHEST, MID_CHEST),
            secondaryMuscles = listOf(FRONT_DELTS, TRICEPS_LATERAL_MEDIAL),
            equipment = EquipmentType.SMITH_MACHINE,
            category = WorkoutCategory.PUSH,
            notes = "Mild decline (15°–20°) Smith machine press for lower & mid chest"
        ),
        BuiltInExerciseSpec(
            name = "Machine Chest Fly (Pec Deck)",
            muscleGroup = MuscleGroup.CHEST,
            primaryMuscles = listOf(MID_CHEST),
            secondaryMuscles = listOf(UPPER_CHEST, LOWER_CHEST, FRONT_DELTS),
            equipment = EquipmentType.MACHINE,
            category = WorkoutCategory.PUSH,
            notes = "Seated pec deck / machine chest fly"
        ),
        BuiltInExerciseSpec(
            name = "Cable Chest Fly",
            muscleGroup = MuscleGroup.CHEST,
            primaryMuscles = listOf(MID_CHEST, LOWER_CHEST),
            secondaryMuscles = listOf(UPPER_CHEST, FRONT_DELTS),
            equipment = EquipmentType.CABLE,
            category = WorkoutCategory.PUSH,
            notes = "Standing cable chest fly / crossover"
        ),
        BuiltInExerciseSpec(
            name = "Dips",
            muscleGroup = MuscleGroup.CHEST,
            primaryMuscles = listOf(LOWER_CHEST, TRICEPS_LATERAL_MEDIAL),
            secondaryMuscles = listOf(FRONT_DELTS, TRICEPS_LONG_HEAD),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.PUSH,
            loadType = ExerciseLoadType.BODYWEIGHT
        ),
        BuiltInExerciseSpec(
            name = "Push-ups",
            muscleGroup = MuscleGroup.CHEST,
            primaryMuscles = listOf(MID_CHEST),
            secondaryMuscles = listOf(FRONT_DELTS, TRICEPS_LATERAL_MEDIAL, OBLIQUES_CORE),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.PUSH,
            loadType = ExerciseLoadType.BODYWEIGHT
        ),
        BuiltInExerciseSpec(
            name = "Diamond Push-ups",
            muscleGroup = MuscleGroup.TRICEPS,
            primaryMuscles = listOf(TRICEPS_LATERAL_MEDIAL, MID_CHEST),
            secondaryMuscles = listOf(TRICEPS_LONG_HEAD, FRONT_DELTS),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.PUSH,
            loadType = ExerciseLoadType.BODYWEIGHT
        ),

        // ==================== LEG & ABS ====================
        BuiltInExerciseSpec(
            name = "Barbell Squat",
            muscleGroup = MuscleGroup.LEGS,
            primaryMuscles = listOf(QUADS, GLUTES),
            secondaryMuscles = listOf(HAMSTRINGS, LOWER_BACK, OBLIQUES_CORE),
            equipment = EquipmentType.BARBELL,
            category = WorkoutCategory.LEG_ABS
        ),
        BuiltInExerciseSpec(
            name = "Smith Machine Squat",
            muscleGroup = MuscleGroup.LEGS,
            primaryMuscles = listOf(QUADS, GLUTES),
            secondaryMuscles = listOf(HAMSTRINGS, LOWER_BACK, OBLIQUES_CORE),
            equipment = EquipmentType.SMITH_MACHINE,
            category = WorkoutCategory.LEG_ABS
        ),
        BuiltInExerciseSpec(
            name = "Leg Press",
            muscleGroup = MuscleGroup.LEGS,
            primaryMuscles = listOf(QUADS, GLUTES),
            secondaryMuscles = listOf(HAMSTRINGS),
            equipment = EquipmentType.MACHINE,
            category = WorkoutCategory.LEG_ABS
        ),
        BuiltInExerciseSpec(
            name = "Romanian Deadlift",
            muscleGroup = MuscleGroup.LEGS,
            primaryMuscles = listOf(HAMSTRINGS, GLUTES),
            secondaryMuscles = listOf(LOWER_BACK, FOREARMS),
            equipment = EquipmentType.BARBELL,
            category = WorkoutCategory.LEG_ABS
        ),
        BuiltInExerciseSpec(
            name = "Leg Extension",
            muscleGroup = MuscleGroup.LEGS,
            primaryMuscles = listOf(QUADS),
            secondaryMuscles = emptyList(),
            equipment = EquipmentType.MACHINE,
            category = WorkoutCategory.LEG_ABS
        ),
        BuiltInExerciseSpec(
            name = "Seated Leg Curl",
            muscleGroup = MuscleGroup.LEGS,
            primaryMuscles = listOf(HAMSTRINGS),
            secondaryMuscles = listOf(CALVES),
            equipment = EquipmentType.MACHINE,
            category = WorkoutCategory.LEG_ABS
        ),
        BuiltInExerciseSpec(
            name = "Standing Calf Raise",
            muscleGroup = MuscleGroup.LEGS,
            primaryMuscles = listOf(CALVES),
            secondaryMuscles = emptyList(),
            equipment = EquipmentType.MACHINE,
            category = WorkoutCategory.LEG_ABS
        ),
        BuiltInExerciseSpec(
            name = "Bulgarian Split Squat",
            muscleGroup = MuscleGroup.LEGS,
            primaryMuscles = listOf(QUADS, GLUTES),
            secondaryMuscles = listOf(HAMSTRINGS, OBLIQUES_CORE),
            equipment = EquipmentType.DUMBBELL,
            category = WorkoutCategory.LEG_ABS,
            loadType = ExerciseLoadType.DUMBBELL_SINGLE
        ),
        BuiltInExerciseSpec(
            name = "Hanging Leg Raise",
            muscleGroup = MuscleGroup.ABS,
            primaryMuscles = listOf(LOWER_ABS),
            secondaryMuscles = listOf(UPPER_ABS, OBLIQUES_CORE, FOREARMS),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.LEG_ABS,
            loadType = ExerciseLoadType.BODYWEIGHT
        ),
        BuiltInExerciseSpec(
            name = "Hanging Knee Raise",
            muscleGroup = MuscleGroup.ABS,
            primaryMuscles = listOf(LOWER_ABS),
            secondaryMuscles = listOf(UPPER_ABS, OBLIQUES_CORE, FOREARMS),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.LEG_ABS,
            loadType = ExerciseLoadType.BODYWEIGHT,
            notes = "Hanging bent-knee raise with posterior pelvic tilt"
        ),
        BuiltInExerciseSpec(
            name = "Hanging Oblique Knee Raise",
            muscleGroup = MuscleGroup.ABS,
            primaryMuscles = listOf(OBLIQUES_CORE, LOWER_ABS),
            secondaryMuscles = listOf(UPPER_ABS, FOREARMS),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.LEG_ABS,
            loadType = ExerciseLoadType.BODYWEIGHT,
            notes = "Alternating angled knee raise to target obliques & lower abs"
        ),
        BuiltInExerciseSpec(
            name = "Decline Crunch",
            muscleGroup = MuscleGroup.ABS,
            primaryMuscles = listOf(UPPER_ABS),
            secondaryMuscles = listOf(LOWER_ABS, OBLIQUES_CORE),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.LEG_ABS,
            loadType = ExerciseLoadType.BODYWEIGHT,
            notes = "Decline ab bench crunch; hold plate via BW + extra kg"
        ),
        BuiltInExerciseSpec(
            name = "Incline Reverse Crunch",
            muscleGroup = MuscleGroup.ABS,
            primaryMuscles = listOf(LOWER_ABS),
            secondaryMuscles = listOf(UPPER_ABS, OBLIQUES_CORE),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.LEG_ABS,
            loadType = ExerciseLoadType.BODYWEIGHT,
            notes = "Lying head-up on decline bench holding top handle; curl pelvis off bench"
        ),
        BuiltInExerciseSpec(
            name = "Dragon Flag",
            muscleGroup = MuscleGroup.ABS,
            primaryMuscles = listOf(UPPER_ABS, LOWER_ABS, OBLIQUES_CORE),
            secondaryMuscles = listOf(LATS, LOWER_BACK),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.LEG_ABS,
            loadType = ExerciseLoadType.BODYWEIGHT,
            notes = "Bench dragon flag or tucked progression"
        ),
        BuiltInExerciseSpec(
            name = "Hollow Body Hold",
            muscleGroup = MuscleGroup.ABS,
            primaryMuscles = listOf(UPPER_ABS, LOWER_ABS, OBLIQUES_CORE),
            secondaryMuscles = emptyList(),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.LEG_ABS,
            loadType = ExerciseLoadType.BODYWEIGHT,
            notes = "Mat hollow body isometric hold; log duration in seconds in reps field"
        ),
        BuiltInExerciseSpec(
            name = "Cable Crunch",
            muscleGroup = MuscleGroup.ABS,
            primaryMuscles = listOf(UPPER_ABS),
            secondaryMuscles = listOf(LOWER_ABS, OBLIQUES_CORE),
            equipment = EquipmentType.CABLE,
            category = WorkoutCategory.LEG_ABS
        ),
        BuiltInExerciseSpec(
            name = "Ab Wheel Rollout",
            muscleGroup = MuscleGroup.ABS,
            primaryMuscles = listOf(UPPER_ABS, LOWER_ABS, OBLIQUES_CORE),
            secondaryMuscles = listOf(LATS, FRONT_DELTS),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.LEG_ABS,
            loadType = ExerciseLoadType.BODYWEIGHT
        ),

        // ==================== CARDIO ====================
        BuiltInExerciseSpec(
            name = "Indoor Running",
            muscleGroup = MuscleGroup.FULL_BODY,
            primaryMuscles = listOf(QUADS, CALVES),
            secondaryMuscles = listOf(HAMSTRINGS, GLUTES),
            equipment = EquipmentType.MACHINE,
            category = WorkoutCategory.CARDIO,
            notes = "Treadmill running / incline walk (time, speed, incline)"
        ),
        BuiltInExerciseSpec(
            name = "Outdoor Running",
            muscleGroup = MuscleGroup.FULL_BODY,
            primaryMuscles = listOf(QUADS, CALVES),
            secondaryMuscles = listOf(HAMSTRINGS, GLUTES),
            equipment = EquipmentType.BODYWEIGHT,
            category = WorkoutCategory.CARDIO,
            loadType = ExerciseLoadType.BODYWEIGHT,
            notes = "Outdoor run (time, speed, distance)"
        ),
        BuiltInExerciseSpec(
            name = "Jump Rope",
            muscleGroup = MuscleGroup.FULL_BODY,
            primaryMuscles = listOf(CALVES),
            secondaryMuscles = listOf(QUADS, FOREARMS, OBLIQUES_CORE),
            equipment = EquipmentType.OTHER,
            category = WorkoutCategory.CARDIO,
            loadType = ExerciseLoadType.BODYWEIGHT,
            notes = "Jump rope sets (reps & duration in seconds)"
        )
    )

    private val byNormalizedName: Map<String, BuiltInExerciseSpec> =
        BUILT_IN_EXERCISES.associateBy { it.normalizedName } + mapOf(
            // Legacy v1.0.0 name alias
            "overhead triceps extension" to BUILT_IN_EXERCISES.first { it.name == "Overhead Cable Triceps Extension" },
            // Legacy v1.5.5 name alias
            "seated cable row (lower back)" to BUILT_IN_EXERCISES.first { it.name == "Seated Cable Row (Low Pull / Lats)" }
        )

    fun findSpec(name: String): BuiltInExerciseSpec? =
        byNormalizedName[ExerciseEntity.normalizeExerciseName(name)]

    fun defaultPrimaryFor(name: String, fallbackGroup: MuscleGroup): List<TargetMuscle> =
        findSpec(name)?.primaryMuscles ?: TargetMuscle.defaultForGroup(fallbackGroup)

    fun defaultSecondaryFor(name: String): List<TargetMuscle> =
        findSpec(name)?.secondaryMuscles ?: emptyList()

    fun encodeMuscles(muscles: List<TargetMuscle>): String =
        muscles.distinct().joinToString(",") { it.name }

    fun decodeMuscles(encoded: String): List<TargetMuscle> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split(",")
            .mapNotNull { token ->
                val cleaned = token.trim()
                if (cleaned.isEmpty()) null
                else runCatching { TargetMuscle.valueOf(cleaned) }.getOrNull()
            }
            .distinct()
    }
}
