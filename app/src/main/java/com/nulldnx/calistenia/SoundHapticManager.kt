package com.nulldnx.calistenia

import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class SoundHapticManager(private val context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_ALARM, 100)
    } catch (_: Exception) {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 100)
        } catch (_: Exception) {
            try {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
            } catch (_: Exception) {
                null
            }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    fun playTick() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 70)
        } catch (_: Exception) {}
        vibrate(35)
    }

    fun playGo() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
        } catch (_: Exception) {}
        vibrate(120)
    }

    /**
     * Loud, unmistakable beep sequence and vibration when a countdown timer reaches 0.
     * Fires a triple-beep sequence and plays system notification chime.
     */
    fun playTimerAlarm() {
        // 1. Triple beep sequence via ToneGenerator
        val tg = toneGenerator
        if (tg != null) {
            try {
                tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
                mainHandler.postDelayed({
                    try {
                        tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
                        mainHandler.postDelayed({
                            try {
                                tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 450)
                            } catch (_: Exception) {}
                        }, 280)
                    } catch (_: Exception) {}
                }, 280)
            } catch (_: Exception) {
                try {
                    tg.startTone(ToneGenerator.TONE_PROP_BEEP, 600)
                } catch (_: Exception) {}
            }
        }

        // 2. Play system alert / notification sound via RingtoneManager
        try {
            val alertUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            if (alertUri != null) {
                val ringtone = RingtoneManager.getRingtone(context.applicationContext, alertUri)
                ringtone?.play()
            }
        } catch (_: Exception) {}

        // 3. Distinct triple vibration burst
        vibratePattern(longArrayOf(0, 250, 100, 250, 100, 450))
    }

    fun playDone() {
        playTimerAlarm()
    }

    fun vibrateShort() {
        vibrate(30)
    }

    private fun vibrate(millis: Long) {
        vibrator?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                it.vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                it.vibrate(millis)
            }
        }
    }

    private fun vibratePattern(pattern: LongArray) {
        vibrator?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                it.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                it.vibrate(pattern, -1)
            }
        }
    }

    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        try {
            toneGenerator?.release()
        } catch (_: Exception) {}
        toneGenerator = null
    }
}
