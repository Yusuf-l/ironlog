package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.entity.WorkoutEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus
import com.ironlog.fitnesstracker.domain.model.CycleStatus

/**
 * Determines the next workout strictly from the last completed workout:
 * Push -> Pull -> Leg & Abs -> Repeat.
 * Never depends on fixed weekdays.
 */
object WorkoutCycleResolver {
    val DEFAULT_CYCLE: List<WorkoutCategory> = listOf(
        WorkoutCategory.PUSH,
        WorkoutCategory.PULL,
        WorkoutCategory.LEG_ABS
    )

    fun nextAfter(category: WorkoutCategory): WorkoutCategory {
        val idx = DEFAULT_CYCLE.indexOf(category)
        return if (idx == -1) {
            DEFAULT_CYCLE.first()
        } else {
            DEFAULT_CYCLE[(idx + 1) % DEFAULT_CYCLE.size]
        }
    }

    fun resolve(completedWorkouts: List<WorkoutEntity>): CycleStatus {
        val latestCompleted = completedWorkouts
            .filter { it.status == WorkoutStatus.COMPLETED && it.category in DEFAULT_CYCLE }
            .maxWithOrNull(
                compareBy<WorkoutEntity> { it.dateEpochDay }
                    .thenBy { it.finishedAtMillis ?: it.startedAtMillis }
            )

        if (latestCompleted == null) {
            return CycleStatus(
                cycleOrder = DEFAULT_CYCLE,
                lastCompletedCategory = null,
                lastCompletedDateEpochDay = null,
                currentPositionIndex = 0,
                nextRecommendedCategory = DEFAULT_CYCLE.first()
            )
        }

        val next = nextAfter(latestCompleted.category)
        val nextIndex = DEFAULT_CYCLE.indexOf(next).coerceAtLeast(0)

        return CycleStatus(
            cycleOrder = DEFAULT_CYCLE,
            lastCompletedCategory = latestCompleted.category,
            lastCompletedDateEpochDay = latestCompleted.dateEpochDay,
            currentPositionIndex = nextIndex,
            nextRecommendedCategory = next
        )
    }
}
