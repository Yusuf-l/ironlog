package com.ironlog.fitnesstracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val weightIncrementKg: Double = 2.5,
    val fineWeightIncrementKg: Double = 1.25,
    val dumbbellVolumeMode: DumbbellVolumeMode = DumbbellVolumeMode.SINGLE_AS_ENTERED,
    val bodyweightKg: Double? = null,
    val isSeedInitialized: Boolean = false,
    val lastBackupAtMillis: Long? = null,
    val useAmoledBlack: Boolean = false
)
