package com.nulldnx.calistenia

data class QuickTimer(
    val id: Long = 0,
    val name: String,
    val durationSeconds: Int
)

enum class TrainingMode(val displayName: String) {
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
    val completedReps: MutableList<Int> = mutableListOf()
) {
    val totalReps: Int
        get() = completedReps.sum()
}
