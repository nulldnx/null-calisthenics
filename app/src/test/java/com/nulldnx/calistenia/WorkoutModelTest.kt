package com.nulldnx.calistenia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        val timer1 = QuickTimer(id = 1, name = "Short rest", durationSeconds = 30)
        val timer2 = QuickTimer(id = 2, name = "Long pause", durationSeconds = 180)

        val mins1 = timer1.durationSeconds / 60
        val secs1 = timer1.durationSeconds % 60
        assertEquals("00:30", String.format("%02d:%02d", mins1, secs1))

        val mins2 = timer2.durationSeconds / 60
        val secs2 = timer2.durationSeconds % 60
        assertEquals("03:00", String.format("%02d:%02d", mins2, secs2))
    }

    @Test
    fun testQuickTimerWithDelay() {
        val deadHang = QuickTimer(id = 5, name = "Dead hang", durationSeconds = 20, delaySeconds = 5)
        assertEquals(20, deadHang.durationSeconds)
        assertEquals(5, deadHang.delaySeconds)
    }

    @Test
    fun testSetTypeEnumAndFromCount() {
        assertEquals(SetType.NORMAL, SetType.fromCount(1))
        assertEquals(SetType.BISERIE, SetType.fromCount(2))
        assertEquals(SetType.TRISERIE, SetType.fromCount(3))
        assertEquals(SetType.CUATRISERIE, SetType.fromCount(4))
        assertEquals(SetType.NORMAL, SetType.fromCount(99)) // default fallback

        assertEquals(1, SetType.NORMAL.subSetsCount)
        assertEquals(2, SetType.BISERIE.subSetsCount)
        assertEquals(3, SetType.TRISERIE.subSetsCount)
        assertEquals(4, SetType.CUATRISERIE.subSetsCount)
    }

    @Test
    fun testWorkoutItemBiserieConfiguration() {
        val ex = Exercise(id = 3, name = "Dominadas", category = Category.JALON, defaultRestSeconds = 90)
        val item = WorkoutItem(exercise = ex)

        assertEquals(SetType.NORMAL, item.setType)
        assertEquals(1, item.targetRepsPerSubSet.size)

        // Switch to Biserie
        item.updateSetType(SetType.BISERIE)
        assertEquals(SetType.BISERIE, item.setType)
        assertEquals(2, item.targetRepsPerSubSet.size)
        assertEquals(10, item.targetRepsPerSubSet[0])
        assertEquals(8, item.targetRepsPerSubSet[1])

        // Customise sub-sets reps
        item.targetRepsPerSubSet[0] = 12
        item.targetRepsPerSubSet[1] = 9
        assertEquals(12, item.targetRepsPerSubSet[0])
        assertEquals(9, item.targetRepsPerSubSet[1])
    }

    @Test
    fun testWorkoutItemTriserieAndCuatriserieConfiguration() {
        val ex = Exercise(id = 4, name = "Flexiones", category = Category.EMPUJE, defaultRestSeconds = 60)
        val item = WorkoutItem(exercise = ex)

        // Switch to Triserie
        item.updateSetType(SetType.TRISERIE)
        assertEquals(SetType.TRISERIE, item.setType)
        assertEquals(3, item.targetRepsPerSubSet.size)

        // Switch to Cuatriserie
        item.updateSetType(SetType.CUATRISERIE)
        assertEquals(SetType.CUATRISERIE, item.setType)
        assertEquals(4, item.targetRepsPerSubSet.size)

        // Switch back to Biserie
        item.updateSetType(SetType.BISERIE)
        assertEquals(SetType.BISERIE, item.setType)
        assertEquals(2, item.targetRepsPerSubSet.size)
    }

    @Test
    fun testBiserieCompletedSubSetsAndTotalReps() {
        val ex = Exercise(id = 5, name = "Dominadas en Biserie", category = Category.JALON)
        val item = WorkoutItem(exercise = ex, targetSets = 3, setType = SetType.BISERIE)
        item.targetRepsPerSubSet.clear()
        item.targetRepsPerSubSet.addAll(listOf(10, 8))

        // Set 1: sub 1 = 10, sub 2 = 8 -> 18 reps
        item.completedSubSets.add(arrayListOf(10, 8))
        item.completedReps.add(10 + 8)

        // Set 2: sub 1 = 10, sub 2 = 7 -> 17 reps
        item.completedSubSets.add(arrayListOf(10, 7))
        item.completedReps.add(10 + 7)

        // Set 3: sub 1 = 8, sub 2 = 6 -> 14 reps
        item.completedSubSets.add(arrayListOf(8, 6))
        item.completedReps.add(8 + 6)

        assertEquals(49, item.totalReps)
        assertEquals(3, item.completedReps.size)
        assertEquals(3, item.completedSubSets.size)
        assertEquals(listOf(10, 8), item.completedSubSets[0])
        assertEquals(listOf(10, 7), item.completedSubSets[1])
        assertEquals(listOf(8, 6), item.completedSubSets[2])
    }

    @Test
    fun testSerializationIntegrity() {
        val ex = Exercise(id = 10, name = "Flexiones", category = Category.EMPUJE, defaultRestSeconds = 60)
        val item = WorkoutItem(
            exercise = ex,
            mode = TrainingMode.SERIES,
            targetSets = 3,
            restSeconds = 60,
            setType = SetType.BISERIE,
            targetRepsPerSubSet = arrayListOf(12, 10)
        )
        item.completedReps.add(22)
        item.completedSubSets.add(arrayListOf(12, 10))

        val baos = ByteArrayOutputStream()
        val oos = ObjectOutputStream(baos)
        oos.writeObject(item)
        oos.flush()

        val bais = ByteArrayInputStream(baos.toByteArray())
        val ois = ObjectInputStream(bais)
        val deserialized = ois.readObject() as WorkoutItem

        assertEquals(item.exercise.name, deserialized.exercise.name)
        assertEquals(item.targetSets, deserialized.targetSets)
        assertEquals(item.setType, deserialized.setType)
        assertEquals(item.targetRepsPerSubSet, deserialized.targetRepsPerSubSet)
        assertEquals(item.totalReps, deserialized.totalReps)
        assertEquals(1, deserialized.completedReps.size)
        assertEquals(1, deserialized.completedSubSets.size)
        assertEquals(listOf(12, 10), deserialized.completedSubSets[0])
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
