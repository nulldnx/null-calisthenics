package com.nulldnx.calistenia

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutModelTest {

    @Test
    fun testCategoryFromString() {
        assertEquals(Category.JALON, Category.fromString("jalon"))
        assertEquals(Category.EMPUJE, Category.fromString("EMPUJE"))
        assertEquals(Category.PIERNA, Category.fromString("pierna"))
        assertEquals(Category.CORE, Category.fromString("core"))
        // fallback
        assertEquals(Category.JALON, Category.fromString("invalid"))
    }

    @Test
    fun testWorkoutItemTotalReps() {
        val ex = Exercise(id = 1, name = "Fondos", category = Category.EMPUJE, defaultRestSeconds = 90)
        val item = WorkoutItem(exercise = ex, targetSets = 4)
        item.completedReps.addAll(listOf(12, 10, 10, 8))

        assertEquals(40, item.totalReps)
        assertEquals(4, item.completedReps.size)
    }

    @Test
    fun testEmomConfiguration() {
        val ex = Exercise(id = 2, name = "Dominadas", category = Category.JALON, defaultRestSeconds = 90)
        val item = WorkoutItem(exercise = ex, mode = TrainingMode.EMOM, emomTotalRounds = 10, emomIntervalSeconds = 60)

        assertEquals(TrainingMode.EMOM, item.mode)
        assertEquals(10, item.emomTotalRounds)
        assertEquals(60, item.emomIntervalSeconds)
    }
}
