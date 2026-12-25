package com.project365

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.content.ClipboardManager
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object AndroidServices {
    lateinit var context: Context
    lateinit var preferences: android.content.SharedPreferences
    var tts: TextToSpeech? = null

    fun hasContext() = this::context.isInitialized
    fun hasPreferences() = this::preferences.isInitialized

    fun initialize(context: Context) {
        this.context = context.applicationContext
        preferences = this.context.getSharedPreferences("project365_v3", Context.MODE_PRIVATE)
        if (tts == null) {
            tts = TextToSpeech(this.context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    val voices = tts?.voices.orEmpty()
                    val preferred = voices.firstOrNull {
                        it.name.contains("male", true) || it.name.contains("david", true) || it.name.contains("guy", true)
                    }
                    if (preferred != null) tts?.voice = preferred
                    tts?.setSpeechRate(.90f)
                    tts?.setPitch(.92f)
                }
            }
        }
    }
}

actual object PlatformStore {
    actual fun read(key: String, defaultValue: String): String =
        if (AndroidServices.hasPreferences()) AndroidServices.preferences.getString(key, defaultValue) ?: defaultValue else defaultValue

    actual fun write(key: String, value: String) {
        if (AndroidServices.hasPreferences()) AndroidServices.preferences.edit().putString(key, value).apply()
    }
}

actual object PlatformAudio {
    private val running = AtomicBoolean(false)
    @Volatile private var track: AudioTrack? = null

    actual fun startMusic(volume: Float) {
        if (!running.compareAndSet(false, true)) return
        Thread({
            val rate = 22050
            val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
            val player = AudioTrack(
                AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT, min, AudioTrack.MODE_STREAM
            )
            track = player
            try {
                player.play()
                val buffer = ShortArray(1024)
                var frame = 0L
                val notes = doubleArrayOf(392.0, 493.88, 587.33, 523.25)
                val roots = doubleArrayOf(130.81, 110.0, 87.31, 98.0)
                while (running.get()) {
                    for (i in buffer.indices step 2) {
                        val t = frame.toDouble() / rate
                        val root = roots[(t / 2.8).toInt() % roots.size]
                        val pad = sin(2 * PI * root * t) * .27 +
                            sin(2 * PI * root * 1.5 * t) * .12 +
                            sin(2 * PI * root * 2 * t) * .06
                        val note = notes[((frame / (rate / 2)).toInt()) % notes.size]
                        val melody = sin(2 * PI * note * t) * .06
                        val v = ((pad + melody) * volume.coerceIn(0f,.35f) * .6 * 32767).toInt().coerceIn(-32767, 32767).toShort()
                        buffer[i] = v
                        buffer[i + 1] = v
                        frame++
                    }
                    player.write(buffer, 0, buffer.size)
                }
            } catch (_: Exception) {
            } finally {
                runCatching { player.pause(); player.flush(); player.release() }
                track = null
            }
        }, "P365-Android-Music").apply { isDaemon = true; start() }
    }

    actual fun stopMusic() {
        running.set(false)
        runCatching { track?.pause(); track?.flush(); track?.release() }
        track = null
    }

    actual fun serviceBell() {
        Thread({
            val rate = 22050
            val samples = ShortArray((rate * .75).toInt())
            for (i in samples.indices) {
                val t = i.toDouble() / rate
                val envelope = exp(-t * 4.5) * (1 - exp(-t * 140))
                val tone = sin(2 * PI * 1850 * t) + .45 * sin(2 * PI * 2470 * t) + .18 * sin(2 * PI * 3120 * t)
                samples[i] = (tone * envelope * .20 * 32767).toInt().coerceIn(-32767, 32767).toShort()
            }
            val player = AudioTrack(
                AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT, samples.size * 2, AudioTrack.MODE_STATIC
            )
            player.write(samples, 0, samples.size)
            player.play()
            Thread.sleep(850)
            player.release()
        }, "P365-Android-Bell").apply { isDaemon = true; start() }
    }

    actual fun speak(text: String, volume: Float) {
        AndroidServices.tts?.let {
            it.setSpeechRate(.90f)
            it.setPitch(.92f)
            it.speak(text.take(220), TextToSpeech.QUEUE_FLUSH, null, "p365-" + System.currentTimeMillis())
        }
    }

    actual fun composeEmail(to:String,subject:String,body:String) {
        if (!AndroidServices.hasContext()) return
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf(to.trim()))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            AndroidServices.context.startActivity(intent)
        } catch (_: Exception) { copyText(body) }
    }

    actual fun copyText(text: String) {
        if (!AndroidServices.hasContext()) return
        val clipboard = AndroidServices.context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("PROJECT 365 backup", text))
    }
}
