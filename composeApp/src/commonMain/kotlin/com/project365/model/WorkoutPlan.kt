package com.project365.model

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

enum class MuscleGroup(val label: String) {
    CALVES("Calves"),
    UPPER_LEGS("Upper legs"),
    FOREARMS("Forearms"),
    BICEPS("Biceps"),
    TRICEPS("Triceps"),
    ABS("Abs"),
    CHEST("Chest")
}

enum class Movement {
    CALF_RAISE, SINGLE_LEG_CALF_RAISE, SQUAT, LUNGE, BULGARIAN_SPLIT_SQUAT,
    GLUTE_BRIDGE, WRIST_CURL, REVERSE_WRIST_CURL, HAMMER_CURL, GRIP_HOLD,
    SELF_RESISTED_CURL, DIAMOND_PUSH_UP, CLOSE_GRIP_PUSH_UP, REVERSE_CRUNCH,
    LEG_RAISE, PLANK, PUSH_UP
}

data class Exercise(
    val id: String,
    val name: String,
    val group: MuscleGroup,
    val movement: Movement,
    val workSeconds: Int = 40,
    val note: String
)

object WorkoutPlan {
    const val YEAR = 2027
    const val DEFAULT_SETS = 2
    const val DEFAULT_REST_SECONDS = 20

    val catalog: Map<String, Exercise> = listOf(
        Exercise("standing-calf-raise", "Standing calf raises", MuscleGroup.CALVES, Movement.CALF_RAISE, note = "Rise slowly, pause, lower with control."),
        Exercise("single-leg-calf-raise", "Single-leg calf raises", MuscleGroup.CALVES, Movement.SINGLE_LEG_CALF_RAISE, note = "Train both sides evenly."),
        Exercise("squat", "Squats", MuscleGroup.UPPER_LEGS, Movement.SQUAT, note = "Steady, controlled repetitions."),
        Exercise("lunge", "Lunges", MuscleGroup.UPPER_LEGS, Movement.LUNGE, note = "Alternate legs at a comfortable pace."),
        Exercise("bulgarian-split-squat", "Bulgarian split squats", MuscleGroup.UPPER_LEGS, Movement.BULGARIAN_SPLIT_SQUAT, note = "Complete both sides."),
        Exercise("glute-bridge", "Glute bridges", MuscleGroup.UPPER_LEGS, Movement.GLUTE_BRIDGE, note = "Lift smoothly and pause at the top."),
        Exercise("wrist-curl", "Wrist curls", MuscleGroup.FOREARMS, Movement.WRIST_CURL, note = "Use a controlled wrist range."),
        Exercise("reverse-wrist-curl", "Reverse wrist curls", MuscleGroup.FOREARMS, Movement.REVERSE_WRIST_CURL, note = "Keep the motion deliberate."),
        Exercise("hammer-curl", "Hammer curls", MuscleGroup.BICEPS, Movement.HAMMER_CURL, note = "Keep elbows close to your sides."),
        Exercise("grip-hold", "Grip holds", MuscleGroup.FOREARMS, Movement.GRIP_HOLD, note = "Squeeze steadily, then relax."),
        Exercise("self-resisted-curl", "Self-resisted curls", MuscleGroup.BICEPS, Movement.SELF_RESISTED_CURL, note = "Your opposite hand provides resistance."),
        Exercise("diamond-push-up", "Diamond push-ups", MuscleGroup.TRICEPS, Movement.DIAMOND_PUSH_UP, note = "Use a comfortable hand position."),
        Exercise("close-grip-push-up", "Close-grip push-ups", MuscleGroup.TRICEPS, Movement.CLOSE_GRIP_PUSH_UP, note = "Keep the movement controlled."),
        Exercise("reverse-crunch", "Reverse crunches", MuscleGroup.ABS, Movement.REVERSE_CRUNCH, note = "Curl the hips gently off the floor."),
        Exercise("leg-raise", "Leg raises", MuscleGroup.ABS, Movement.LEG_RAISE, note = "Move without swinging."),
        Exercise("plank", "Planks", MuscleGroup.ABS, Movement.PLANK, note = "Hold a steady position and breathe."),
        Exercise("push-up", "Regular push-ups", MuscleGroup.CHEST, Movement.PUSH_UP, note = "Choose a variation you can control.")
    ).associateBy { it.id }

    private val schedule = mapOf(
        DayOfWeek.MONDAY to listOf("standing-calf-raise", "squat", "bulgarian-split-squat", "reverse-crunch", "push-up"),
        DayOfWeek.TUESDAY to listOf("wrist-curl", "reverse-wrist-curl", "hammer-curl", "self-resisted-curl", "diamond-push-up"),
        DayOfWeek.WEDNESDAY to listOf("single-leg-calf-raise", "lunge", "glute-bridge", "leg-raise", "plank", "push-up"),
        DayOfWeek.FRIDAY to listOf("standing-calf-raise", "squat", "wrist-curl", "reverse-crunch", "plank"),
        DayOfWeek.SATURDAY to listOf("single-leg-calf-raise", "grip-hold", "hammer-curl", "close-grip-push-up", "push-up")
    )

    fun exercisesFor(date: LocalDate): List<Exercise> =
        schedule[date.dayOfWeek].orEmpty().mapNotNull(catalog::get)

    fun isRecoveryDay(date: LocalDate): Boolean = exercisesFor(date).isEmpty()
}
