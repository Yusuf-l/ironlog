package com.ironlog.fitnesstracker.data.repository

import android.content.Context
import com.ironlog.fitnesstracker.data.local.dao.UserSettingsDao
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.UserSettingsEntity
import com.ironlog.fitnesstracker.ui.theme.AppThemePreset
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val userSettingsDao: UserSettingsDao
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _appTheme = MutableStateFlow(
        AppThemePreset.fromKey(prefs.getString(KEY_APP_THEME, null))
    )

    fun observeAppTheme(): StateFlow<AppThemePreset> = _appTheme.asStateFlow()

    fun observeSettings(): Flow<UserSettingsEntity> =
        userSettingsDao.observeSettings().map { it ?: UserSettingsEntity() }

    suspend fun getSettings(): UserSettingsEntity =
        userSettingsDao.getSettings() ?: UserSettingsEntity()

    suspend fun updateAppTheme(preset: AppThemePreset) {
        prefs.edit().putString(KEY_APP_THEME, preset.name).apply()
        _appTheme.value = preset
        val current = getSettings()
        val isAmoled = preset == AppThemePreset.AMOLED
        if (current.useAmoledBlack != isAmoled) {
            userSettingsDao.upsert(current.copy(useAmoledBlack = isAmoled))
        }
    }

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
        updateAppTheme(if (enabled) AppThemePreset.AMOLED else AppThemePreset.MIDNIGHT)
    }

    suspend fun recordBackupTimestamp(timestampMillis: Long = System.currentTimeMillis()) {
        val current = getSettings()
        userSettingsDao.upsert(current.copy(lastBackupAtMillis = timestampMillis))
    }

    companion object {
        private const val PREFS_NAME = "ironlog_theme_prefs"
        private const val KEY_APP_THEME = "app_theme_preset"
    }
}
