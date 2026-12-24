package com.ironlog.fitnesstracker.domain.engine

import com.ironlog.fitnesstracker.data.local.entity.WorkoutCategory
import com.ironlog.fitnesstracker.data.local.entity.WorkoutEntity
import com.ironlog.fitnesstracker.data.local.entity.WorkoutStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class WorkoutCycleResolverTest {

    @Test
    fun emptyHistory_recommendsPush() {
        val status = WorkoutCycleResolver.resolve(emptyList())
        assertEquals(WorkoutCategory.PUSH, status.nextRecommendedCategory)
    }

    @Test
    fun seededHistoryDec18PullAndDec20Push_recommendsPullNext() {
        val workouts = listOf(
            WorkoutEntity(
                id = 1,
                dateEpochDay = LocalDate.of(2026, 12, 18).toEpochDay(),
                startedAtMillis = 1000L,
                finishedAtMillis = 2000L,
                category = WorkoutCategory.PULL,
                status = WorkoutStatus.COMPLETED
            ),
            WorkoutEntity(
                id = 2,
                dateEpochDay = LocalDate.of(2026, 12, 20).toEpochDay(),
                startedAtMillis = 3000L,
                finishedAtMillis = 4000L,
                category = WorkoutCategory.PUSH,
                status = WorkoutStatus.COMPLETED
            )
        )
        val status = WorkoutCycleResolver.resolve(workouts)
        assertEquals(WorkoutCategory.PUSH, status.lastCompletedCategory)
        assertEquals(WorkoutCategory.PULL, status.nextRecommendedCategory)
    }

    @Test
    fun fullCycleWrapsAroundPushPullLegAbs() {
        assertEquals(WorkoutCategory.PULL, WorkoutCycleResolver.nextAfter(WorkoutCategory.PUSH))
        assertEquals(WorkoutCategory.LEG_ABS, WorkoutCycleResolver.nextAfter(WorkoutCategory.PULL))
        assertEquals(WorkoutCategory.PUSH, WorkoutCycleResolver.nextAfter(WorkoutCategory.LEG_ABS))
    }
}
