package com.example.utils

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.sin

object SoundSynth {
    private val scope = CoroutineScope(Dispatchers.Default)

    fun playFlap() {
        scope.launch {
            generateAndPlayTone(350f, 680f, 95)
        }
    }

    fun playPoint() {
        scope.launch {
            generateAndPlayTone(850f, 1200f, 80)
        }
    }

    fun playCrash() {
        scope.launch {
            generateAndPlayTone(250f, 60f, 250)
        }
    }

    fun playLevelUp() {
        scope.launch {
            // Cyber level up run
            generateAndPlayTone(440.0f, 440.0f, 70) // A4
            Thread.sleep(80)
            generateAndPlayTone(554.37f, 554.37f, 70) // C#5
            Thread.sleep(80)
            generateAndPlayTone(659.25f, 659.25f, 70) // E5
            Thread.sleep(80)
            generateAndPlayTone(880.00f, 880.00f, 150) // A5
        }
    }

    private fun generateAndPlayTone(startFreq: Float, endFreq: Float, durationMs: Int) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
            val sample = ShortArray(numSamples)

            for (i in 0 until numSamples) {
                val t = i.toFloat() / numSamples
                val currentFreq = startFreq + (endFreq - startFreq) * t
                val angle = 2.0 * Math.PI * i * currentFreq / sampleRate
                val envelope = if (t > 0.82f) (1.0f - t) / 0.18f else 1.0f
                sample[i] = (sin(angle) * Short.MAX_VALUE * 0.35f * envelope).toInt().toShort()
            }

            val bufferSize = numSamples * 2
            val audioTrack = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize,
                    AudioTrack.MODE_STATIC
                )
            }

            audioTrack.write(sample, 0, numSamples)
            audioTrack.play()

            // Stop and release in background after play completes
            scope.launch {
                Thread.sleep(durationMs.toLong() + 100L)
                try {
                    audioTrack.stop()
                    audioTrack.release()
                } catch (_: Exception) {}
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
