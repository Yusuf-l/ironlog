package com.ironlog.fitnesstracker.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "workout_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["workoutId"]),
        Index(value = ["exerciseId"])
    ]
)
data class WorkoutExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val exerciseId: Long?,
    val exerciseNameSnapshot: String,
    val muscleGroupSnapshot: MuscleGroup,
    val equipmentSnapshot: EquipmentType,
    val loadTypeSnapshot: ExerciseLoadType = ExerciseLoadType.STANDARD,
    val orderIndex: Int = 0,
    val notes: String = "",
    val hasNoPerformanceRecord: Boolean = false,
    @ColumnInfo(defaultValue = "")
    val primaryMusclesSnapshot: List<TargetMuscle> = emptyList(),
    @ColumnInfo(defaultValue = "")
    val secondaryMusclesSnapshot: List<TargetMuscle> = emptyList()
) {
    val effectivePrimaryMuscles: List<TargetMuscle>
        get() = primaryMusclesSnapshot.ifEmpty { TargetMuscle.defaultForGroup(muscleGroupSnapshot) }
}
