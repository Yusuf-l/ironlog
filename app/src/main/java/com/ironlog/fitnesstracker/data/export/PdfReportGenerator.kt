package com.ironlog.fitnesstracker.data.export

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import com.ironlog.fitnesstracker.domain.engine.VolumeCalculator
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Generates clean multi-page Monthly / Yearly / Custom Range PDF workout reports
 * using Android's built-in PdfDocument API (works offline on Android 8–15+).
 */
object PdfReportGenerator {

    private const val PAGE_WIDTH = 595 // A4 @ 72 DPI
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 40f
    private const val MARGIN_TOP = 44f
    private const val MARGIN_BOTTOM = 48f

    private val dateFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

    fun generateReport(
        outputStream: OutputStream,
        title: String,
        periodSubtitle: String,
        workouts: List<WorkoutWithExercises>,
        personalRecords: List<PersonalRecordEntity>,
        dumbbellVolumeMode: DumbbellVolumeMode
    ) {
        val document = PdfDocument()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 10.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0284C7")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 9.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            style = Paint.Style.FILL
        }

        var pageNumber = 1
        var currentPage = document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        )
        var canvas = currentPage.canvas
        var y = MARGIN_TOP

        fun drawFooter() {
            canvas.drawLine(MARGIN_X, PAGE_HEIGHT - 32f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 32f, linePaint)
            canvas.drawText(
                "IronLog Personal Fitness Report  •  Generated ${LocalDate.now().format(dateFmt)}",
                MARGIN_X,
                PAGE_HEIGHT - 18f,
                mutedPaint
            )
            canvas.drawText(
                "Page $pageNumber",
                PAGE_WIDTH - MARGIN_X - 40f,
                PAGE_HEIGHT - 18f,
                mutedPaint
            )
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                drawFooter()
                document.finishPage(currentPage)
                pageNumber++
                currentPage = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                canvas = currentPage.canvas
                y = MARGIN_TOP
            }
        }

        // Header
        canvas.drawText(title, MARGIN_X, y, titlePaint)
        y += 18f
        canvas.drawText(periodSubtitle, MARGIN_X, y, subtitlePaint)
        y += 12f
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
        y += 18f

        // KPI Summary Card
        val totalWorkouts = workouts.size
        val totalSets = workouts.sumOf { w -> w.exercises.sumOf { it.sets.size } }
        val totalVolume = workouts.sumOf { VolumeCalculator.calculateWorkoutVolume(it, dumbbellVolumeMode) }
        val pushCount = workouts.count { it.workout.category == WorkoutCategory.PUSH }
        val pullCount = workouts.count { it.workout.category == WorkoutCategory.PULL }
        val legCount = workouts.count { it.workout.category == WorkoutCategory.LEG_ABS }
        val cardioCount = workouts.count { it.workout.category == WorkoutCategory.CARDIO }

        canvas.drawRoundRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 66f, 8f, 8f, cardFillPaint)
        canvas.drawText("Workouts: $totalWorkouts", MARGIN_X + 14f, y + 22f, bodyBoldPaint)
        canvas.drawText("Total Sets: $totalSets", MARGIN_X + 165f, y + 22f, bodyBoldPaint)
        canvas.drawText(
            "Total Volume: ${VolumeCalculator.formatWeight(totalVolume)} kg",
            MARGIN_X + 315f,
            y + 22f,
            bodyBoldPaint
        )
        canvas.drawText(
            "Splits — Push: $pushCount  |  Pull: $pullCount  |  Leg & Abs: $legCount  |  Cardio: $cardioCount",
            MARGIN_X + 14f,
            y + 46f,
            bodyPaint
        )
        y += 86f

        // Personal Records Section
        if (personalRecords.isNotEmpty()) {
            ensureSpace(34f)
            canvas.drawText("Personal Records", MARGIN_X, y, sectionPaint)
            y += 16f
            val groupedPrs = personalRecords.groupBy { it.exerciseNameSnapshot }.entries.sortedBy { it.key }
            for ((exName, prs) in groupedPrs) {
                ensureSpace(16f)
                val isTimedEx = VolumeCalculator.isTimedHoldExercise(exName)
                val summary = prs.joinToString("  •  ") { pr ->
                    val valStr = when (pr.recordType) {
                        com.ironlog.fitnesstracker.data.local.entity.PersonalRecordType.MAX_WEIGHT ->
                            "Max ${VolumeCalculator.formatWeight(pr.value)} kg"
                        com.ironlog.fitnesstracker.data.local.entity.PersonalRecordType.MAX_REPS ->
                            if (isTimedEx) "Max ${pr.value.toInt()}s" else "Max ${pr.value.toInt()} reps"
                        com.ironlog.fitnesstracker.data.local.entity.PersonalRecordType.MAX_SET_VOLUME ->
                            "Set Vol ${VolumeCalculator.formatWeight(pr.value)} kg"
                        com.ironlog.fitnesstracker.data.local.entity.PersonalRecordType.ESTIMATED_1RM ->
                            "Est 1RM ${VolumeCalculator.formatWeight(pr.value)} kg"
                    }
                    valStr
                }
                canvas.drawText(exName, MARGIN_X, y, bodyBoldPaint)
                canvas.drawText(truncate(summary, 68), MARGIN_X + 150f, y, bodyPaint)
                y += 14f
            }
            y += 10f
        }

        // Detailed Workout Log Section
        ensureSpace(28f)
        canvas.drawText("Workout Sessions", MARGIN_X, y, sectionPaint)
        y += 18f

        if (workouts.isEmpty()) {
            canvas.drawText("No completed workouts recorded in this date range.", MARGIN_X, y, bodyPaint)
        } else {
            val chronological = workouts.sortedByDescending { it.workout.dateEpochDay }
            for (w in chronological) {
                ensureSpace(40f)
                val dateLabel = LocalDate.ofEpochDay(w.workout.dateEpochDay).format(dateFmt)
                val vol = VolumeCalculator.calculateWorkoutVolume(w, dumbbellVolumeMode)
                canvas.drawText(
                    "$dateLabel  —  ${w.workout.category.displayName}  (${VolumeCalculator.formatWeight(vol)} kg)",
                    MARGIN_X,
                    y,
                    bodyBoldPaint
                )
                y += 14f
                if (w.workout.notes.isNotBlank()) {
                    ensureSpace(14f)
                    canvas.drawText("Note: ${truncate(w.workout.notes, 85)}", MARGIN_X + 10f, y, mutedPaint)
                    y += 13f
                }

                for (we in w.orderedExercises) {
                    ensureSpace(16f)
                    val isTimed = VolumeCalculator.isTimedHoldExercise(we.workoutExercise.exerciseNameSnapshot)
                    val cardioType = VolumeCalculator.detectCardioType(we.workoutExercise.exerciseNameSnapshot, w.workout.category)
                    val setsSummary = if (we.workoutExercise.hasNoPerformanceRecord || we.orderedSets.isEmpty()) {
                        we.workoutExercise.notes.ifBlank { "No performance record" }
                    } else {
                        we.orderedSets.joinToString(", ") { s ->
                            VolumeCalculator.formatSetSummary(s, we.workoutExercise.loadTypeSnapshot, isTimed, cardioType)
                        }
                    }
                    canvas.drawText(
                        "• ${we.workoutExercise.exerciseNameSnapshot}: ${truncate(setsSummary, 72)}",
                        MARGIN_X + 10f,
                        y,
                        bodyPaint
                    )
                    y += 13f
                }
                y += 8f
                canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
                y += 12f
            }
        }

        drawFooter()
        document.finishPage(currentPage)
        document.writeTo(outputStream)
        document.close()
    }

    private fun truncate(text: String, maxLen: Int): String =
        if (text.length <= maxLen) text else text.take(maxLen - 1) + "…"
}
