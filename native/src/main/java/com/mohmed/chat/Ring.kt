package com.mohmed.chat

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * رنة المكالمه: نغمة الرن اللي على الجهاز على التكرار + اهتزاز، لحد ما يرد أو يرفض أو تعدّي المده.
 * بتشتغل من خدمة الإشعارات عشان تسمع والتطبيق مقفول أو الشاشه مقفوله.
 */
object Ring {

    const val RING_MS = 180000L
    private var mp: MediaPlayer? = null
    private var tone: android.media.ToneGenerator? = null
    private var vib: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private val stopper = Runnable { stopNow() }
    private val toneTick = object : Runnable {
        override fun run() {
            try {
                tone?.startTone(android.media.ToneGenerator.TONE_SUP_RINGTONE, 1200)
            } catch (ignored: Exception) {
            }
            handler.postDelayed(this, 3000L)
        }
    }

    /** لو الجهاز مرجّعش نغمة أصلاً: نغمة رن بسيطه من الـToneGenerator على مسار المكالمه. */
    private fun startFallbackTone() {
        try {
            tone = android.media.ToneGenerator(android.media.AudioManager.STREAM_VOICE_CALL, 85)
            handler.removeCallbacks(toneTick)
            handler.post(toneTick)
        } catch (ignored: Exception) {
        }
    }

    @Synchronized
    fun start(ctx: Context) {
        stop(ctx)
        val app = ctx.applicationContext
        try {
            // نغمة الرن اللي على الجهاز نفسه، على مسار صوت المكالمه، متكرره لحد ما يرد أو يرفض أو تعدي المده
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            if (uri != null) {
                val p = MediaPlayer()
                p.setDataSource(app, uri)
                p.isLooping = true
                p.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                p.prepare()
                p.start()
                mp = p
            } else {
                startFallbackTone()
            }
        } catch (ignored: Exception) {
            startFallbackTone()
        }
        try {
            val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0, 800, 800)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(pattern, 1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(pattern, 1)
            }
            vib = v
        } catch (ignored: Exception) {
        }
        handler.removeCallbacks(stopper)
        handler.postDelayed(stopper, RING_MS)
    }

    @Synchronized
    fun stop(ctx: Context?) {
        handler.removeCallbacks(stopper)
        stopNow()
    }

    @Synchronized
    private fun stopNow() {
        try {
            mp?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (ignored: Exception) {
        }
        mp = null
        handler.removeCallbacks(toneTick)
        try {
            tone?.stopTone()
            tone?.release()
        } catch (ignored: Exception) {
        }
        tone = null
        try {
            vib?.cancel()
        } catch (ignored: Exception) {
        }
        vib = null
    }
}

/** لما المستخدم يمسح إشعار المكالمه: الرنه تقف. */
class RingStopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Ring.stop(context)
    }
}
