package com.ironlog.fitnesstracker.data.local

import androidx.room.TypeConverter
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.MuscleGroup
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordType
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus

class Converters {
    @TypeConverter
    fun fromWorkoutCategory(value: WorkoutCategory): String = value.name

    @TypeConverter
    fun toWorkoutCategory(value: String): WorkoutCategory = WorkoutCategory.valueOf(value)

    @TypeConverter
    fun fromMuscleGroup(value: MuscleGroup): String = value.name

    @TypeConverter
    fun toMuscleGroup(value: String): MuscleGroup = MuscleGroup.valueOf(value)

    @TypeConverter
    fun fromTargetMuscleList(value: List<TargetMuscle>): String =
        ExerciseMuscleCatalog.encodeMuscles(value)

    @TypeConverter
    fun toTargetMuscleList(value: String): List<TargetMuscle> =
        ExerciseMuscleCatalog.decodeMuscles(value)

    @TypeConverter
    fun fromEquipmentType(value: EquipmentType): String = value.name

    @TypeConverter
    fun toEquipmentType(value: String): EquipmentType = EquipmentType.valueOf(value)

    @TypeConverter
    fun fromExerciseLoadType(value: ExerciseLoadType): String = value.name

    @TypeConverter
    fun toExerciseLoadType(value: String): ExerciseLoadType = ExerciseLoadType.valueOf(value)

    @TypeConverter
    fun fromWorkoutStatus(value: WorkoutStatus): String = value.name

    @TypeConverter
    fun toWorkoutStatus(value: String): WorkoutStatus = WorkoutStatus.valueOf(value)

    @TypeConverter
    fun fromSetType(value: SetType): String = value.name

    @TypeConverter
    fun toSetType(value: String): SetType = SetType.valueOf(value)

    @TypeConverter
    fun fromPersonalRecordType(value: PersonalRecordType): String = value.name

    @TypeConverter
    fun toPersonalRecordType(value: String): PersonalRecordType = PersonalRecordType.valueOf(value)

    @TypeConverter
    fun fromDumbbellVolumeMode(value: DumbbellVolumeMode): String = value.name

    @TypeConverter
    fun toDumbbellVolumeMode(value: String): DumbbellVolumeMode = DumbbellVolumeMode.valueOf(value)

    @TypeConverter
    fun fromLongList(value: List<Long>): String = value.joinToString(",")

    @TypeConverter
    fun toLongList(value: String): List<Long> =
        if (value.isBlank()) emptyList()
        else value.split(",").mapNotNull { it.trim().toLongOrNull() }
}
