package com.ironlog.fitnesstracker.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironlog.fitnesstracker.BuildConfig
import com.ironlog.fitnesstracker.data.export.BackupPreviewSummary
import com.ironlog.fitnesstracker.data.export.ExportDateRange
import com.ironlog.fitnesstracker.data.export.IronLogBackupPayload
import com.ironlog.fitnesstracker.data.export.PdfReportPeriod
import com.ironlog.fitnesstracker.data.local.entity.CardioDistanceUnit
import com.ironlog.fitnesstracker.data.local.entity.CardioSpeedUnit
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.ImportConflictPolicy
import com.ironlog.fitnesstracker.data.local.entity.MuscleGroup
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.data.local.entity.UserSettingsEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.repository.BackupExportRepository
import com.ironlog.fitnesstracker.data.repository.CreateExerciseResult
import com.ironlog.fitnesstracker.data.repository.ExerciseRepository
import com.ironlog.fitnesstracker.data.repository.ExportedFileArtifact
import com.ironlog.fitnesstracker.data.repository.SettingsRepository
import com.ironlog.fitnesstracker.data.repository.WorkoutRepository
import com.ironlog.fitnesstracker.data.update.ApkDownloadState
import com.ironlog.fitnesstracker.data.update.AppReleaseInfo
import com.ironlog.fitnesstracker.data.update.GitHubUpdateManager
import com.ironlog.fitnesstracker.data.update.UpdateCheckResult
import com.ironlog.fitnesstracker.ui.theme.AppThemePreset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import javax.inject.Inject

enum class ExportRangePreset(val label: String) {
    ALL_TIME("All Time"),
    THIS_MONTH("This Month"),
    LAST_3_MONTHS("Last 3 Months"),
    THIS_YEAR("This Year")
}

data class PendingRestore(
    val payload: IronLogBackupPayload,
    val preview: BackupPreviewSummary
)

data class AppUpdateUiState(
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val isChecking: Boolean = false,
    val statusText: String? = null,
    val statusIsError: Boolean = false,
    val availableRelease: AppReleaseInfo? = null,
    val downloadState: ApkDownloadState = ApkDownloadState.Idle,
    val needsUnknownSourcesPermission: Boolean = false,
    val pendingInstallIntent: Intent? = null,
    val pendingUnknownSourcesIntent: Intent? = null
)

data class SettingsUiState(
    val settings: UserSettingsEntity = UserSettingsEntity(),
    val appTheme: AppThemePreset = AppThemePreset.MIDNIGHT,
    val cardioSpeedUnit: CardioSpeedUnit = CardioSpeedUnit.KMH,
    val cardioDistanceUnit: CardioDistanceUnit = CardioDistanceUnit.KM,
    val exercises: List<ExerciseEntity> = emptyList(),
    val exportPreset: ExportRangePreset = ExportRangePreset.ALL_TIME,
    val pdfPeriod: PdfReportPeriod = PdfReportPeriod.MONTHLY,
    val isBusy: Boolean = false,
    val pendingRestore: PendingRestore? = null,
    val shareArtifact: ExportedFileArtifact? = null,
    val snackbarMessage: String? = null,
    val appUpdate: AppUpdateUiState = AppUpdateUiState()
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val exerciseRepository: ExerciseRepository,
    private val workoutRepository: WorkoutRepository,
    private val backupExportRepository: BackupExportRepository,
    private val updateManager: GitHubUpdateManager
) : ViewModel() {

    private val exportPreset = MutableStateFlow(ExportRangePreset.ALL_TIME)
    private val pdfPeriod = MutableStateFlow(PdfReportPeriod.MONTHLY)
    private val isBusy = MutableStateFlow(false)
    private val pendingRestore = MutableStateFlow<PendingRestore?>(null)
    private val shareArtifact = MutableStateFlow<ExportedFileArtifact?>(null)
    private val snackbarMessage = MutableStateFlow<String?>(null)
    private val appUpdateState = MutableStateFlow(AppUpdateUiState())

    private var downloadJob: Job? = null

    private val cardioUnitsFlow = combine(
        settingsRepository.observeCardioSpeedUnit(),
        settingsRepository.observeCardioDistanceUnit()
    ) { speed, dist -> speed to dist }

    private val auxSettingsFlow = combine(
        settingsRepository.observeAppTheme(),
        cardioUnitsFlow,
        exportPreset,
        pdfPeriod,
        isBusy
    ) { theme, units, preset, pdf, busy ->
        AuxSettings(theme, units.first, units.second, preset, pdf, busy)
    }

    private data class AuxSettings(
        val theme: AppThemePreset,
        val speedUnit: CardioSpeedUnit,
        val distanceUnit: CardioDistanceUnit,
        val preset: ExportRangePreset,
        val pdf: PdfReportPeriod,
        val busy: Boolean
    )

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.observeSettings(),
        exerciseRepository.observeActiveExercises(),
        auxSettingsFlow,
        pendingRestore,
        shareArtifact,
        snackbarMessage,
        appUpdateState
    ) { arr ->
        val aux = arr[2] as AuxSettings
        @Suppress("UNCHECKED_CAST")
        SettingsUiState(
            settings = arr[0] as UserSettingsEntity,
            appTheme = aux.theme,
            cardioSpeedUnit = aux.speedUnit,
            cardioDistanceUnit = aux.distanceUnit,
            exercises = arr[1] as List<ExerciseEntity>,
            exportPreset = aux.preset,
            pdfPeriod = aux.pdf,
            isBusy = aux.busy,
            pendingRestore = arr[3] as PendingRestore?,
            shareArtifact = arr[4] as ExportedFileArtifact?,
            snackbarMessage = arr[5] as String?,
            appUpdate = arr[6] as AppUpdateUiState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setCardioSpeedUnit(unit: CardioSpeedUnit) {
        settingsRepository.updateCardioSpeedUnit(unit)
        snackbarMessage.value = "Speed unit set to ${unit.label}"
    }

    fun setCardioDistanceUnit(unit: CardioDistanceUnit) {
        settingsRepository.updateCardioDistanceUnit(unit)
        snackbarMessage.value = "Distance unit set to ${unit.label}"
    }

    // === Manual GitHub Releases Update Flow (Zero background network) ===
    fun checkForUpdates() {
        if (appUpdateState.value.isChecking) return
        viewModelScope.launch {
            appUpdateState.value = appUpdateState.value.copy(
                isChecking = true,
                statusText = "Checking GitHub Releases...",
                statusIsError = false
            )
            when (val res = updateManager.checkForUpdates(BuildConfig.VERSION_NAME)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    appUpdateState.value = appUpdateState.value.copy(
                        isChecking = false,
                        statusText = "Update available: ${res.release.versionTag}",
                        statusIsError = false,
                        availableRelease = res.release,
                        downloadState = ApkDownloadState.Idle,
                        needsUnknownSourcesPermission = false
                    )
                }
                is UpdateCheckResult.UpToDate -> {
                    val msg = "You're up to date (v${res.currentVersion})."
                    appUpdateState.value = appUpdateState.value.copy(
                        isChecking = false,
                        statusText = msg,
                        statusIsError = false,
                        availableRelease = null
                    )
                    snackbarMessage.value = msg
                }
                is UpdateCheckResult.NoReleasePublished -> {
                    appUpdateState.value = appUpdateState.value.copy(
                        isChecking = false,
                        statusText = res.message,
                        statusIsError = false
                    )
                }
                is UpdateCheckResult.Error -> {
                    appUpdateState.value = appUpdateState.value.copy(
                        isChecking = false,
                        statusText = res.message,
                        statusIsError = true
                    )
                }
            }
        }
    }

    fun startUpdateDownload() {
        val release = appUpdateState.value.availableRelease ?: return
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            updateManager.downloadApk(release).collect { progress ->
                appUpdateState.value = appUpdateState.value.copy(
                    downloadState = progress,
                    needsUnknownSourcesPermission = false
                )
                if (progress is ApkDownloadState.Downloaded) {
                    triggerInstallForFile(progress.apkFile)
                }
            }
        }
    }

    fun retryInstallDownloadedApk() {
        val downloaded = appUpdateState.value.downloadState as? ApkDownloadState.Downloaded ?: return
        triggerInstallForFile(downloaded.apkFile)
    }

    fun requestUnknownSourcesSettings() {
        appUpdateState.value = appUpdateState.value.copy(
            pendingUnknownSourcesIntent = updateManager.buildUnknownAppSourcesSettingsIntent()
        )
    }

    fun cancelUpdateDownload() {
        downloadJob?.cancel()
        downloadJob = null
        appUpdateState.value = appUpdateState.value.copy(
            downloadState = ApkDownloadState.Idle,
            needsUnknownSourcesPermission = false
        )
    }

    fun dismissUpdateDialog() {
        downloadJob?.cancel()
        downloadJob = null
        appUpdateState.value = appUpdateState.value.copy(
            availableRelease = null,
            downloadState = ApkDownloadState.Idle,
            needsUnknownSourcesPermission = false
        )
    }

    fun consumePendingInstallIntent() {
        appUpdateState.value = appUpdateState.value.copy(pendingInstallIntent = null)
    }

    fun consumePendingUnknownSourcesIntent() {
        appUpdateState.value = appUpdateState.value.copy(pendingUnknownSourcesIntent = null)
    }

    private fun triggerInstallForFile(apkFile: File) {
        if (updateManager.canRequestPackageInstalls()) {
            appUpdateState.value = appUpdateState.value.copy(
                needsUnknownSourcesPermission = false,
                pendingInstallIntent = updateManager.buildInstallApkIntent(apkFile)
            )
        } else {
            appUpdateState.value = appUpdateState.value.copy(
                needsUnknownSourcesPermission = true,
                pendingUnknownSourcesIntent = updateManager.buildUnknownAppSourcesSettingsIntent()
            )
        }
    }

    // === Preferences ===
    fun setWeightIncrement(kg: Double) {
        viewModelScope.launch {
            settingsRepository.updateWeightIncrements(kg, (kg / 2.0).coerceAtLeast(0.5))
        }
    }

    fun setDumbbellVolumeMode(mode: DumbbellVolumeMode) {
        viewModelScope.launch {
            settingsRepository.updateDumbbellVolumeMode(mode)
            workoutRepository.recomputeAllPersonalRecords()
            snackbarMessage.value = "Updated dumbbell volume calculation"
        }
    }

    fun setBodyweight(kg: Double?) {
        viewModelScope.launch {
            settingsRepository.updateBodyweight(kg)
            workoutRepository.recomputeAllPersonalRecords()
            snackbarMessage.value = if (kg != null && kg > 0.0) {
                "Bodyweight saved: ${com.ironlog.fitnesstracker.domain.engine.VolumeCalculator.formatWeight(kg)} kg"
            } else {
                "Bodyweight cleared"
            }
        }
    }

    fun setAmoledBlack(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateAmoledBlack(enabled)
        }
    }

    fun setAppTheme(preset: AppThemePreset) {
        viewModelScope.launch {
            settingsRepository.updateAppTheme(preset)
        }
    }

    fun setExportPreset(preset: ExportRangePreset) {
        exportPreset.value = preset
    }

    fun setPdfPeriod(period: PdfReportPeriod) {
        pdfPeriod.value = period
    }

    fun currentExportRange(): ExportDateRange {
        val today = LocalDate.now()
        return when (exportPreset.value) {
            ExportRangePreset.ALL_TIME -> ExportDateRange(null, null)
            ExportRangePreset.THIS_MONTH -> ExportDateRange(
                startEpochDay = today.withDayOfMonth(1).toEpochDay(),
                endEpochDay = today.toEpochDay()
            )
            ExportRangePreset.LAST_3_MONTHS -> ExportDateRange(
                startEpochDay = today.minusMonths(3).toEpochDay(),
                endEpochDay = today.toEpochDay()
            )
            ExportRangePreset.THIS_YEAR -> ExportDateRange(
                startEpochDay = today.withDayOfYear(1).toEpochDay(),
                endEpochDay = today.toEpochDay()
            )
        }
    }

    // === Backup & Restore ===
    fun writeBackupToUri(uri: Uri) {
        viewModelScope.launch {
            isBusy.value = true
            val res = backupExportRepository.writeJsonBackupToUri(uri)
            isBusy.value = false
            snackbarMessage.value = res.fold(
                onSuccess = { "Full JSON backup saved successfully!" },
                onFailure = { "Backup failed: ${it.message}" }
            )
        }
    }

    fun inspectRestoreUri(uri: Uri) {
        viewModelScope.launch {
            isBusy.value = true
            val res = backupExportRepository.inspectBackupFromUri(uri)
            isBusy.value = false
            res.fold(
                onSuccess = { (payload, preview) ->
                    pendingRestore.value = PendingRestore(payload, preview)
                },
                onFailure = { err ->
                    snackbarMessage.value = "Invalid backup file: ${err.message}"
                }
            )
        }
    }

    fun confirmRestore(policy: ImportConflictPolicy) {
        val pending = pendingRestore.value ?: return
        viewModelScope.launch {
            isBusy.value = true
            pendingRestore.value = null
            val res = backupExportRepository.restoreFromPayload(pending.payload, policy)
            isBusy.value = false
            snackbarMessage.value = res.fold(
                onSuccess = { s ->
                    "Restore complete: ${s.workoutsImported} imported, ${s.workoutsUpdated} updated, ${s.workoutsSkipped} skipped (${s.setsImported} sets)."
                },
                onFailure = { "Restore failed: ${it.message}" }
            )
        }
    }

    fun cancelPendingRestore() {
        pendingRestore.value = null
    }

    // === Exports (Save via SAF) ===
    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            isBusy.value = true
            val res = backupExportRepository.exportCsvToUri(uri, currentExportRange())
            isBusy.value = false
            snackbarMessage.value = res.fold(
                onSuccess = { "CSV exported successfully!" },
                onFailure = { "CSV export failed: ${it.message}" }
            )
        }
    }

    fun exportXlsxToUri(uri: Uri) {
        viewModelScope.launch {
            isBusy.value = true
            val res = backupExportRepository.exportXlsxToUri(uri, currentExportRange())
            isBusy.value = false
            snackbarMessage.value = res.fold(
                onSuccess = { "Excel (.xlsx) workbook exported successfully!" },
                onFailure = { "Excel export failed: ${it.message}" }
            )
        }
    }

    fun exportPdfToUri(uri: Uri) {
        viewModelScope.launch {
            isBusy.value = true
            val range = when (pdfPeriod.value) {
                PdfReportPeriod.MONTHLY -> ExportDateRange(
                    LocalDate.now().withDayOfMonth(1).toEpochDay(),
                    LocalDate.now().toEpochDay()
                )
                PdfReportPeriod.YEARLY -> ExportDateRange(
                    LocalDate.now().withDayOfYear(1).toEpochDay(),
                    LocalDate.now().toEpochDay()
                )
                PdfReportPeriod.CUSTOM_RANGE -> currentExportRange()
            }
            val res = backupExportRepository.exportPdfToUri(uri, pdfPeriod.value, range)
            isBusy.value = false
            snackbarMessage.value = res.fold(
                onSuccess = { "PDF report saved successfully!" },
                onFailure = { "PDF export failed: ${it.message}" }
            )
        }
    }

    fun exportJsonToUri(uri: Uri) {
        viewModelScope.launch {
            isBusy.value = true
            val res = backupExportRepository.exportJsonToUri(uri, currentExportRange())
            isBusy.value = false
            snackbarMessage.value = res.fold(
                onSuccess = { "JSON data exported successfully!" },
                onFailure = { "JSON export failed: ${it.message}" }
            )
        }
    }

    fun shareExport(format: String) {
        viewModelScope.launch {
            isBusy.value = true
            val range = if (format.equals("PDF", ignoreCase = true) && pdfPeriod.value != PdfReportPeriod.CUSTOM_RANGE) {
                when (pdfPeriod.value) {
                    PdfReportPeriod.MONTHLY -> ExportDateRange(
                        LocalDate.now().withDayOfMonth(1).toEpochDay(),
                        LocalDate.now().toEpochDay()
                    )
                    PdfReportPeriod.YEARLY -> ExportDateRange(
                        LocalDate.now().withDayOfYear(1).toEpochDay(),
                        LocalDate.now().toEpochDay()
                    )
                    PdfReportPeriod.CUSTOM_RANGE -> currentExportRange()
                }
            } else {
                currentExportRange()
            }
            val res = backupExportRepository.createShareableExport(format, range, pdfPeriod.value)
            isBusy.value = false
            res.fold(
                onSuccess = { artifact -> shareArtifact.value = artifact },
                onFailure = { err -> snackbarMessage.value = "Share failed: ${err.message}" }
            )
        }
    }

    fun consumeShareArtifact() {
        shareArtifact.value = null
    }

    // === Exercise Library Management ===
    fun createExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: EquipmentType,
        category: WorkoutCategory,
        loadType: ExerciseLoadType,
        primaryMuscles: List<TargetMuscle>,
        secondaryMuscles: List<TargetMuscle>
    ) {
        viewModelScope.launch {
            when (
                val res = exerciseRepository.createExercise(
                    name = name,
                    muscleGroup = muscleGroup,
                    equipment = equipment,
                    category = category,
                    loadType = loadType,
                    primaryMuscles = primaryMuscles,
                    secondaryMuscles = secondaryMuscles
                )
            ) {
                is CreateExerciseResult.Created -> snackbarMessage.value = "Created ${res.exercise.name}"
                is CreateExerciseResult.Duplicate -> snackbarMessage.value = "${res.existing.name} already exists in ${res.existing.category.displayName}"
                is CreateExerciseResult.Invalid -> snackbarMessage.value = res.reason
            }
        }
    }

    fun updateExercise(exercise: ExerciseEntity) {
        viewModelScope.launch {
            val res = exerciseRepository.updateExercise(exercise)
            snackbarMessage.value = res.fold(
                onSuccess = { "Updated ${exercise.name} (past workouts preserved)" },
                onFailure = { it.message ?: "Update failed" }
            )
        }
    }

    fun archiveExercise(exerciseId: Long) {
        viewModelScope.launch {
            exerciseRepository.archiveExercise(exerciseId)
            snackbarMessage.value = "Exercise archived (historical data intact)"
        }
    }

    fun consumeSnackbar() {
        snackbarMessage.value = null
    }
}
