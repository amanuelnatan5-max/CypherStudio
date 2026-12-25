package com.project365

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.util.prefs.Preferences
import java.awt.Desktop
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.SourceDataLine
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

actual object PlatformStore {
    private val prefs=Preferences.userRoot().node("project365/native-v3")
    actual fun read(key:String,defaultValue:String):String=prefs.get(key,defaultValue)
    actual fun write(key:String,value:String) { prefs.put(key,value); prefs.flush() }
}

actual object PlatformAudio {
    private const val RATE=22050
    private val musicRunning=AtomicBoolean(false)
    @Volatile private var volume=.16f
    @Volatile private var musicLine:SourceDataLine?=null

    actual fun startMusic(volume:Float) {
        this.volume=volume.coerceIn(0f,.35f)
        if(!musicRunning.compareAndSet(false,true)) return
        Thread({
            val format=AudioFormat(RATE.toFloat(),16,2,true,false)
            try {
                val line=AudioSystem.getSourceDataLine(format)
                line.open(format,4096); line.start(); musicLine=line
                val buffer=ByteArray(2048)
                var frame=0L
                val roots=doubleArrayOf(130.81,110.0,87.31,98.0)
                val melody=doubleArrayOf(392.0,493.88,587.33,493.88,440.0,523.25,659.25,523.25)
                while(musicRunning.get()) {
                    var at=0
                    repeat(buffer.size/4) {
                        val t=frame.toDouble()/RATE
                        val beat=t*86.0/60.0
                        val root=roots[(t/2.79).toInt()%roots.size]
                        val pad=sin(2*PI*root*t)*.30+sin(2*PI*root*1.5*t)*.14+sin(2*PI*root*2*t)*.07
                        val note=melody[((beat*2).toInt())%melody.size]
                        val pulse=exp(-((beat-floor(beat))*7.0))
                        val kick=if(beat%1.0<.18) sin(2*PI*(78.0-(beat%1.0)*25.0)*t)*exp(-(beat%1.0)*18.0)*.10 else 0.0
                        val sample=((pad+sin(2*PI*note*t)*.07*pulse+kick)*volume*.48).coerceIn(-.8,.8)
                        val value=(sample*32767).toInt().toShort()
                        buffer[at++]=value.toByte()
                        buffer[at++]=(value.toInt() shr 8).toByte()
                        buffer[at++]=value.toByte()
                        buffer[at++]=(value.toInt() shr 8).toByte()
                        frame++
                    }
                    line.write(buffer,0,buffer.size)
                }
                line.stop(); line.close(); musicLine=null
            } catch(_:Exception) {
                musicRunning.set(false)
            }
        },"P365-Music").apply { isDaemon=true; start() }
    }

    actual fun stopMusic() {
        musicRunning.set(false)
        try { musicLine?.stop(); musicLine?.flush(); musicLine?.close() } catch(_:Exception) {}
        musicLine=null
    }

    actual fun serviceBell() {
        Thread({
            val format=AudioFormat(RATE.toFloat(),16,1,true,false)
            try {
                val line=AudioSystem.getSourceDataLine(format)
                line.open(format,4096); line.start()
                val samples=(RATE*.85).toInt()
                val bytes=ByteArray(samples*2)
                for(i in 0 until samples) {
                    val t=i.toDouble()/RATE
                    val envelope=exp(-t*4.8)*(1-exp(-t*160.0))
                    val tone=sin(2*PI*1850*t)+.48*sin(2*PI*2470*t)+.22*sin(2*PI*3120*t)+.10*sin(2*PI*3920*t)
                    val value=(tone*envelope*.21*32767).toInt().coerceIn(-32767,32767).toShort()
                    bytes[i*2]=value.toByte(); bytes[i*2+1]=(value.toInt() shr 8).toByte()
                }
                line.write(bytes,0,bytes.size); line.drain(); line.close()
            } catch(_:Exception) {}
        },"P365-Bell").apply { isDaemon=true; start() }
    }

    actual fun speak(text:String,volume:Float) {
        val safe=text.replace("'","''").take(220)
        Thread({
            try {
                val script="Add-Type -AssemblyName System.Speech; "+
                    "$"+"s=New-Object System.Speech.Synthesis.SpeechSynthesizer; "+
                    "$"+"v=$"+"s.GetInstalledVoices() | Where-Object { $"+"_.VoiceInfo.Gender -eq 'Male' } | Select-Object -First 1; "+
                    "if($"+"v){$"+"s.SelectVoice($"+"v.VoiceInfo.Name)}; "+
                    "$"+"s.Rate=-1; $"+"s.Volume="+(volume*100).toInt().coerceIn(0,100)+"; "+
                    "$"+"s.Speak('"+safe+"'); $"+"s.Dispose()"
                ProcessBuilder("powershell.exe","-NoProfile","-ExecutionPolicy","Bypass","-Command",script)
                    .redirectErrorStream(true).start().waitFor()
            } catch(_:Exception) {}
        },"P365-Coach").apply { isDaemon=true; start() }
    }

    actual fun composeEmail(to:String,subject:String,body:String) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.MAIL)) {
                val sub = URLEncoder.encode(subject, StandardCharsets.UTF_8)
                val msg = URLEncoder.encode(body, StandardCharsets.UTF_8)
                val recipient = to.trim()
                Desktop.getDesktop().mail(URI.create("mailto:" + recipient + "?subject=" + sub + "&body=" + msg))
            } else copyText(body)
        } catch (_: Exception) { copyText(body) }
    }

    actual fun copyText(text:String) {
        runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text),null) }
    }
}
