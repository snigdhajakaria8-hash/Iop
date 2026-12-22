package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.staticCompositionLocalOf
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class GlassSoundPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val sampleRate = 22050
    private val soundPool: SoundPool
    @Volatile
    private var digitTapId: Int = 0
    @Volatile
    private var actionTapId: Int = 0
    @Volatile
    private var loadedCount = 0
    @Volatile
    private var released = false

    val isReady: Boolean
        get() = loadedCount > 0 && !released

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()

        soundPool.setOnLoadCompleteListener { _, _, status ->
            if (status == 0) loadedCount++
        }

        // Perform WAV synthesis, disk I/O, and SoundPool loading off the main thread
        Thread {
            runCatching {
                val digitFile = File(appContext.cacheDir, "glass_digit_tap.wav")
                if (!digitFile.exists()) {
                    writeWav(digitFile, generateGlassTone(freq1 = 1560.0, freq2 = 2340.0, durationMs = 45, decay = 95.0))
                }
                val actionFile = File(appContext.cacheDir, "glass_action_tap.wav")
                if (!actionFile.exists()) {
                    writeWav(actionFile, generateGlassTone(freq1 = 1040.0, freq2 = 1560.0, durationMs = 55, decay = 80.0))
                }
                if (!released) {
                    digitTapId = soundPool.load(digitFile.absolutePath, 1)
                    actionTapId = soundPool.load(actionFile.absolutePath, 1)
                }
            }
        }.apply {
            name = "GlassSoundInit"
            isDaemon = true
            start()
        }
    }

    fun playTap(isActionKey: Boolean = false) {
        if (released) return
        val id = if (isActionKey && actionTapId != 0) actionTapId else digitTapId
        if (id != 0) {
            soundPool.play(id, 0.85f, 0.85f, 1, 0, 1.0f)
        }
    }

    fun release() {
        released = true
        runCatching { soundPool.release() }
    }

    private fun generateGlassTone(
        freq1: Double,
        freq2: Double,
        durationMs: Int,
        decay: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val attack = if (i < 40) i / 40.0 else 1.0
            val env = attack * exp(-t * decay)
            val wave = 0.65 * sin(2.0 * PI * freq1 * t) + 0.35 * sin(2.0 * PI * freq2 * t)
            samples[i] = (wave * env * 0.72 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return samples
    }

    private fun writeWav(file: File, samples: ShortArray) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat = PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) pcmBytes.putShort(s)

        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(pcmBytes.array())
        }
    }
}

val LocalGlassSoundPlayer = staticCompositionLocalOf<GlassSoundPlayer?> { null }
