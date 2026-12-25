package com.project365.audio

import java.awt.Desktop
import java.net.URI
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.SourceDataLine
import kotlin.math.PI
import kotlin.math.sin

actual object WorkoutAudio {
    private val musicActive = AtomicBoolean(false)
    private val musicGain = AtomicReference(0.13f)
    @Volatile private var musicThread: Thread? = null
    @Volatile private var speechProcess: Process? = null

    actual fun startMusic(volume: Float) {
        musicGain.set(volume.coerceIn(0f, 0.30f))
        if (!musicActive.compareAndSet(false, true)) return
        musicThread = Thread({
            var line: SourceDataLine? = null
            try {
                val sampleRate = 44100
                val format = AudioFormat(sampleRate.toFloat(), 16, 1, true, false)
                val output = AudioSystem.getSourceDataLine(format)
                line = output
                output.open(format, 16384)
                output.start()
                val samples = makeMusicLoop(sampleRate)
                val bytes = ByteArray(samples.size * 2)
                while (musicActive.get()) {
                    val volume = musicGain.get()
                    var p = 0
                    for (sample in samples) {
                        val v = (sample * volume * 32767f).toInt().coerceIn(-32767, 32767)
                        bytes[p++] = (v and 0xff).toByte()
                        bytes[p++] = ((v shr 8) and 0xff).toByte()
                    }
                    var offset = 0
                    while (offset < bytes.size && musicActive.get()) {
                        offset += output.write(bytes, offset, bytes.size - offset)
                    }
                }
            } catch (_: Throwable) {
                musicActive.set(false)
            } finally {
                try { line?.stop(); line?.close() } catch (_: Throwable) {}
                musicActive.set(false)
            }
        }, "PROJECT365-Music").apply { isDaemon = true; start() }
    }

    actual fun stopMusic() {
        musicActive.set(false)
        try { musicThread?.interrupt() } catch (_: Throwable) {}
        musicThread = null
    }

    actual fun setMusicVolume(volume: Float) {
        musicGain.set(volume.coerceIn(0f, 0.30f))
    }

    actual fun playServiceBell(finish: Boolean) {
        Thread({
            try {
                val rate = 44100
                val format = AudioFormat(rate.toFloat(), 16, 1, true, false)
                val line = AudioSystem.getSourceDataLine(format)
                line.open(format)
                line.start()
                val frequencies = if (finish) doubleArrayOf(1760.0, 2093.0, 2637.0) else doubleArrayOf(1760.0, 2093.0)
                for ((index, hz) in frequencies.withIndex()) {
                    val duration = if (finish) .24 else .42
                    val length = (rate * duration).toInt()
                    val data = ByteArray(length * 2)
                    for (i in 0 until length) {
                        val t = i.toDouble() / rate
                        val env = (1.0 - t / duration).coerceAtLeast(0.0)
                        val wave = (sin(2 * PI * hz * t) * .60 + sin(2 * PI * hz * 2.01 * t) * .18) * env * .38
                        val v = (wave * 32767).toInt().coerceIn(-32767,32767)
                        data[i*2] = (v and 0xff).toByte()
                        data[i*2+1] = ((v shr 8) and 0xff).toByte()
                    }
                    line.write(data,0,data.size)
                    if (finish && index < frequencies.lastIndex) Thread.sleep(65)
                }
                line.drain(); line.stop(); line.close()
            } catch (_: Throwable) {}
        }, "PROJECT365-Bell").apply { isDaemon=true; start() }
    }

    actual fun speak(text: String, volume: Float, rate: Float) {
        if (text.isBlank()) return
        Thread({
            try {
                val escaped = text.replace("'", "''").take(180)
                val v = (volume.coerceIn(0f,1f) * 100).toInt()
                val speechRate = when {
                    rate < .85f -> -2
                    rate < .95f -> -1
                    rate > 1.05f -> 1
                    else -> 0
                }
                val script = "Add-Type -AssemblyName System.Speech; " +
                    "\$s=New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                    "\$voice=\$s.GetInstalledVoices() | Where-Object { \$_.VoiceInfo.Name -match 'David|Guy|Mark|James|Daniel|George|Ryan|Oliver' } | Select-Object -First 1; " +
                    "if(\$voice){\$s.SelectVoice(\$voice.VoiceInfo.Name)}; " +
                    "\$s.Rate=$speechRate; \$s.Volume=$v; \$s.Speak('$escaped'); \$s.Dispose()"
                val encoded = Base64.getEncoder().encodeToString(script.toByteArray(Charsets.UTF_16LE))
                try { speechProcess?.destroyForcibly() } catch (_: Throwable) {}
                speechProcess = ProcessBuilder("powershell.exe","-NoProfile","-NonInteractive","-EncodedCommand",encoded)
                    .redirectErrorStream(true).start()
            } catch (_: Throwable) {}
        }, "PROJECT365-Coach").apply { isDaemon=true; start() }
    }

    actual fun stopSpeech() {
        try { speechProcess?.destroyForcibly() } catch (_: Throwable) {}
        speechProcess = null
    }

    private fun makeMusicLoop(rate: Int): FloatArray {
        val bpm = 88.0
        val beat = 60.0 / bpm
        val bar = beat * 4.0
        val bars = 8
        val total = (rate * bar * bars).toInt()
        val output = FloatArray(total)
        val chords = arrayOf(
            doubleArrayOf(130.81,164.81,196.00),
            doubleArrayOf(110.00,138.59,164.81),
            doubleArrayOf(87.31,110.00,130.81),
            doubleArrayOf(98.00,123.47,146.83)
        )
        val melody = doubleArrayOf(392.0,493.88,587.33,493.88,440.0,523.25,659.25,523.25)
        for (i in 0 until total) {
            val t = i.toDouble()/rate
            val barIndex = (t/bar).toInt()
            val local = t % bar
            val chord = chords[barIndex % chords.size]
            var sample = 0.0
            val swell = (local/.55).coerceIn(0.0,1.0) * ((bar-local)/.55).coerceIn(0.0,1.0)
            for ((n,hz) in chord.withIndex()) {
                sample += (sin(2*PI*hz*t) + .18*sin(2*PI*hz*2*t + n*.2)) * .06 * swell
            }
            val beatIndex = (t/beat).toInt()
            val beatLocal = t % beat
            if (beatIndex % 4 == 0) {
                val env = kotlin.math.exp(-beatLocal*14)
                sample += sin(2*PI*(85.0-30.0*beatLocal)*beatLocal)*.12*env
            }
            if (beatIndex % 4 == 1 || beatIndex % 4 == 3) {
                val env=kotlin.math.exp(-beatLocal*30)
                sample += (sin(2*PI*1700*t)+sin(2*PI*2300*t))*.012*env
            }
            val arp = melody[(beatIndex % melody.size)]
            val arpEnv = kotlin.math.exp(-beatLocal*5)
            sample += sin(2*PI*arp*t)*.035*arpEnv
            val fade = minOf((i.toDouble()/rate/.35).coerceIn(0.0,1.0),((total-i).toDouble()/rate/.35).coerceIn(0.0,1.0))
            output[i]=(sample*fade).toFloat().coerceIn(-.7f,.7f)
        }
        return output
    }
}
