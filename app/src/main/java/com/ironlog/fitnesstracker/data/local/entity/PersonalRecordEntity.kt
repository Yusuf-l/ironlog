package com.ironlog.fitnesstracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "personal_records",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["exerciseId", "recordType"], unique = true),
        Index(value = ["workoutId"]),
        Index(value = ["achievedDateEpochDay"])
    ]
)
data class PersonalRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: Long,
    val exerciseNameSnapshot: String,
    val recordType: PersonalRecordType,
    val value: Double,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val workoutId: Long? = null,
    val setId: Long? = null,
    val achievedDateEpochDay: Long,
    val achievedAtMillis: Long = System.currentTimeMillis()
)
