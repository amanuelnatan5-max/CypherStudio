package com.project365.data

data class AppSettings(
    val setsPerExercise: Int = 2,
    val restSeconds: Int = 15,
    val musicEnabled: Boolean = true,
    val coachEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
    val musicVolume: Float = 0.16f,
    val coachVolume: Float = 0.85f
) {
    fun encode(): String = listOf(
        setsPerExercise, restSeconds, musicEnabled, coachEnabled,
        soundEnabled, reduceMotion, musicVolume, coachVolume
    ).joinToString("|")

    companion object {
        fun decode(value: String): AppSettings {
            val p = value.split("|")
            if (p.size < 8) return AppSettings()
            return runCatching {
                AppSettings(
                    setsPerExercise = p[0].toInt().coerceIn(2, 3),
                    restSeconds = p[1].toInt().coerceIn(10, 60),
                    musicEnabled = p[2].toBoolean(),
                    coachEnabled = p[3].toBoolean(),
                    soundEnabled = p[4].toBoolean(),
                    reduceMotion = p[5].toBoolean(),
                    musicVolume = p[6].toFloat().coerceIn(0f, .35f),
                    coachVolume = p[7].toFloat().coerceIn(0f, 1f)
                )
            }.getOrDefault(AppSettings())
        }
    }
}
