package com.nulldnx.calistenia

import java.io.Serializable

data class QuickTimer(
    val id: Long = 0,
    val name: String,
    val durationSeconds: Int
) : Serializable

enum class TrainingMode(val displayName: String) : Serializable {
    SERIES("Series"),
    EMOM("EMOM")
}

data class WorkoutItem(
    val exercise: Exercise,
    var mode: TrainingMode = TrainingMode.SERIES,
    var targetSets: Int = 4,
    var restSeconds: Int = exercise.defaultRestSeconds,
    var emomIntervalSeconds: Int = 60,
    var emomTotalRounds: Int = 10,
    var transitionRestSeconds: Int = 120,
    val completedReps: ArrayList<Int> = arrayListOf()
) : Serializable {
    val totalReps: Int
        get() = completedReps.sum()
}
