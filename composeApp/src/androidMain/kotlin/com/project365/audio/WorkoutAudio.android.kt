package com.project365.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.project365.storage.AndroidStoreContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

actual object WorkoutAudio {
    @Volatile private var musicTrack: AudioTrack? = null
    @Volatile private var tts: TextToSpeech? = null
    @Volatile private var ttsReady = false
    @Volatile private var musicLevel = .13f

    private fun makeTrack(samples: ShortArray, looping: Boolean): AudioTrack {
        val rate = 44100
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(rate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(samples,0,samples.size)
        if (looping) track.setLoopPoints(0,samples.size,-1)
        return track
    }

    actual fun startMusic(volume: Float) {
        musicLevel=volume.coerceIn(0f,.3f)
        if (musicTrack?.playState == AudioTrack.PLAYSTATE_PLAYING) {
            musicTrack?.setVolume(musicLevel)
            return
        }
        stopMusic()
        Thread({
            try {
                val samples=makeMusic(44100)
                val track=makeTrack(samples,true)
                track.setVolume(musicLevel)
                musicTrack=track
                track.play()
            } catch (_: Throwable) { musicTrack=null }
        },"PROJECT365-Music").apply { isDaemon=true; start() }
    }

    actual fun stopMusic() {
        try { musicTrack?.pause(); musicTrack?.flush(); musicTrack?.release() } catch (_: Throwable) {}
        musicTrack=null
    }

    actual fun setMusicVolume(volume: Float) {
        musicLevel=volume.coerceIn(0f,.3f)
        try { musicTrack?.setVolume(musicLevel) } catch (_: Throwable) {}
    }

    actual fun playServiceBell(finish: Boolean) {
        Thread({
            try {
                val rate=44100
                val hz=if(finish) doubleArrayOf(1760.0,2093.0,2637.0) else doubleArrayOf(1760.0,2093.0)
                for ((index,f) in hz.withIndex()) {
                    val n=(rate*(if(finish).24 else .42)).toInt()
                    val data=ShortArray(n)
                    for(i in 0 until n) {
                        val t=i.toDouble()/rate
                        val env=1.0-t/(n.toDouble()/rate)
                        val y=(sin(2*PI*f*t)*.55+sin(2*PI*f*2.01*t)*.18)*env*.38
                        data[i]=(y*32767).toInt().coerceIn(-32767,32767).toShort()
                    }
                    val track=makeTrack(data,false)
                    track.play()
                    Thread.sleep(if(finish)280 else 470)
                    try { track.release() } catch (_:Throwable){}
                    if(finish && index<hz.lastIndex) Thread.sleep(55)
                }
            } catch (_:Throwable){}
        },"PROJECT365-Bell").apply{isDaemon=true;start()}
    }

    private fun ensureTts() {
        if (tts != null) return
        try {
            tts=TextToSpeech(AndroidStoreContext.appContext) { status ->
                if(status==TextToSpeech.SUCCESS) {
                    val engine=tts ?: return@TextToSpeech
                    engine.language=Locale.US
                    engine.setSpeechRate(.92f)
                    engine.setPitch(.92f)
                    val voices=engine.voices.orEmpty()
                    val preferred=voices.firstOrNull { voice ->
                        voice.locale.language=="en" &&
                            Regex("David|Mark|Guy|James|Daniel|George|Ryan|Oliver|male", RegexOption.IGNORE_CASE).containsMatchIn(voice.name)
                    } ?: voices.firstOrNull { it.locale.language=="en" }
                    if(preferred!=null) engine.voice=preferred
                    ttsReady=true
                }
            }
        } catch (_:Throwable){}
    }

    actual fun speak(text: String, volume: Float, rate: Float) {
        if(text.isBlank()) return
        ensureTts()
        val engine=tts
        if(engine!=null && ttsReady) {
            try {
                engine.setSpeechRate(rate.coerceIn(.82f,1.02f))
                engine.setPitch(.92f)
                engine.speak(text.take(180),TextToSpeech.QUEUE_FLUSH,Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f)) },"p365-coach")
            } catch (_:Throwable){}
        }
    }

    actual fun stopSpeech() {
        try { tts?.stop() } catch (_:Throwable){}
    }

    private fun makeMusic(rate:Int):ShortArray {
        val bpm=88.0
        val beat=60.0/bpm
        val bar=beat*4
        val bars=8
        val count=(rate*bar*bars).toInt()
        val chords=arrayOf(
            doubleArrayOf(130.81,164.81,196.00),
            doubleArrayOf(110.00,138.59,164.81),
            doubleArrayOf(87.31,110.00,130.81),
            doubleArrayOf(98.00,123.47,146.83)
        )
        val melody=doubleArrayOf(392.0,493.88,587.33,493.88,440.0,523.25,659.25,523.25)
        return ShortArray(count) { i ->
            val t=i.toDouble()/rate
            val barIndex=(t/bar).toInt()
            val local=t%bar
            var sample=0.0
            val swell=(local/.55).coerceIn(0.0,1.0)*((bar-local)/.55).coerceIn(0.0,1.0)
            for((n,hz) in chords[barIndex%chords.size].withIndex()) {
                sample+=(sin(2*PI*hz*t)+.18*sin(2*PI*hz*2*t+n*.2))*.06*swell
            }
            val beatIndex=(t/beat).toInt()
            val beatLocal=t%beat
            if(beatIndex%4==0) sample+=sin(2*PI*(85.0-30.0*beatLocal)*beatLocal)*.12*exp(-beatLocal*14)
            if(beatIndex%4==1||beatIndex%4==3) sample+=(sin(2*PI*1700*t)+sin(2*PI*2300*t))*.012*exp(-beatLocal*30)
            sample+=sin(2*PI*melody[beatIndex%melody.size]*t)*.035*exp(-beatLocal*5)
            val fade=minOf((t/.35).coerceIn(0.0,1.0),((count-i).toDouble()/rate/.35).coerceIn(0.0,1.0))
            (sample*fade*32767).toInt().coerceIn(-32767,32767).toShort()
        }
    }
}
