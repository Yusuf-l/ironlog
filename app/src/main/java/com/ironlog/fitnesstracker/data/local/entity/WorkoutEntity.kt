package com.ironlog.fitnesstracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "workouts",
    indices = [
        Index(value = ["dateEpochDay"]),
        Index(value = ["category"]),
        Index(value = ["status"])
    ]
)
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val startedAtMillis: Long,
    val finishedAtMillis: Long? = null,
    val category: WorkoutCategory,
    val customSplitLabel: String = "",
    val status: WorkoutStatus = WorkoutStatus.IN_PROGRESS,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
