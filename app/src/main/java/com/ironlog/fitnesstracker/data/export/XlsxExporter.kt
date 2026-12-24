package com.ironlog.fitnesstracker.data.export

import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordEntity
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import com.ironlog.fitnesstracker.domain.engine.OneRmCalculator
import com.ironlog.fitnesstracker.domain.engine.VolumeCalculator
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin spec-compliant OOXML (.xlsx) workbook generator with zero heavy dependencies.
 * Creates 4 separate worksheets:
 * 1. Workout History
 * 2. Exercise Records
 * 3. Personal Records
 * 4. Progress Statistics
 */
object XlsxExporter {

    private val isoDate = DateTimeFormatter.ISO_LOCAL_DATE

    private sealed class CellValue {
        data class Text(val text: String, val bold: Boolean = false) : CellValue()
        data class Number(val number: Double) : CellValue()
        data object Blank : CellValue()
    }

    fun writeWorkbook(
        outputStream: OutputStream,
        workouts: List<WorkoutWithExercises>,
        exercises: List<ExerciseEntity>,
        personalRecords: List<PersonalRecordEntity>,
        dumbbellVolumeMode: DumbbellVolumeMode
    ) {
        val sheet1Rows = buildWorkoutHistoryRows(workouts, dumbbellVolumeMode)
        val sheet2Rows = buildExerciseRecordsRows(workouts, dumbbellVolumeMode)
        val sheet3Rows = buildPersonalRecordsRows(personalRecords)
        val sheet4Rows = buildProgressStatsRows(workouts, exercises, dumbbellVolumeMode)

        val sheets = listOf(
            "Workout History" to sheet1Rows,
            "Exercise Records" to sheet2Rows,
            "Personal Records" to sheet3Rows,
            "Progress Statistics" to sheet4Rows
        )

        ZipOutputStream(outputStream).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", contentTypesXml(sheets.size))
            writeZipEntry(zip, "_rels/.rels", rootRelsXml())
            writeZipEntry(zip, "xl/workbook.xml", workbookXml(sheets.map { it.first }))
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml(sheets.size))
            writeZipEntry(zip, "xl/styles.xml", stylesXml())
            sheets.forEachIndexed { idx, (_, rows) ->
                writeZipEntry(zip, "xl/worksheets/sheet${idx + 1}.xml", worksheetXml(rows))
            }
        }
    }

    private fun buildWorkoutHistoryRows(
        workouts: List<WorkoutWithExercises>,
        mode: DumbbellVolumeMode
    ): List<List<CellValue>> {
        val rows = mutableListOf<List<CellValue>>()
        rows.add(
            headerRow(
                "Date", "Category", "Status", "Exercises", "Total Sets",
                "Total Volume (kg)", "Notes"
            )
        )
        workouts.sortedByDescending { it.workout.dateEpochDay }.forEach { w ->
            val date = LocalDate.ofEpochDay(w.workout.dateEpochDay).format(isoDate)
            val totalSets = w.exercises.sumOf { it.sets.size }
            val volume = VolumeCalculator.calculateWorkoutVolume(w, mode)
            rows.add(
                listOf(
                    CellValue.Text(date),
                    CellValue.Text(w.workout.category.displayName),
                    CellValue.Text(w.workout.status.name),
                    CellValue.Number(w.exercises.size.toDouble()),
                    CellValue.Number(totalSets.toDouble()),
                    CellValue.Number(round2(volume)),
                    CellValue.Text(w.workout.notes)
                )
            )
        }
        return rows
    }

    private fun buildExerciseRecordsRows(
        workouts: List<WorkoutWithExercises>,
        mode: DumbbellVolumeMode
    ): List<List<CellValue>> {
        val rows = mutableListOf<List<CellValue>>()
        rows.add(
            headerRow(
                "Date", "Category", "Exercise", "Muscle Group", "Equipment", "Load Type",
                "Set #", "Set Type", "Stage #", "Weight (kg)", "Added Weight (kg)",
                "Reps", "Volume (kg)", "Est. 1RM (kg)", "Notes"
            )
        )
        val sorted = workouts.sortedBy { it.workout.dateEpochDay }
        for (w in sorted) {
            val date = LocalDate.ofEpochDay(w.workout.dateEpochDay).format(isoDate)
            for (we in w.orderedExercises) {
                val lt = we.workoutExercise.loadTypeSnapshot
                if (we.workoutExercise.hasNoPerformanceRecord || we.orderedSets.isEmpty()) {
                    rows.add(
                        listOf(
                            CellValue.Text(date),
                            CellValue.Text(w.workout.category.displayName),
                            CellValue.Text(we.workoutExercise.exerciseNameSnapshot),
                            CellValue.Text(we.workoutExercise.muscleGroupSnapshot.displayName),
                            CellValue.Text(we.workoutExercise.equipmentSnapshot.displayName),
                            CellValue.Text(lt.displayName),
                            CellValue.Blank,
                            CellValue.Text("No Record"),
                            CellValue.Blank,
                            CellValue.Blank,
                            CellValue.Blank,
                            CellValue.Blank,
                            CellValue.Blank,
                            CellValue.Blank,
                            CellValue.Text(we.workoutExercise.notes)
                        )
                    )
                    continue
                }
                for (s in we.orderedSets) {
                    val set = s.set
                    if (set.setType == SetType.DROP_SET && s.stages.isNotEmpty()) {
                        val mult = VolumeCalculator.dumbbellMultiplier(lt, mode)
                        for (stage in s.orderedStages) {
                            val vol = if (stage.weightKg != null && stage.reps != null && stage.weightKg > 0 && stage.reps > 0) {
                                CellValue.Number(round2(stage.weightKg * mult * stage.reps))
                            } else CellValue.Blank
                            val e1rm = OneRmCalculator.calculateEpley(stage.weightKg, stage.reps)
                                ?.let { CellValue.Number(round2(it)) } ?: CellValue.Blank
                            rows.add(
                                listOf(
                                    CellValue.Text(date),
                                    CellValue.Text(w.workout.category.displayName),
                                    CellValue.Text(we.workoutExercise.exerciseNameSnapshot),
                                    CellValue.Text(we.workoutExercise.muscleGroupSnapshot.displayName),
                                    CellValue.Text(we.workoutExercise.equipmentSnapshot.displayName),
                                    CellValue.Text(lt.displayName),
                                    CellValue.Number(set.setNumber.toDouble()),
                                    CellValue.Text("Drop Set"),
                                    CellValue.Number(stage.stageOrder.toDouble()),
                                    stage.weightKg?.let { CellValue.Number(it) } ?: CellValue.Blank,
                                    CellValue.Blank,
                                    stage.reps?.let { CellValue.Number(it.toDouble()) } ?: CellValue.Blank,
                                    vol,
                                    e1rm,
                                    CellValue.Text(set.notes.ifBlank { we.workoutExercise.notes })
                                )
                            )
                        }
                    } else {
                        val vol = VolumeCalculator.calculateSetVolume(s, lt, mode).weightedVolumeKg
                            ?.let { CellValue.Number(round2(it)) } ?: CellValue.Blank
                        val e1rm = OneRmCalculator.calculateBestSet1Rm(s, lt)
                            ?.let { CellValue.Number(round2(it)) } ?: CellValue.Blank
                        rows.add(
                            listOf(
                                CellValue.Text(date),
                                CellValue.Text(w.workout.category.displayName),
                                CellValue.Text(we.workoutExercise.exerciseNameSnapshot),
                                CellValue.Text(we.workoutExercise.muscleGroupSnapshot.displayName),
                                CellValue.Text(we.workoutExercise.equipmentSnapshot.displayName),
                                CellValue.Text(lt.displayName),
                                CellValue.Number(set.setNumber.toDouble()),
                                CellValue.Text(set.setType.displayName),
                                CellValue.Number(1.0),
                                set.weightKg?.let { CellValue.Number(it) } ?: CellValue.Blank,
                                set.additionalWeightKg?.let { CellValue.Number(it) } ?: CellValue.Blank,
                                set.reps?.let { CellValue.Number(it.toDouble()) } ?: CellValue.Blank,
                                vol,
                                e1rm,
                                CellValue.Text(set.notes.ifBlank { we.workoutExercise.notes })
                            )
                        )
                    }
                }
            }
        }
        return rows
    }

    private fun buildPersonalRecordsRows(records: List<PersonalRecordEntity>): List<List<CellValue>> {
        val rows = mutableListOf<List<CellValue>>()
        rows.add(
            headerRow(
                "Exercise", "Record Type", "Value", "Weight (kg)", "Reps", "Date Achieved"
            )
        )
        records.sortedWith(
            compareBy<PersonalRecordEntity> { it.exerciseNameSnapshot }
                .thenBy { it.recordType.ordinal }
        ).forEach { pr ->
            rows.add(
                listOf(
                    CellValue.Text(pr.exerciseNameSnapshot),
                    CellValue.Text(pr.recordType.displayName),
                    CellValue.Number(round2(pr.value)),
                    pr.weightKg?.let { CellValue.Number(it) } ?: CellValue.Blank,
                    pr.reps?.let { CellValue.Number(it.toDouble()) } ?: CellValue.Blank,
                    CellValue.Text(LocalDate.ofEpochDay(pr.achievedDateEpochDay).format(isoDate))
                )
            )
        }
        return rows
    }

    private fun buildProgressStatsRows(
        workouts: List<WorkoutWithExercises>,
        exercises: List<ExerciseEntity>,
        mode: DumbbellVolumeMode
    ): List<List<CellValue>> {
        val rows = mutableListOf<List<CellValue>>()
        rows.add(
            headerRow(
                "Exercise", "Category", "Muscle Group", "Sessions",
                "Best Weight (kg)", "Best Est. 1RM (kg)", "Total Reps", "Cumulative Volume (kg)"
            )
        )
        for (ex in exercises.sortedBy { it.name }) {
            val appearances = workouts.flatMap { w ->
                w.orderedExercises.filter { we ->
                    we.workoutExercise.exerciseId == ex.id ||
                        ExerciseEntity.normalizeExerciseName(we.workoutExercise.exerciseNameSnapshot) == ex.normalizedName
                }
            }
            if (appearances.isEmpty()) continue

            var bestWeight: Double? = null
            var best1Rm: Double? = null
            var totalReps = 0
            var totalVol = 0.0
            var hasVol = false

            for (we in appearances) {
                if (we.workoutExercise.hasNoPerformanceRecord) continue
                VolumeCalculator.calculateExerciseVolume(we, mode)?.let {
                    totalVol += it
                    hasVol = true
                }
                VolumeCalculator.calculateExerciseTotalReps(we)?.let { totalReps += it }
                for (s in we.orderedSets) {
                    val lt = we.workoutExercise.loadTypeSnapshot
                    val wVal = if (s.set.setType == SetType.DROP_SET && s.stages.isNotEmpty()) {
                        s.orderedStages.mapNotNull { it.weightKg }.maxOrNull()
                    } else s.set.weightKg ?: s.set.additionalWeightKg
                    if (wVal != null && wVal > 0 && !(s.set.isApproximate && s.set.reps == null)) {
                        bestWeight = maxOf(bestWeight ?: 0.0, wVal)
                    }
                    OneRmCalculator.calculateBestSet1Rm(s, lt)?.let {
                        best1Rm = maxOf(best1Rm ?: 0.0, it)
                    }
                }
            }

            rows.add(
                listOf(
                    CellValue.Text(ex.name),
                    CellValue.Text(ex.category.displayName),
                    CellValue.Text(ex.muscleGroup.displayName),
                    CellValue.Number(appearances.size.toDouble()),
                    bestWeight?.let { CellValue.Number(round2(it)) } ?: CellValue.Blank,
                    best1Rm?.let { CellValue.Number(round2(it)) } ?: CellValue.Blank,
                    if (totalReps > 0) CellValue.Number(totalReps.toDouble()) else CellValue.Blank,
                    if (hasVol) CellValue.Number(round2(totalVol)) else CellValue.Blank
                )
            )
        }
        return rows
    }

    private fun headerRow(vararg titles: String): List<CellValue> =
        titles.map { CellValue.Text(it, bold = true) }

    private fun worksheetXml(rows: List<List<CellValue>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rowIdx, cols ->
            val rNum = rowIdx + 1
            sb.append("""<row r="$rNum">""")
            cols.forEachIndexed { colIdx, cell ->
                val ref = "${colName(colIdx)}$rNum"
                when (cell) {
                    is CellValue.Blank -> Unit
                    is CellValue.Number -> {
                        sb.append("""<c r="$ref"><v>${formatNum(cell.number)}</v></c>""")
                    }
                    is CellValue.Text -> {
                        val styleAttr = if (cell.bold) """ s="1"""" else ""
                        sb.append("""<c r="$ref" t="inlineStr"$styleAttr><is><t>${escapeXml(cell.text)}</t></is></c>""")
                    }
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun contentTypesXml(sheetCount: Int): String {
        val sheetOverrides = (1..sheetCount).joinToString("") { i ->
            """<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
            """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
            """<Default Extension="xml" ContentType="application/xml"/>""" +
            """<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""" +
            """<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""" +
            sheetOverrides +
            """</Types>"""
    }

    private fun rootRelsXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
            """</Relationships>"""

    private fun workbookXml(names: List<String>): String {
        val sheetsXml = names.mapIndexed { idx, name ->
            """<sheet name="${escapeXml(name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>"""
        }.joinToString("")
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""" +
            """<sheets>$sheetsXml</sheets></workbook>"""
    }

    private fun workbookRelsXml(sheetCount: Int): String {
        val sheetRels = (1..sheetCount).joinToString("") { i ->
            """<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>"""
        }
        val styleId = sheetCount + 1
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            sheetRels +
            """<Relationship Id="rId$styleId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""" +
            """</Relationships>"""
    }

    private fun stylesXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
            """<fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts>""" +
            """<fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>""" +
            """<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""" +
            """<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""" +
            """<cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/></cellXfs>""" +
            """</styleSheet>"""

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun colName(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A' + (n % 26)))
            n = n / 26 - 1
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun round2(v: Double): Double = Math.round(v * 100.0) / 100.0

    private fun formatNum(v: Double): String =
        if (v % 1.0 == 0.0) v.toLong().toString() else String.format(Locale.US, "%.2f", v)
}
