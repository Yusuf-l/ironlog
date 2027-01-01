package com.ironlog.fitnesstracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "exercise_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutExerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["workoutExerciseId"]),
        Index(value = ["setNumber"])
    ]
)
data class ExerciseSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutExerciseId: Long,
    val setNumber: Int,
    val setType: SetType = SetType.NORMAL,
    val weightKg: Double? = null,
    val additionalWeightKg: Double? = null,
    val reps: Int? = null,
    val durationSeconds: Int? = null,
    val speedKmh: Double? = null,
    val inclinePercent: Double? = null,
    val distanceKm: Double? = null,
    val isApproximate: Boolean = false,
    val isCompleted: Boolean = true,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
