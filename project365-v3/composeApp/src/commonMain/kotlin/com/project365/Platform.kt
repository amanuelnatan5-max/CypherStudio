package com.project365

expect object PlatformStore {
    fun read(key: String, defaultValue: String = ""): String
    fun write(key: String, value: String)
}

expect object PlatformAudio {
    fun startMusic(volume: Float)
    fun stopMusic()
    fun serviceBell()
    fun speak(text: String, volume: Float = 0.85f)
    fun copyText(text: String)
    fun composeEmail(to: String, subject: String, body: String)
}
