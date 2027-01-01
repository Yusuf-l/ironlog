package com.ironlog.fitnesstracker.data.repository

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ironlog.fitnesstracker.data.local.dao.UserSettingsDao
import com.ironlog.fitnesstracker.data.local.entity.CardioDistanceUnit
import com.ironlog.fitnesstracker.data.local.entity.CardioSpeedUnit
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

/**
 * Reactive global holder for Cardio speed & distance display units.
 * Canonical database values are always stored in km/h and km; changing units
 * converts all current and historical displays instantly with zero DB migration.
 */
object CardioUnitState {
    var speedUnit by mutableStateOf(CardioSpeedUnit.KMH)
    var distanceUnit by mutableStateOf(CardioDistanceUnit.KM)
}

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val userSettingsDao: UserSettingsDao
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _appTheme = MutableStateFlow(
        AppThemePreset.fromKey(prefs.getString(KEY_APP_THEME, null))
    )
    private val _cardioSpeedUnit = MutableStateFlow(
        CardioSpeedUnit.fromKey(prefs.getString(KEY_CARDIO_SPEED_UNIT, null))
    )
    private val _cardioDistanceUnit = MutableStateFlow(
        CardioDistanceUnit.fromKey(prefs.getString(KEY_CARDIO_DISTANCE_UNIT, null))
    )

    init {
        CardioUnitState.speedUnit = _cardioSpeedUnit.value
        CardioUnitState.distanceUnit = _cardioDistanceUnit.value
    }

    fun observeAppTheme(): StateFlow<AppThemePreset> = _appTheme.asStateFlow()

    fun observeCardioSpeedUnit(): StateFlow<CardioSpeedUnit> = _cardioSpeedUnit.asStateFlow()

    fun observeCardioDistanceUnit(): StateFlow<CardioDistanceUnit> = _cardioDistanceUnit.asStateFlow()

    fun updateCardioSpeedUnit(unit: CardioSpeedUnit) {
        prefs.edit().putString(KEY_CARDIO_SPEED_UNIT, unit.name).apply()
        _cardioSpeedUnit.value = unit
        CardioUnitState.speedUnit = unit
    }

    fun updateCardioDistanceUnit(unit: CardioDistanceUnit) {
        prefs.edit().putString(KEY_CARDIO_DISTANCE_UNIT, unit.name).apply()
        _cardioDistanceUnit.value = unit
        CardioUnitState.distanceUnit = unit
    }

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
        private const val KEY_CARDIO_SPEED_UNIT = "cardio_speed_unit"
        private const val KEY_CARDIO_DISTANCE_UNIT = "cardio_distance_unit"
    }
}
