package com.nulldnx.calistenia

import java.io.Serializable

data class QuickTimer(
    val id: Long = 0,
    val name: String,
    val durationSeconds: Int,
    val delaySeconds: Int = 0
) : Serializable

enum class TrainingMode(val displayName: String) : Serializable {
    SERIES("Sets"),
    EMOM("EMOM")
}

enum class SetType(val displayName: String, val subSetsCount: Int) : Serializable {
    NORMAL("Normal", 1),
    BISERIE("Biserie (x2)", 2),
    TRISERIE("Triserie (x3)", 3),
    CUATRISERIE("Cuatriserie (x4)", 4);

    companion object {
        fun fromCount(count: Int): SetType {
            return when (count) {
                2 -> BISERIE
                3 -> TRISERIE
                4 -> CUATRISERIE
                else -> NORMAL
            }
        }
    }
}

data class WorkoutItem(
    val exercise: Exercise,
    var mode: TrainingMode = TrainingMode.SERIES,
    var targetSets: Int = 4,
    var restSeconds: Int = exercise.defaultRestSeconds,
    var emomIntervalSeconds: Int = 60,
    var emomTotalRounds: Int = 10,
    var transitionRestSeconds: Int = 120,
    var setType: SetType = SetType.NORMAL,
    val targetRepsPerSubSet: ArrayList<Int> = arrayListOf(10),
    val completedReps: ArrayList<Int> = arrayListOf(),
    val completedSubSets: ArrayList<ArrayList<Int>> = arrayListOf()
) : Serializable {
    val totalReps: Int
        get() = completedReps.sum()

    fun updateSetType(newType: SetType) {
        setType = newType
        val count = newType.subSetsCount
        while (targetRepsPerSubSet.size < count) {
            val lastRep = targetRepsPerSubSet.lastOrNull() ?: 10
            val nextRep = (lastRep - 2).coerceAtLeast(1)
            targetRepsPerSubSet.add(nextRep)
        }
        while (targetRepsPerSubSet.size > count) {
            targetRepsPerSubSet.removeAt(targetRepsPerSubSet.size - 1)
        }
    }
}
