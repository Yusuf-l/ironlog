package com.ironlog.fitnesstracker.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.ironlog.fitnesstracker.data.local.entity.DropSetStageEntity
import com.ironlog.fitnesstracker.data.local.entity.ExerciseSetEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutExerciseEntity

data class SetWithStages(
    @Embedded val set: ExerciseSetEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "setId"
    )
    val stages: List<DropSetStageEntity>
) {
    val orderedStages: List<DropSetStageEntity>
        get() = stages.sortedBy { it.stageOrder }
}

data class WorkoutExerciseWithSets(
    @Embedded val workoutExercise: WorkoutExerciseEntity,
    @Relation(
        entity = ExerciseSetEntity::class,
        parentColumn = "id",
        entityColumn = "workoutExerciseId"
    )
    val sets: List<SetWithStages>
) {
    val orderedSets: List<SetWithStages>
        get() = sets.sortedBy { it.set.setNumber }
}

data class WorkoutWithExercises(
    @Embedded val workout: WorkoutEntity,
    @Relation(
        entity = WorkoutExerciseEntity::class,
        parentColumn = "id",
        entityColumn = "workoutId"
    )
    val exercises: List<WorkoutExerciseWithSets>
) {
    val orderedExercises: List<WorkoutExerciseWithSets>
        get() = exercises.sortedBy { it.workoutExercise.orderIndex }
}
