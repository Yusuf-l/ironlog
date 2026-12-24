package com.ironlog.fitnesstracker.data.repository

import com.ironlog.fitnesstracker.data.local.dao.UserSettingsDao
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.UserSettingsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    private val userSettingsDao: UserSettingsDao
) {
    fun observeSettings(): Flow<UserSettingsEntity> =
        userSettingsDao.observeSettings().map { it ?: UserSettingsEntity() }

    suspend fun getSettings(): UserSettingsEntity =
        userSettingsDao.getSettings() ?: UserSettingsEntity()

    suspend fun updateWeightIncrements(standardKg: Double, fineKg: Double) {
        val current = getSettings()
        userSettingsDao.upsert(
            current.copy(
                weightIncrementKg = standardKg.coerceIn(0.5, 10.0),
                fineWeightIncrementKg = fineKg.coerceIn(0.25, 5.0)
            )
        )
    }

    suspend fun updateDumbbellVolumeMode(mode: DumbbellVolumeMode) {
        val current = getSettings()
        userSettingsDao.upsert(current.copy(dumbbellVolumeMode = mode))
    }

    suspend fun updateBodyweight(bodyweightKg: Double?) {
        val current = getSettings()
        userSettingsDao.upsert(current.copy(bodyweightKg = bodyweightKg?.takeIf { it > 0.0 }))
    }

    suspend fun updateAmoledBlack(enabled: Boolean) {
        val current = getSettings()
        userSettingsDao.upsert(current.copy(useAmoledBlack = enabled))
    }

    suspend fun recordBackupTimestamp(timestampMillis: Long = System.currentTimeMillis()) {
        val current = getSettings()
        userSettingsDao.upsert(current.copy(lastBackupAtMillis = timestampMillis))
    }
}
