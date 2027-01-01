package com.ironlog.fitnesstracker.data.local.entity

import kotlinx.serialization.Serializable

@Serializable
enum class WorkoutCategory(
    val displayName: String,
    val muscleSummary: String
) {
    PUSH("Push", "Chest, Shoulders, Triceps"),
    PULL("Pull", "Back, Biceps"),
    LEG_ABS("Leg & Abs", "Legs, Abs"),
    CARDIO("Cardio", "Running, Jump Rope, Endurance")
}

@Serializable
enum class MuscleGroup(val displayName: String) {
    CHEST("Chest"),
    SHOULDERS("Shoulders"),
    TRICEPS("Triceps"),
    BACK("Back"),
    BICEPS("Biceps"),
    LEGS("Legs"),
    ABS("Abs"),
    FULL_BODY("Full Body")
}

@Serializable
enum class AnatomySide {
    FRONT,
    BACK,
    BOTH
}

@Serializable
enum class TargetMuscle(
    val displayName: String,
    val shortName: String,
    val parentGroup: MuscleGroup,
    val side: AnatomySide
) {
    // Chest
    UPPER_CHEST("Upper Chest", "Upper Chest", MuscleGroup.CHEST, AnatomySide.FRONT),
    MID_CHEST("Mid Chest", "Mid Chest", MuscleGroup.CHEST, AnatomySide.FRONT),
    LOWER_CHEST("Lower Chest", "Lower Chest", MuscleGroup.CHEST, AnatomySide.FRONT),

    // Shoulders
    FRONT_DELTS("Front Delts", "Front Delt", MuscleGroup.SHOULDERS, AnatomySide.FRONT),
    SIDE_DELTS("Side Delts", "Side Delt", MuscleGroup.SHOULDERS, AnatomySide.BOTH),
    REAR_DELTS("Rear Delts", "Rear Delt", MuscleGroup.SHOULDERS, AnatomySide.BACK),
    EXTERNAL_ROTATORS("External Rotators", "Rotators", MuscleGroup.SHOULDERS, AnatomySide.BACK),

    // Back
    UPPER_TRAPS("Upper Traps", "Upper Traps", MuscleGroup.BACK, AnatomySide.BOTH),
    MID_BACK("Mid Back (Rhomboids / Mid Traps)", "Mid Back", MuscleGroup.BACK, AnatomySide.BACK),
    LATS("Lats", "Lats", MuscleGroup.BACK, AnatomySide.BACK),
    LOWER_BACK("Lower Back (Erectors)", "Lower Back", MuscleGroup.BACK, AnatomySide.BACK),

    // Arms
    BICEPS("Biceps (Short & Long Head)", "Biceps", MuscleGroup.BICEPS, AnatomySide.FRONT),
    BRACHIALIS("Brachialis", "Brachialis", MuscleGroup.BICEPS, AnatomySide.FRONT),
    FOREARMS("Forearms (Brachioradialis)", "Forearms", MuscleGroup.BICEPS, AnatomySide.BOTH),
    TRICEPS_LONG_HEAD("Triceps (Long Head)", "Triceps Long", MuscleGroup.TRICEPS, AnatomySide.BACK),
    TRICEPS_LATERAL_MEDIAL("Triceps (Lat & Med Head)", "Triceps Lat/Med", MuscleGroup.TRICEPS, AnatomySide.BACK),

    // Core / Abs
    UPPER_ABS("Upper Abs", "Upper Abs", MuscleGroup.ABS, AnatomySide.FRONT),
    LOWER_ABS("Lower Abs", "Lower Abs", MuscleGroup.ABS, AnatomySide.FRONT),
    OBLIQUES_CORE("Core / Obliques", "Obliques", MuscleGroup.ABS, AnatomySide.FRONT),

    // Legs
    QUADS("Quads", "Quads", MuscleGroup.LEGS, AnatomySide.FRONT),
    HAMSTRINGS("Hamstrings", "Hamstrings", MuscleGroup.LEGS, AnatomySide.BACK),
    GLUTES("Glutes", "Glutes", MuscleGroup.LEGS, AnatomySide.BACK),
    CALVES("Calves", "Calves", MuscleGroup.LEGS, AnatomySide.BACK);

    companion object {
        fun defaultForGroup(group: MuscleGroup): List<TargetMuscle> = when (group) {
            MuscleGroup.CHEST -> listOf(MID_CHEST)
            MuscleGroup.SHOULDERS -> listOf(FRONT_DELTS, SIDE_DELTS)
            MuscleGroup.TRICEPS -> listOf(TRICEPS_LATERAL_MEDIAL, TRICEPS_LONG_HEAD)
            MuscleGroup.BACK -> listOf(LATS, MID_BACK)
            MuscleGroup.BICEPS -> listOf(BICEPS)
            MuscleGroup.LEGS -> listOf(QUADS, HAMSTRINGS, GLUTES)
            MuscleGroup.ABS -> listOf(UPPER_ABS, LOWER_ABS)
            MuscleGroup.FULL_BODY -> listOf(QUADS, LATS, MID_CHEST, OBLIQUES_CORE)
        }
    }
}

@Serializable
enum class EquipmentType(val displayName: String) {
    BARBELL("Barbell"),
    DUMBBELL("Dumbbell"),
    MACHINE("Machine"),
    CABLE("Cable"),
    BODYWEIGHT("Bodyweight"),
    EZ_BAR("Z-Bar / EZ-Bar"),
    SMITH_MACHINE("Smith Machine"),
    OTHER("Other")
}

@Serializable
enum class ExerciseLoadType(val displayName: String, val shortLabel: String) {
    STANDARD("Standard (Both Sides)", "kg"),
    UNILATERAL("Single Arm / Unilateral (L/R)", "kg/side"),
    DUMBBELL_SINGLE("Single Dumbbell", "kg/db"),
    DUMBBELL_COMBINED("Combined Dumbbells", "kg total"),
    BODYWEIGHT("Bodyweight", "BW")
}

@Serializable
enum class WorkoutStatus {
    IN_PROGRESS,
    COMPLETED
}

@Serializable
enum class SetType(val displayName: String) {
    NORMAL("Normal"),
    DROP_SET("Drop Set"),
    BODYWEIGHT("Bodyweight"),
    WARMUP("Warm-up")
}

@Serializable
enum class PersonalRecordType(val displayName: String) {
    MAX_WEIGHT("Max Weight"),
    MAX_REPS("Max Reps"),
    MAX_SET_VOLUME("Max Set Volume"),
    ESTIMATED_1RM("Estimated 1RM")
}

@Serializable
enum class DumbbellVolumeMode(val displayName: String) {
    SINGLE_AS_ENTERED("Use Entered Weight (e.g., 17.5 x reps)"),
    DOUBLE_PER_DUMBBELL("Double Single-Dumbbell Weight (2 x 17.5 x reps)")
}

@Serializable
enum class CardioSpeedUnit(val label: String, val step: Double) {
    KMH("km/h", 0.5),
    MPH("mph", 0.5),
    MS("m/s", 0.5);

    fun fromKmh(kmh: Double): Double = when (this) {
        KMH -> kmh
        MPH -> kmh / KM_PER_MILE
        MS -> kmh / 3.6
    }

    fun toKmh(value: Double): Double = when (this) {
        KMH -> value
        MPH -> value * KM_PER_MILE
        MS -> value * 3.6
    }

    companion object {
        const val KM_PER_MILE = 1.609344
        fun fromKey(key: String?): CardioSpeedUnit =
            entries.firstOrNull { it.name == key } ?: KMH
    }
}

@Serializable
enum class CardioDistanceUnit(val label: String, val step: Double) {
    KM("km", 0.5),
    M("m", 100.0),
    MI("mi", 0.5);

    fun fromKm(km: Double): Double = when (this) {
        KM -> km
        M -> km * 1000.0
        MI -> km / CardioSpeedUnit.KM_PER_MILE
    }

    fun toKm(value: Double): Double = when (this) {
        KM -> value
        M -> value / 1000.0
        MI -> value * CardioSpeedUnit.KM_PER_MILE
    }

    companion object {
        fun fromKey(key: String?): CardioDistanceUnit =
            entries.firstOrNull { it.name == key } ?: KM
    }
}

enum class TimeRangeFilter(val label: String, val months: Long?) {
    LAST_MONTH("1M", 1),
    LAST_3_MONTHS("3M", 3),
    LAST_6_MONTHS("6M", 6),
    LAST_YEAR("1Y", 12),
    ALL_TIME("All", null)
}

enum class ImportConflictPolicy(val label: String, val description: String) {
    SKIP_DUPLICATES(
        "Merge (Skip Existing)",
        "Keep existing workouts untouched and only import new entries."
    ),
    UPDATE_MATCHING(
        "Merge (Update Matching)",
        "Update matching exercises/workouts while preserving unique local records."
    ),
    REPLACE_ALL(
        "Replace Entire Database",
        "Clear current records and restore the exact backup snapshot."
    )
}
