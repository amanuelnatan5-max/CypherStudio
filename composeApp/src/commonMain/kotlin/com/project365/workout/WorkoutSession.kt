package com.project365.workout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.project365.model.Exercise
import com.project365.model.WorkoutPlan

enum class SessionPhase { READY, EXERCISE, REST, COMPLETE }

data class SessionState(
    val phase: SessionPhase = SessionPhase.READY,
    val exercises: List<Exercise> = emptyList(),
    val exerciseIndex: Int = 0,
    val setNumber: Int = 1,
    val secondsRemaining: Int = 0,
    val isRunning: Boolean = false,
    val restMovesToNextExercise: Boolean = false
) {
    val currentExercise: Exercise?
        get() = exercises.getOrNull(exerciseIndex)

    val progress: Float
        get() {
            val total = exercises.size * WorkoutPlan.DEFAULT_SETS
            if (total == 0) return 0f
            val done = when (phase) {
                SessionPhase.COMPLETE -> total
                SessionPhase.READY -> 0
                SessionPhase.EXERCISE, SessionPhase.REST ->
                    exerciseIndex * WorkoutPlan.DEFAULT_SETS + setNumber - 1
            }
            return (done.toFloat() / total).coerceIn(0f, 1f)
        }
}

class WorkoutSessionController {
    var state by mutableStateOf(SessionState())
        private set

    fun start(exercises: List<Exercise>) {
        if (exercises.isEmpty()) return
        state = SessionState(
            phase = SessionPhase.EXERCISE,
            exercises = exercises,
            exerciseIndex = 0,
            setNumber = 1,
            secondsRemaining = exercises.first().workSeconds,
            isRunning = true
        )
    }

    fun pause() {
        if (state.isRunning && state.phase != SessionPhase.COMPLETE) {
            state = state.copy(isRunning = false)
        }
    }

    fun resume() {
        if (!state.isRunning && state.phase != SessionPhase.READY && state.phase != SessionPhase.COMPLETE) {
            state = state.copy(isRunning = true)
        }
    }

    fun tick() {
        if (!state.isRunning) return
        if (state.secondsRemaining > 1) {
            state = state.copy(secondsRemaining = state.secondsRemaining - 1)
            return
        }
        when (state.phase) {
            SessionPhase.EXERCISE -> finishWorkInterval()
            SessionPhase.REST -> finishRestInterval()
            else -> Unit
        }
    }

    fun skipBreak() {
        if (state.phase == SessionPhase.REST) finishRestInterval()
    }

    private fun finishWorkInterval() {
        val lastSet = state.setNumber >= WorkoutPlan.DEFAULT_SETS
        val lastExercise = state.exerciseIndex >= state.exercises.lastIndex
        if (!lastSet || !lastExercise) {
            state = state.copy(
                phase = SessionPhase.REST,
                secondsRemaining = if (lastSet) 25 else WorkoutPlan.DEFAULT_REST_SECONDS,
                isRunning = true,
                restMovesToNextExercise = lastSet
            )
        } else {
            state = state.copy(phase = SessionPhase.COMPLETE, secondsRemaining = 0, isRunning = false)
        }
    }

    private fun finishRestInterval() {
        if (state.restMovesToNextExercise) {
            val nextIndex = state.exerciseIndex + 1
            val nextExercise = state.exercises[nextIndex]
            state = state.copy(
                phase = SessionPhase.EXERCISE,
                exerciseIndex = nextIndex,
                setNumber = 1,
                secondsRemaining = nextExercise.workSeconds,
                isRunning = true,
                restMovesToNextExercise = false
            )
        } else {
            val current = state.currentExercise ?: return
            state = state.copy(
                phase = SessionPhase.EXERCISE,
                setNumber = state.setNumber + 1,
                secondsRemaining = current.workSeconds,
                isRunning = true,
                restMovesToNextExercise = false
            )
        }
    }

    fun reset() { state = SessionState() }
}
