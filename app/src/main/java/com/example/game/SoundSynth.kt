package com.example.game

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.sin

object SoundSynth {
    private val scope = CoroutineScope(Dispatchers.Default)
    private var isMuted = false

    fun setMute(muted: Boolean) {
        isMuted = muted
    }

    fun isMuted() = isMuted

    fun playHit() {
        if (isMuted) return
        scope.launch {
            generateAndPlayTone(
                startFreq = 260f,
                endFreq = 60f,
                durationMs = 90,
                volume = 0.5f,
                waveform = Waveform.TRIANGLE
            )
        }
    }

    fun playHeavyHit() {
        if (isMuted) return
        scope.launch {
            generateAndPlayTone(
                startFreq = 180f,
                endFreq = 40f,
                durationMs = 180,
                volume = 0.7f,
                waveform = Waveform.NOISE
            )
        }
    }

    fun playLaser() {
        if (isMuted) return
        scope.launch {
            generateAndPlayTone(
                startFreq = 600f,
                endFreq = 200f,
                durationMs = 350,
                volume = 0.4f,
                waveform = Waveform.SAWTOOTH
            )
        }
    }

    fun playCharge() {
        if (isMuted) return
        scope.launch {
            generateAndPlayTone(
                startFreq = 110f,
                endFreq = 520f,
                durationMs = 120,
                volume = 0.3f,
                waveform = Waveform.SINE
            )
        }
    }

    fun playExplosion() {
        if (isMuted) return
        scope.launch {
            generateAndPlayTone(
                startFreq = 140f,
                endFreq = 25f,
                durationMs = 500,
                volume = 0.8f,
                waveform = Waveform.NOISE
            )
        }
    }

    fun playLightning() {
        if (isMuted) return
        scope.launch {
            generateAndPlayTone(
                startFreq = 800f,
                endFreq = 80f,
                durationMs = 300,
                volume = 0.6f,
                waveform = Waveform.SAWTOOTH
            )
        }
    }

    fun playWin() {
        if (isMuted) return
        scope.launch {
            generateAndPlayTone(440f, 440f, 100, 0.4f, Waveform.SINE)
            delay(110)
            generateAndPlayTone(554f, 554f, 100, 0.4f, Waveform.SINE)
            delay(110)
            generateAndPlayTone(659f, 659f, 100, 0.4f, Waveform.SINE)
            delay(110)
            generateAndPlayTone(880f, 880f, 350, 0.5f, Waveform.SINE)
        }
    }

    fun playSelect() {
        if (isMuted) return
        scope.launch {
            generateAndPlayTone(400f, 600f, 80, 0.4f, Waveform.TRIANGLE)
        }
    }

    enum class Waveform { SINE, TRIANGLE, SAWTOOTH, NOISE }

    private fun generateAndPlayTone(
        startFreq: Float,
        endFreq: Float,
        durationMs: Int,
        volume: Float,
        waveform: Waveform
    ) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * (durationMs / 1000f)).toInt()
            if (numSamples <= 0) return
            val buffer = ShortArray(numSamples)

            for (i in 0 until numSamples) {
                val t = i.toFloat() / numSamples
                val currentFreq = startFreq + (endFreq - startFreq) * t
                val angle = 2.0 * Math.PI * currentFreq * (i.toFloat() / sampleRate)
                
                var sampleValue = when (waveform) {
                    Waveform.SINE -> sin(angle).toFloat()
                    Waveform.TRIANGLE -> {
                        val x = (angle / (2.0 * Math.PI)).toFloat()
                        val phase = x - floor(x)
                        if (phase < 0.5f) 4f * phase - 1f else 3f - 4f * phase
                    }
                    Waveform.SAWTOOTH -> {
                        val x = (angle / (2.0 * Math.PI)).toFloat()
                        2f * (x - floor(x)) - 1f
                    }
                    Waveform.NOISE -> {
                        val sineVal = sin(angle).toFloat()
                        val noiseVal = (Math.random() * 2.0 - 1.0).toFloat()
                        0.2f * sineVal + 0.8f * noiseVal
                    }
                }

                // Apply volume envelope (fade out toward the end)
                val envelope = if (t > 0.7f) (1.0f - t) / 0.3f else 1.0f
                sampleValue *= envelope * Short.MAX_VALUE * volume

                buffer[i] = sampleValue.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            val audioTrack = AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                numSamples * 2,
                AudioTrack.MODE_STATIC
            )

            audioTrack.write(buffer, 0, numSamples)
            audioTrack.play()
            
            // Release resources after playback completed
            scope.launch {
                delay(durationMs + 100L)
                try {
                    audioTrack.release()
                } catch (ignored: Exception) {}
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
