package com.project365.audio

expect object WorkoutAudio {
    fun startMusic(volume: Float)
    fun stopMusic()
    fun setMusicVolume(volume: Float)
    fun playServiceBell(finish: Boolean = false)
    fun speak(text: String, volume: Float = 0.88f, rate: Float = 0.92f)
    fun stopSpeech()
}
