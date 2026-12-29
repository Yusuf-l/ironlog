package com.ironlog.fitnesstracker.ui.workout

import com.ironlog.fitnesstracker.data.local.entity.EquipmentType
import com.ironlog.fitnesstracker.data.local.entity.ExerciseEntity
import com.ironlog.fitnesstracker.data.local.entity.MuscleGroup
import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutPlanSplitTest {

    private fun ex(name: String, group: MuscleGroup, cat: WorkoutCategory) = ExerciseEntity(
        id = 1,
        name = name,
        normalizedName = ExerciseEntity.normalizeExerciseName(name),
        muscleGroup = group,
        equipment = EquipmentType.MACHINE,
        category = cat
    )

    @Test
    fun splitMatching_separatesLegsAbsAndLegAndAbsAndGroupsCustomSplits() {
        val squat = ex("Smith Machine Squat", MuscleGroup.LEGS, WorkoutCategory.LEG_ABS)
        val crunch = ex("Cable Crunch", MuscleGroup.ABS, WorkoutCategory.LEG_ABS)
        val bench = ex("Barbell Bench Press", MuscleGroup.CHEST, WorkoutCategory.PUSH)
        val pushdown = ex("Triceps Pushdown", MuscleGroup.TRICEPS, WorkoutCategory.PUSH)
        val row = ex("Seated Row", MuscleGroup.BACK, WorkoutCategory.PULL)
        val curl = ex("Biceps Curl Machine", MuscleGroup.BICEPS, WorkoutCategory.PULL)

        // Legs only
        assertTrue(matchesSplitForPlan(squat, "Legs", WorkoutCategory.LEG_ABS))
        assertFalse(matchesSplitForPlan(crunch, "Legs", WorkoutCategory.LEG_ABS))
        assertFalse(matchesSplitForPlan(bench, "Legs", WorkoutCategory.LEG_ABS))

        // Abs only
        assertTrue(matchesSplitForPlan(crunch, "Abs", WorkoutCategory.LEG_ABS))
        assertFalse(matchesSplitForPlan(squat, "Abs", WorkoutCategory.LEG_ABS))

        // Leg & Abs together
        assertTrue(matchesSplitForPlan(squat, "Leg & Abs", WorkoutCategory.LEG_ABS))
        assertTrue(matchesSplitForPlan(crunch, "Leg & Abs", WorkoutCategory.LEG_ABS))
        assertFalse(matchesSplitForPlan(row, "Leg & Abs", WorkoutCategory.LEG_ABS))

        // Push / Pull
        assertTrue(matchesSplitForPlan(bench, "Push", WorkoutCategory.PUSH))
        assertTrue(matchesSplitForPlan(pushdown, "Push", WorkoutCategory.PUSH))
        assertFalse(matchesSplitForPlan(row, "Push", WorkoutCategory.PUSH))

        assertTrue(matchesSplitForPlan(row, "Pull", WorkoutCategory.PULL))
        assertTrue(matchesSplitForPlan(curl, "Pull", WorkoutCategory.PULL))
        assertFalse(matchesSplitForPlan(bench, "Pull", WorkoutCategory.PULL))

        // Custom Turkish/combo split
        assertTrue(matchesSplitForPlan(bench, "Göğüs & Triceps", WorkoutCategory.PUSH))
        assertTrue(matchesSplitForPlan(pushdown, "Göğüs & Triceps", WorkoutCategory.PUSH))
        assertFalse(matchesSplitForPlan(row, "Göğüs & Triceps", WorkoutCategory.PUSH))
    }
}
