package com.nulldnx.calistenia

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream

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

    @Test
    fun testQuickTimerFormatting() {
        val timer1 = QuickTimer(id = 1, name = "Descanso corto", durationSeconds = 30)
        val timer2 = QuickTimer(id = 2, name = "Pausa larga", durationSeconds = 180)

        val mins1 = timer1.durationSeconds / 60
        val secs1 = timer1.durationSeconds % 60
        assertEquals("00:30", String.format("%02d:%02d", mins1, secs1))

        val mins2 = timer2.durationSeconds / 60
        val secs2 = timer2.durationSeconds % 60
        assertEquals("03:00", String.format("%02d:%02d", mins2, secs2))
    }

    @Test
    fun testSerializationIntegrity() {
        val ex = Exercise(id = 10, name = "Flexiones", category = Category.EMPUJE, defaultRestSeconds = 60)
        val item = WorkoutItem(exercise = ex, mode = TrainingMode.SERIES, targetSets = 3, restSeconds = 60)
        item.completedReps.add(15)
        item.completedReps.add(12)

        val baos = ByteArrayOutputStream()
        val oos = ObjectOutputStream(baos)
        oos.writeObject(item)
        oos.flush()

        val bais = ByteArrayInputStream(baos.toByteArray())
        val ois = ObjectInputStream(bais)
        val deserialized = ois.readObject() as WorkoutItem

        assertEquals(item.exercise.name, deserialized.exercise.name)
        assertEquals(item.targetSets, deserialized.targetSets)
        assertEquals(item.totalReps, deserialized.totalReps)
        assertEquals(2, deserialized.completedReps.size)
    }

    @Test
    fun testStopwatchElapsedTimeCalculation() {
        val previousElapsed = 5000L // 5 seconds
        val startTime = 10000L
        val now = 14500L // 4.5 seconds later
        val totalElapsed = previousElapsed + (now - startTime)
        assertEquals(9500L, totalElapsed)
    }

    @Test
    fun testTimerRemainingSecondsCalculation() {
        val targetEndTime = 50000L
        val currentTime = 32200L
        val remainingMillis = targetEndTime - currentTime
        val remainingSeconds = ((remainingMillis + 999) / 1000).toInt()
        assertEquals(18, remainingSeconds)
    }
}
