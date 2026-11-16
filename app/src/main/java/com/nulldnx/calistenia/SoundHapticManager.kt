package com.nulldnx.calistenia

import android.content.Context
import android.media.AudioAttributes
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

    // Try STREAM_MUSIC first (user-controlled media volume for workouts), fallback to STREAM_ALARM or STREAM_NOTIFICATION
    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 100)
    } catch (_: Exception) {
        try {
            ToneGenerator(AudioManager.STREAM_ALARM, 100)
        } catch (_: Exception) {
            try {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
            } catch (_: Exception) {
                null
            }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    private fun playToneSafe(toneType: Int, durationMs: Int) {
        val tg = toneGenerator ?: return
        try {
            tg.startTone(toneType, durationMs)
        } catch (_: Exception) {
            try {
                tg.startTone(ToneGenerator.TONE_PROP_BEEP, durationMs)
            } catch (_: Exception) {}
        }
    }

    fun playTick() {
        playToneSafe(ToneGenerator.TONE_PROP_BEEP, 70)
        vibrate(35)
    }

    fun playGo() {
        playToneSafe(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 220)
        vibrate(120)
    }

    /**
     * Loud, unmistakable beep sequence and vibration when a countdown timer reaches 0.
     * Fires a triple-beep sequence and plays system notification chime via USAGE_MEDIA.
     */
    fun playTimerAlarm() {
        // 1. Loud triple beep sequence via ToneGenerator (universal CDMA_ALERT_CALL_GUARD / BEEP)
        playToneSafe(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 200)
        mainHandler.postDelayed({
            playToneSafe(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 200)
            mainHandler.postDelayed({
                playToneSafe(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 450)
            }, 260)
        }, 260)

        // 2. Play system alert / notification sound via RingtoneManager forced to media/sonification channel
        try {
            val alertUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

            if (alertUri != null) {
                val ringtone = RingtoneManager.getRingtone(context.applicationContext, alertUri)
                if (ringtone != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        ringtone.audioAttributes = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    } else {
                        @Suppress("DEPRECATION")
                        ringtone.streamType = AudioManager.STREAM_MUSIC
                    }
                    ringtone.play()
                }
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
