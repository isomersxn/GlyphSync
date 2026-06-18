package com.zayan.glyphsync

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.audiofx.Visualizer
import android.os.Build
import android.os.IBinder
import android.util.Log
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Foreground service that, while a WhatsApp call rings, reads the *live* audio
 * envelope of whatever ringtone is playing and maps its loudness onto the Glyphs.
 *
 * The audio is read with a [Visualizer] attached to audio session 0 (the global
 * output mix). That is what makes the lights follow YOUR actual ringtone instead of
 * a canned pattern. On some hardened Android builds session-0 capture is blocked for
 * non-system apps; see README for the file-analysis fallback if that happens here.
 */
class GlyphSyncService : Service() {

    private val glyph by lazy { GlyphController(this) }
    private var visualizer: Visualizer? = null
    private var running = false

    // Simple envelope follower so the meter rises fast and falls smoothly.
    private var smoothed = 0f

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start()
            ACTION_STOP -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun start() {
        if (running) return
        running = true
        startForegroundCompat()
        glyph.init()
        startVisualizer()
    }

    private fun startForegroundCompat() {
        val mgr = getSystemService(NotificationManager::class.java)
        mgr.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Glyph Sync", NotificationManager.IMPORTANCE_LOW)
        )
        val note: Notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Syncing Glyphs to your ringtone")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTE_ID, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTE_ID, note)
        }
    }

    private fun startVisualizer() {
        try {
            visualizer = Visualizer(0).apply {           // 0 = global output mix
                captureSize = Visualizer.getCaptureSizeRange()[1]
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(v: Visualizer, wave: ByteArray, rate: Int) {
                            glyph.setLevel(amplitudeOf(wave))
                        }
                        override fun onFftDataCapture(v: Visualizer, fft: ByteArray, rate: Int) {}
                    },
                    Visualizer.getMaxCaptureRate(),       // fastest update rate
                    true,  // waveform
                    false  // fft (not needed for a loudness meter)
                )
                enabled = true
            }
            Log.d(TAG, "Visualizer started")
        } catch (e: Exception) {
            // Most likely: missing RECORD_AUDIO grant, or session-0 capture blocked.
            Log.e(TAG, "Visualizer init failed; falling back to no-op", e)
        }
    }

    /** RMS of the 8-bit PCM waveform, smoothed, normalised to 0f..1f. */
    private fun amplitudeOf(wave: ByteArray): Float {
        if (wave.isEmpty()) return 0f
        var sumSq = 0.0
        for (b in wave) {
            val centered = (b.toInt() and 0xFF) - 128   // 0..255 -> -128..127
            sumSq += (centered * centered).toDouble()
        }
        val rms = sqrt(sumSq / wave.size).toFloat() / 128f   // 0f..1f
        // Attack fast, release slow -> a lively but not jittery meter.
        smoothed = if (rms > smoothed) rms else smoothed + (rms - smoothed) * RELEASE
        return smoothed.coerceIn(0f, 1f)
    }

    override fun onDestroy() {
        running = false
        try {
            visualizer?.enabled = false
            visualizer?.release()
        } catch (_: Exception) {}
        visualizer = null
        glyph.turnOff()
        glyph.release()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "GlyphSyncService"
        const val ACTION_START = "com.zayan.glyphsync.START"
        const val ACTION_STOP = "com.zayan.glyphsync.STOP"
        private const val CHANNEL_ID = "glyph_sync"
        private const val NOTE_ID = 42
        private const val RELEASE = 0.25f
    }
}
