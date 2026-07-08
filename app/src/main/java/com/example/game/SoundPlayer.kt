package com.example.game

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

object SoundPlayer {
    private var toneGenerator: ToneGenerator? = null

    init {
        try {
            // Initialize with System stream type at 80% volume
            toneGenerator = ToneGenerator(AudioManager.STREAM_SYSTEM, 80)
        } catch (e: Exception) {
            Log.e("SoundPlayer", "Failed to initialize ToneGenerator: ${e.message}")
        }
    }

    fun playBuildSound() {
        try {
            // TONE_CDMA_PIP is a neat short beep
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_PIP, 50)
        } catch (e: Exception) {
            // Fail silently
        }
    }

    fun playDestroySound() {
        try {
            // TONE_PROP_NACK is a slightly lower, dual-pitch tone
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 80)
        } catch (e: Exception) {
            // Fail silently
        }
    }

    fun playSuccessSound() {
        try {
            // Play a nice success beep sequence
            Thread {
                try {
                    toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 100)
                    Thread.sleep(120)
                    toneGenerator?.startTone(ToneGenerator.TONE_CDMA_HIGH_L, 150)
                } catch (e: InterruptedException) {
                    // Ignore
                }
            }.start()
        } catch (e: Exception) {
            // Fail silently
        }
    }

    fun playClickSound() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 40)
        } catch (e: Exception) {
            // Fail silently
        }
    }

    fun playScaleSound(index: Int) {
        try {
            val tones = listOf(
                ToneGenerator.TONE_PROP_BEEP, // Low/std
                ToneGenerator.TONE_PROP_ACK,  // Mid
                ToneGenerator.TONE_CDMA_PIP,  // Crisp click
                ToneGenerator.TONE_SUP_DIAL,  // Dial tone
                ToneGenerator.TONE_CDMA_KEYPAD_VOLUME_KEY_LITE, // High spark
                ToneGenerator.TONE_CDMA_HIGH_L // Top octave
            )
            val selectedTone = tones[index.coerceIn(0, tones.size - 1)]
            toneGenerator?.startTone(selectedTone, 70)
        } catch (e: Exception) {
            // Fail silently
        }
    }
}
