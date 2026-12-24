package com.ironlog.fitnesstracker.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "exercises",
    indices = [
        Index(value = ["normalizedName", "category"], unique = true),
        Index(value = ["category"]),
        Index(value = ["muscleGroup"])
    ]
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedName: String = normalizeExerciseName(name),
    val muscleGroup: MuscleGroup,
    val equipment: EquipmentType,
    val category: WorkoutCategory,
    val loadType: ExerciseLoadType = ExerciseLoadType.STANDARD,
    val isCustom: Boolean = false,
    val isArchived: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "")
    val primaryMuscles: List<TargetMuscle> = emptyList(),
    @ColumnInfo(defaultValue = "")
    val secondaryMuscles: List<TargetMuscle> = emptyList()
) {
    val effectivePrimaryMuscles: List<TargetMuscle>
        get() = primaryMuscles.ifEmpty { TargetMuscle.defaultForGroup(muscleGroup) }

    companion object {
        fun normalizeExerciseName(raw: String): String =
            raw.trim().lowercase().replace(Regex("\\s+"), " ")
    }
}
