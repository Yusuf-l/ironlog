package com.ironlog.fitnesstracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "drop_set_stages",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseSetEntity::class,
            parentColumns = ["id"],
            childColumns = ["setId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["setId"]),
        Index(value = ["setId", "stageOrder"])
    ]
)
data class DropSetStageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val setId: Long,
    val stageOrder: Int,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val isApproximate: Boolean = false
)
