package com.ironlog.fitnesstracker.data.export

import com.ironlog.fitnesstracker.data.local.entity.DropSetStageEntity
import com.ironlog.fitnesstracker.data.local.entity.DumbbellVolumeMode
import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseLoadType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseSetEntity
import com.ironlog.fitnesstracker.data.local.entity.MuscleGroup
import com.ironlog.fitnesstracker.data.local.entity.SetType
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.entity.WorkoutEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus
import com.ironlog.fitnesstracker.data.local.relation.SetWithStages
import com.ironlog.fitnesstracker.data.local.relation.WorkoutExerciseWithSets
import com.ironlog.fitnesstracker.data.local.relation.WorkoutWithExercises
import com.ironlog.fitnesstracker.domain.engine.PersonalRecordEngine
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.zip.ZipInputStream

class ExportFormatTest {

    private fun sampleWorkout(): Pair<List<ExerciseEntity>, List<WorkoutWithExercises>> {
        val ex = ExerciseEntity(
            id = 1,
            name = "Z-Bar Biceps Curl",
            muscleGroup = MuscleGroup.BICEPS,
            equipment = EquipmentType.EZ_BAR,
            category = WorkoutCategory.PULL,
            loadType = ExerciseLoadType.STANDARD
        )
        val dropSet = SetWithStages(
            set = ExerciseSetEntity(
                id = 10,
                workoutExerciseId = 100,
                setNumber = 3,
                setType = SetType.DROP_SET,
                weightKg = 35.0,
                reps = 4
            ),
            stages = listOf(
                DropSetStageEntity(1, 10, 1, 35.0, 4),
                DropSetStageEntity(2, 10, 2, 25.0, 5)
            )
        )
        val w = WorkoutWithExercises(
            workout = WorkoutEntity(
                id = 1,
                dateEpochDay = LocalDate.of(2026, 12, 18).toEpochDay(),
                startedAtMillis = 1000L,
                finishedAtMillis = 2000L,
                category = WorkoutCategory.PULL,
                status = WorkoutStatus.COMPLETED
            ),
            exercises = listOf(
                WorkoutExerciseWithSets(
                    workoutExercise = WorkoutExerciseEntity(
                        id = 100,
                        workoutId = 1,
                        exerciseId = 1,
                        exerciseNameSnapshot = ex.name,
                        muscleGroupSnapshot = ex.muscleGroup,
                        equipmentSnapshot = ex.equipment,
                        loadTypeSnapshot = ex.loadType
                    ),
                    sets = listOf(dropSet)
                )
            )
        )
        return listOf(ex) to listOf(w)
    }

    @Test
    fun csvExporter_outputsBothDropSetStages() {
        val (_, workouts) = sampleWorkout()
        val csv = CsvExporter.export(workouts, DumbbellVolumeMode.SINGLE_AS_ENTERED)
        assertTrue(csv.contains("Z-Bar Biceps Curl"))
        assertTrue(csv.contains(",35,,4,"))
        assertTrue(csv.contains(",25,,5,"))
    }

    @Test
    fun xlsxExporter_createsValidFourSheetOpenXmlZip() {
        val (exercises, workouts) = sampleWorkout()
        val prs = PersonalRecordEngine.computeAllPersonalRecords(workouts)
        val out = ByteArrayOutputStream()
        XlsxExporter.writeWorkbook(out, workouts, exercises, prs, DumbbellVolumeMode.SINGLE_AS_ENTERED)

        val entries = mutableSetOf<String>()
        var workbookXml = ""
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries.add(entry.name)
                if (entry.name == "xl/workbook.xml") {
                    workbookXml = zis.readBytes().toString(Charsets.UTF_8)
                }
                entry = zis.nextEntry
            }
        }
        assertTrue(entries.contains("[Content_Types].xml"))
        assertTrue(entries.contains("xl/worksheets/sheet1.xml"))
        assertTrue(entries.contains("xl/worksheets/sheet2.xml"))
        assertTrue(entries.contains("xl/worksheets/sheet3.xml"))
        assertTrue(entries.contains("xl/worksheets/sheet4.xml"))
        assertTrue(workbookXml.contains("Workout History"))
        assertTrue(workbookXml.contains("Exercise Records"))
        assertTrue(workbookXml.contains("Personal Records"))
        assertTrue(workbookXml.contains("Progress Statistics"))
    }
}
