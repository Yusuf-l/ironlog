package com.ironlog.fitnesstracker.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.ironlog.fitnesstracker.BuildConfig
import com.ironlog.fitnesstracker.data.export.BackupPreviewSummary
import com.ironlog.fitnesstracker.data.export.CsvExporter
import com.ironlog.fitnesstracker.data.export.ExportDateRange
import com.ironlog.fitnesstracker.data.export.IronLogBackupPayload
import com.ironlog.fitnesstracker.data.export.JsonBackupManager
import com.ironlog.fitnesstracker.data.export.PdfReportGenerator
import com.ironlog.fitnesstracker.data.export.PdfReportPeriod
import com.ironlog.fitnesstracker.data.export.RestoreSummary
import com.ironlog.fitnesstracker.data.export.XlsxExporter
import com.ironlog.fitnesstracker.data.local.dao.ExerciseDao
import com.ironlog.fitnesstracker.data.local.dao.PersonalRecordDao
import com.ironlog.fitnesstracker.data.local.dao.UserSettingsDao
import com.ironlog.fitnesstracker.data.local.dao.WorkoutDao
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.ImportConflictPolicy
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class ExportedFileArtifact(
    val uri: Uri,
    val mimeType: String,
    val displayName: String
)

@Singleton
class BackupExportRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val workoutDao: WorkoutDao,
    private val exerciseDao: ExerciseDao,
    private val personalRecordDao: PersonalRecordDao,
    private val userSettingsDao: UserSettingsDao,
    private val jsonBackupManager: JsonBackupManager,
    private val settingsRepository: SettingsRepository
) {
    private val fileStampFmt = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.US)

    suspend fun writeJsonBackupToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val content = jsonBackupManager.createFullBackupJson(BuildConfig.VERSION_NAME)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Unable to open selected backup destination.")
            settingsRepository.recordBackupTimestamp()
        }
    }

    suspend fun inspectBackupFromUri(uri: Uri): Result<Pair<IronLogBackupPayload, BackupPreviewSummary>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Unable to read selected backup file.")
                val payload = jsonBackupManager.parseBackupJson(raw).getOrThrow()
                val preview = jsonBackupManager.inspectBackup(payload)
                payload to preview
            }
        }

    suspend fun restoreFromPayload(
        payload: IronLogBackupPayload,
        policy: ImportConflictPolicy
    ): Result<RestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            jsonBackupManager.restoreBackup(payload, policy)
        }
    }

    suspend fun exportCsvToUri(uri: Uri, range: ExportDateRange): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (workouts, mode) = loadFilteredWorkoutsAndMode(range)
                val csv = CsvExporter.export(workouts, mode)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: error("Unable to open CSV destination.")
            }
        }

    suspend fun exportXlsxToUri(uri: Uri, range: ExportDateRange): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (workouts, mode) = loadFilteredWorkoutsAndMode(range)
                val exercises = exerciseDao.getAllExercises()
                val prs = personalRecordDao.getAllPersonalRecords()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    XlsxExporter.writeWorkbook(out, workouts, exercises, prs, mode)
                    out.flush()
                } ?: error("Unable to open Excel destination.")
            }
        }

    suspend fun exportJsonToUri(uri: Uri, range: ExportDateRange): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val content = jsonBackupManager.createFilteredExportJson(range, BuildConfig.VERSION_NAME)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: error("Unable to open JSON destination.")
            }
        }

    suspend fun exportPdfToUri(
        uri: Uri,
        period: PdfReportPeriod,
        range: ExportDateRange
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val (workouts, mode) = loadFilteredWorkoutsAndMode(range)
            val prs = personalRecordDao.getAllPersonalRecords()
            val (title, subtitle) = buildPdfTitles(period, range)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                PdfReportGenerator.generateReport(out, title, subtitle, workouts, prs, mode)
                out.flush()
            } ?: error("Unable to open PDF destination.")
        }
    }

    suspend fun createShareableExport(
        format: String,
        range: ExportDateRange,
        pdfPeriod: PdfReportPeriod = PdfReportPeriod.MONTHLY
    ): Result<ExportedFileArtifact> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val stamp = LocalDate.now().format(fileStampFmt)
            val (workouts, mode) = loadFilteredWorkoutsAndMode(range)

            val (file, mime) = when (format.uppercase(Locale.US)) {
                "CSV" -> {
                    val f = File(dir, "ironlog_workouts_$stamp.csv")
                    f.writeText(CsvExporter.export(workouts, mode), Charsets.UTF_8)
                    f to "text/csv"
                }
                "XLSX" -> {
                    val f = File(dir, "ironlog_workouts_$stamp.xlsx")
                    val exercises = exerciseDao.getAllExercises()
                    val prs = personalRecordDao.getAllPersonalRecords()
                    f.outputStream().use { out ->
                        XlsxExporter.writeWorkbook(out, workouts, exercises, prs, mode)
                    }
                    f to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                }
                "PDF" -> {
                    val f = File(dir, "ironlog_report_$stamp.pdf")
                    val prs = personalRecordDao.getAllPersonalRecords()
                    val (title, subtitle) = buildPdfTitles(pdfPeriod, range)
                    f.outputStream().use { out ->
                        PdfReportGenerator.generateReport(out, title, subtitle, workouts, prs, mode)
                    }
                    f to "application/pdf"
                }
                else -> {
                    val f = File(dir, "ironlog_export_$stamp.json")
                    f.writeText(jsonBackupManager.createFilteredExportJson(range, BuildConfig.VERSION_NAME), Charsets.UTF_8)
                    f to "application/json"
                }
            }

            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            ExportedFileArtifact(uri = shareUri, mimeType = mime, displayName = file.name)
        }
    }

    private suspend fun loadFilteredWorkoutsAndMode(
        range: ExportDateRange
    ): Pair<List<WorkoutWithExercises>, DumbbellVolumeMode> {
        val mode = userSettingsDao.getSettings()?.dumbbellVolumeMode ?: DumbbellVolumeMode.SINGLE_AS_ENTERED
        val workouts = workoutDao.getAllWorkoutsWithDetails().filter { w ->
            (range.startEpochDay == null || w.workout.dateEpochDay >= range.startEpochDay) &&
                (range.endEpochDay == null || w.workout.dateEpochDay <= range.endEpochDay)
        }
        return workouts to mode
    }

    private fun buildPdfTitles(period: PdfReportPeriod, range: ExportDateRange): Pair<String, String> {
        val fmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
        val rangeText = when {
            range.startEpochDay != null && range.endEpochDay != null ->
                "${LocalDate.ofEpochDay(range.startEpochDay).format(fmt)} – ${LocalDate.ofEpochDay(range.endEpochDay).format(fmt)}"
            range.startEpochDay != null ->
                "From ${LocalDate.ofEpochDay(range.startEpochDay).format(fmt)}"
            range.endEpochDay != null ->
                "Up to ${LocalDate.ofEpochDay(range.endEpochDay).format(fmt)}"
            else -> "All Recorded Workouts"
        }
        return "IronLog — ${period.label}" to rangeText
    }
}
