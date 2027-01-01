package com.ironlog.fitnesstracker.ui.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import com.ironlog.fitnesstracker.ui.theme.AppThemePreset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ironlog.fitnesstracker.BuildConfig
import com.ironlog.fitnesstracker.data.export.PdfReportPeriod
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.ImportConflictPolicy
import com.ironlog.fitnesstracker.data.local.entity.MuscleGroup
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.update.ApkDownloadState
import com.ironlog.fitnesstracker.data.update.AppReleaseInfo
import com.ironlog.fitnesstracker.data.update.GitHubUpdateManager
import com.ironlog.fitnesstracker.data.update.SemVerComparator
import com.ironlog.fitnesstracker.ui.components.CategoryBadge
import com.ironlog.fitnesstracker.ui.components.CreateCustomExerciseDialog
import com.ironlog.fitnesstracker.ui.components.DateFormatters
import com.ironlog.fitnesstracker.ui.components.MuscleTagRow
import com.ironlog.fitnesstracker.ui.theme.CoralNegative
import com.ironlog.fitnesstracker.ui.theme.CyanPrimary
import com.ironlog.fitnesstracker.ui.theme.EmeraldPositive
import com.ironlog.fitnesstracker.ui.theme.SurfaceBorder
import com.ironlog.fitnesstracker.ui.theme.SurfaceCard
import com.ironlog.fitnesstracker.ui.theme.SurfaceElevated
import com.ironlog.fitnesstracker.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showLibraryDialog by remember { mutableStateOf(false) }
    var showCreateExerciseDialog by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<ExerciseEntity?>(null) }

    val dateStamp = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd", Locale.US)) }

    // SAF launchers
    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.writeBackupToUri(uri) }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.inspectRestoreUri(uri) }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) viewModel.exportCsvToUri(uri) }

    val xlsxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri -> if (uri != null) viewModel.exportXlsxToUri(uri) }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> if (uri != null) viewModel.exportPdfToUri(uri) }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportJsonToUri(uri) }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    LaunchedEffect(state.shareArtifact) {
        state.shareArtifact?.let { artifact ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = artifact.mimeType
                putExtra(Intent.EXTRA_STREAM, artifact.uri)
                putExtra(Intent.EXTRA_SUBJECT, artifact.displayName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share ${artifact.displayName}"))
            viewModel.consumeShareArtifact()
        }
    }

    LaunchedEffect(state.appUpdate.pendingInstallIntent) {
        state.appUpdate.pendingInstallIntent?.let { installIntent ->
            runCatching { context.startActivity(installIntent) }
            viewModel.consumePendingInstallIntent()
        }
    }

    LaunchedEffect(state.appUpdate.pendingUnknownSourcesIntent) {
        state.appUpdate.pendingUnknownSourcesIntent?.let { settingsIntent ->
            runCatching { context.startActivity(settingsIntent) }
            viewModel.consumePendingUnknownSourcesIntent()
        }
    }

    // Update Available / Download & Install Dialog
    state.appUpdate.availableRelease?.let { release ->
        AppUpdateDialog(
            release = release,
            downloadState = state.appUpdate.downloadState,
            needsUnknownSourcesPermission = state.appUpdate.needsUnknownSourcesPermission,
            onDownloadAndUpdate = { viewModel.startUpdateDownload() },
            onRetryInstall = { viewModel.retryInstallDownloadedApk() },
            onOpenUnknownSources = { viewModel.requestUnknownSourcesSettings() },
            onCancelDownload = { viewModel.cancelUpdateDownload() },
            onDismiss = { viewModel.dismissUpdateDialog() }
        )
    }

    // Safe Restore Conflict Confirmation Dialog
    state.pendingRestore?.let { pending ->
        RestoreConflictDialog(
            pending = pending,
            onConfirm = { policy -> viewModel.confirmRestore(policy) },
            onDismiss = { viewModel.cancelPendingRestore() }
        )
    }

    if (showCreateExerciseDialog) {
        CreateCustomExerciseDialog(
            initialCategory = WorkoutCategory.PUSH,
            onSave = { name, muscle, equip, cat, lt, primary, secondary ->
                viewModel.createExercise(name, muscle, equip, cat, lt, primary, secondary)
                showCreateExerciseDialog = false
            },
            onDismiss = { showCreateExerciseDialog = false }
        )
    }

    editingExercise?.let { target ->
        EditExerciseDialog(
            exercise = target,
            onSave = { updated ->
                viewModel.updateExercise(updated)
                editingExercise = null
            },
            onDismiss = { editingExercise = null }
        )
    }

    if (showLibraryDialog) {
        ExerciseLibraryDialog(
            exercises = state.exercises,
            onAddNew = { showCreateExerciseDialog = true },
            onEdit = { editingExercise = it },
            onArchive = { viewModel.archiveExercise(it.id) },
            onDismiss = { showLibraryDialog = false }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Settings & Data",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                if (state.isBusy) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            // 1. Data Backup & Restore (SAF)
            item {
                SettingsSectionCard(title = "Backup & Restore (JSON)") {
                    Text(
                        text = "Export your entire offline database (workouts, sets, drop-set stages, exercises, notes, settings) to transfer to another Android phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    state.settings.lastBackupAtMillis?.let { ts ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Last backup: ${DateFormatters.formatTimestamp(ts)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPositive
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { backupLauncher.launch("ironlog_backup_$dateStamp.json") },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Backup")
                        }
                        OutlinedButton(
                            onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }
            }

            // 2. Multi-Format Export System (CSV, XLSX, PDF, JSON)
            item {
                SettingsSectionCard(title = "Export Workout Data") {
                    Text(
                        text = "Date Range",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExportRangePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = state.exportPreset == preset,
                                onClick = { viewModel.setExportPreset(preset) },
                                label = { Text(preset.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "PDF Report Period",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PdfReportPeriod.entries.forEach { period ->
                            FilterChip(
                                selected = state.pdfPeriod == period,
                                onClick = { viewModel.setPdfPeriod(period) },
                                label = { Text(period.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    ExportFormatRow(
                        title = "CSV Spreadsheet",
                        subtitle = "Structured workout & drop-set rows",
                        onSave = { csvLauncher.launch("ironlog_workouts_$dateStamp.csv") },
                        onShare = { viewModel.shareExport("CSV") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = SurfaceBorder)
                    ExportFormatRow(
                        title = "Excel Workbook (.xlsx)",
                        subtitle = "4 sheets: History, Exercises, PRs, Progress Stats",
                        onSave = { xlsxLauncher.launch("ironlog_workouts_$dateStamp.xlsx") },
                        onShare = { viewModel.shareExport("XLSX") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = SurfaceBorder)
                    ExportFormatRow(
                        title = "PDF Report",
                        subtitle = "${state.pdfPeriod.label} with KPIs, PRs & sessions",
                        onSave = { pdfLauncher.launch("ironlog_report_$dateStamp.pdf") },
                        onShare = { viewModel.shareExport("PDF") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = SurfaceBorder)
                    ExportFormatRow(
                        title = "JSON Export",
                        subtitle = "Machine-readable structured workout data",
                        onSave = { jsonExportLauncher.launch("ironlog_export_$dateStamp.json") },
                        onShare = { viewModel.shareExport("JSON") }
                    )
                }
            }

            // 3. Exercise Library Management
            item {
                SettingsSectionCard(title = "Exercise Library") {
                    Text(
                        text = "${state.exercises.size} active exercises across Push, Pull, and Leg & Abs. Editing or archiving never alters past workouts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showLibraryDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.FitnessCenter, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Manage Library")
                        }
                        Button(
                            onClick = { showCreateExerciseDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Exercise")
                        }
                    }
                }
            }

            // 4. Training Preferences
            item {
                SettingsSectionCard(title = "Training Preferences") {
                    Text(
                        text = "Quick Weight Increment",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1.25, 2.5, 5.0).forEach { step ->
                            FilterChip(
                                selected = state.settings.weightIncrementKg == step,
                                onClick = { viewModel.setWeightIncrement(step) },
                                label = { Text("${step} kg") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Single-Dumbbell Volume Calculation",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    DumbbellVolumeMode.entries.forEach { mode ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setDumbbellVolumeMode(mode) }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = state.settings.dumbbellVolumeMode == mode,
                                onClick = { viewModel.setDumbbellVolumeMode(mode) }
                            )
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = SurfaceBorder)
                    // Bodyweight (BW) Setting
                    var bwText by remember(state.settings.bodyweightKg) {
                        mutableStateOf(
                            state.settings.bodyweightKg?.let {
                                com.ironlog.fitnesstracker.domain.engine.VolumeCalculator.formatWeight(it)
                            }.orEmpty()
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bodyweight (BW)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Added to total volume only for full-BW bar/dip moves (Pull-ups, Chin-ups, Dips, Muscle-up); sets still show as BW",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        state.settings.bodyweightKg?.let { savedBw ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CyanPrimary.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "${com.ironlog.fitnesstracker.domain.engine.VolumeCalculator.formatWeight(savedBw)} kg",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyanPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = bwText,
                            onValueChange = { bwText = it },
                            placeholder = { Text("e.g. 79") },
                            suffix = { Text("kg") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val parsed = bwText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }
                                viewModel.setBodyweight(parsed)
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Save")
                        }
                        if (state.settings.bodyweightKg != null) {
                            TextButton(onClick = {
                                bwText = ""
                                viewModel.setBodyweight(null)
                            }) {
                                Text("Clear", color = CoralNegative)
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = SurfaceBorder)
                    Text(
                        text = "Cardio Units",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Choose speed and distance display units for Cardio sessions",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Speed Unit",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.ironlog.fitnesstracker.data.local.entity.CardioSpeedUnit.entries.forEach { unit ->
                            FilterChip(
                                selected = state.cardioSpeedUnit == unit,
                                onClick = { viewModel.setCardioSpeedUnit(unit) },
                                label = { Text(unit.label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Distance Unit",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.ironlog.fitnesstracker.data.local.entity.CardioDistanceUnit.entries.forEach { unit ->
                            FilterChip(
                                selected = state.cardioDistanceUnit == unit,
                                onClick = { viewModel.setCardioDistanceUnit(unit) },
                                label = { Text(unit.label) }
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = SurfaceBorder)
                    Text(
                        text = "App Theme",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Choose a color palette for the entire app",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemePreset.entries.forEach { preset ->
                            val selected = state.appTheme == preset
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) CyanPrimary.copy(alpha = 0.14f) else SurfaceElevated,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) CyanPrimary else SurfaceBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setAppTheme(preset) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = preset.previewBg,
                                        border = BorderStroke(1.dp, SurfaceBorder),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .background(preset.previewAccent, CircleShape)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = preset.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    RadioButton(
                                        selected = selected,
                                        onClick = { viewModel.setAppTheme(preset) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. App Updates (Manual GitHub Releases Check — 100% offline-first)
            item {
                SettingsSectionCard(title = "App Updates") {
                    Text(
                        text = "Current version: v${state.appUpdate.currentVersion} • Repository: ${GitHubUpdateManager.GITHUB_OWNER}/${GitHubUpdateManager.GITHUB_REPO}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "100% offline-first — IronLog only connects to GitHub when you tap the button below. Updates install in place without deleting your workouts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    state.appUpdate.statusText?.let { status ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.appUpdate.statusIsError) CoralNegative else EmeraldPositive
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.checkForUpdates() },
                        enabled = !state.appUpdate.isChecking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (state.appUpdate.isChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checking...")
                        } else {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Check for Updates")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "IronLog v${BuildConfig.VERSION_NAME} • 100% Offline • Local Room/SQLite Database",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CyanPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun ExportFormatRow(
    title: String,
    subtitle: String,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Row {
            IconButton(onClick = onSave) {
                Icon(Icons.Default.Download, contentDescription = "Save $title", tint = CyanPrimary)
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Default.Share, contentDescription = "Share $title", tint = TextSecondary)
            }
        }
    }
}

@Composable
private fun RestoreConflictDialog(
    pending: PendingRestore,
    onConfirm: (ImportConflictPolicy) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedPolicy by remember { mutableStateOf(ImportConflictPolicy.SKIP_DUPLICATES) }
    val p = pending.preview

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm Backup Restore") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Backup contains ${p.workoutCount} workouts, ${p.exerciseCount} exercises, ${p.setCount} sets, and ${p.dropStageCount} drop stages.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Current device has ${p.existingWorkoutCount} workout(s). Matching conflicts found: ${p.conflictingWorkoutCount}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (p.conflictingWorkoutCount > 0) CoralNegative else EmeraldPositive,
                    fontWeight = FontWeight.SemiBold
                )
                HorizontalDivider()
                ImportConflictPolicy.entries.forEach { policy ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPolicy = policy }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = selectedPolicy == policy,
                            onClick = { selectedPolicy = policy }
                        )
                        Column {
                            Text(policy.label, style = MaterialTheme.typography.titleSmall)
                            Text(policy.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedPolicy) }) {
                Text("Restore Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ExerciseLibraryDialog(
    exercises: List<ExerciseEntity>,
    onAddNew: () -> Unit,
    onEdit: (ExerciseEntity) -> Unit,
    onArchive: (ExerciseEntity) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Exercise Library")
                TextButton(onClick = onAddNew) {
                    Text("+ New")
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(exercises, key = { it.id }) { ex ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(ex.name, fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    CategoryBadge(ex.category)
                                }
                                Text(
                                    "${ex.equipment.displayName} • ${ex.loadType.shortLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                MuscleTagRow(
                                    primaryMuscles = ex.effectivePrimaryMuscles,
                                    secondaryMuscles = ex.secondaryMuscles,
                                    compact = true
                                )
                            }
                            Row {
                                IconButton(onClick = { onEdit(ex) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                                }
                                IconButton(onClick = { onArchive(ex) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Archive", tint = CoralNegative)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditExerciseDialog(
    exercise: ExerciseEntity,
    onSave: (ExerciseEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(exercise.name) }
    var category by remember { mutableStateOf(exercise.category) }
    var muscle by remember { mutableStateOf(exercise.muscleGroup) }
    var equip by remember { mutableStateOf(exercise.equipment) }
    var loadType by remember { mutableStateOf(exercise.loadType) }
    var primaryMuscles by remember { mutableStateOf(exercise.effectivePrimaryMuscles.toSet()) }
    var secondaryMuscles by remember { mutableStateOf(exercise.secondaryMuscles.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Exercise") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Exercise Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text("Category", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WorkoutCategory.entries.forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.displayName) })
                        }
                    }
                }
                item {
                    Text("Main Muscle Group", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MuscleGroup.entries.forEach { m ->
                            FilterChip(selected = muscle == m, onClick = { muscle = m }, label = { Text(m.displayName) })
                        }
                    }
                }
                item {
                    Text("Primary Target Muscles (+1.0)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        TargetMuscle.entries.forEach { tm ->
                            val isSelected = tm in primaryMuscles
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected && primaryMuscles.size > 1) {
                                        primaryMuscles = primaryMuscles - tm
                                    } else {
                                        primaryMuscles = primaryMuscles + tm
                                        secondaryMuscles = secondaryMuscles - tm
                                    }
                                },
                                label = { Text(tm.shortName) }
                            )
                        }
                    }
                }
                item {
                    Text("Secondary Muscles (+0.5)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        TargetMuscle.entries.filterNot { it in primaryMuscles }.forEach { tm ->
                            val isSelected = tm in secondaryMuscles
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    secondaryMuscles = if (isSelected) secondaryMuscles - tm else secondaryMuscles + tm
                                },
                                label = { Text(tm.shortName) }
                            )
                        }
                    }
                }
                item {
                    Text("Equipment", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EquipmentType.entries.forEach { eq ->
                            FilterChip(selected = equip == eq, onClick = { equip = eq }, label = { Text(eq.displayName) })
                        }
                    }
                }
                item {
                    Text("Load Mode", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExerciseLoadType.entries.forEach { lt ->
                            FilterChip(selected = loadType == lt, onClick = { loadType = lt }, label = { Text(lt.displayName) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            exercise.copy(
                                name = name.trim(),
                                category = category,
                                muscleGroup = muscle,
                                equipment = equip,
                                loadType = loadType,
                                primaryMuscles = primaryMuscles.toList(),
                                secondaryMuscles = secondaryMuscles.toList()
                            )
                        )
                    }
                },
                enabled = name.isNotBlank()
            ) { Text("Save Changes") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AppUpdateDialog(
    release: AppReleaseInfo,
    downloadState: ApkDownloadState,
    needsUnknownSourcesPermission: Boolean,
    onDownloadAndUpdate: () -> Unit,
    onRetryInstall: () -> Unit,
    onOpenUnknownSources: () -> Unit,
    onCancelDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDownloading = downloadState is ApkDownloadState.Downloading
    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        icon = {
            Icon(
                Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = CyanPrimary
            )
        },
        title = {
            Column {
                Text("Update Available: ${release.versionTag}", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${release.apkName} • ${SemVerComparator.formatFileSize(release.apkSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Release Notes",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = release.releaseNotes,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                when (downloadState) {
                    is ApkDownloadState.Idle -> {
                        Text(
                            text = "Installing over your current version preserves all workout history, personal records, and settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    is ApkDownloadState.Downloading -> {
                        val pctText = downloadState.progressFraction?.let { "${(it * 100).toInt()}%" } ?: "..."
                        Text(
                            text = "Downloading APK... $pctText (${SemVerComparator.formatFileSize(downloadState.downloadedBytes)} / ${SemVerComparator.formatFileSize(downloadState.totalBytes)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanPrimary
                        )
                        if (downloadState.progressFraction != null) {
                            LinearProgressIndicator(
                                progress = { downloadState.progressFraction },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                    is ApkDownloadState.Downloaded -> {
                        Text(
                            text = if (needsUnknownSourcesPermission) {
                                "APK downloaded! Enable 'Allow from this source' for IronLog in Android settings, then tap Install Update below."
                            } else {
                                "APK downloaded and ready. Tap Install Update if the Android installer didn't open automatically."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (needsUnknownSourcesPermission) CoralNegative else EmeraldPositive
                        )
                    }
                    is ApkDownloadState.Failed -> {
                        Text(
                            text = downloadState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralNegative
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (downloadState) {
                is ApkDownloadState.Idle, is ApkDownloadState.Failed -> {
                    Button(onClick = onDownloadAndUpdate) {
                        Text("Download & Update")
                    }
                }
                is ApkDownloadState.Downloading -> {
                    TextButton(onClick = onCancelDownload) {
                        Text("Cancel Download", color = CoralNegative)
                    }
                }
                is ApkDownloadState.Downloaded -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (needsUnknownSourcesPermission) {
                            OutlinedButton(onClick = onOpenUnknownSources) {
                                Text("Open Settings")
                            }
                        }
                        Button(onClick = onRetryInstall) {
                            Text("Install Update")
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (!isDownloading) {
                TextButton(onClick = onDismiss) { Text("Later") }
            }
        }
    )
}
