package com.zayan.glyphsync

import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphFrame
import com.nothing.ketchum.GlyphManager

/**
 * Thin wrapper around Nothing's GlyphManager.
 *
 * Call [init] once (it connects asynchronously and reports back through onReady
 * whether the SDK accepted the app), then [setProgress] / [setLevel] to light the
 * C-strip, then [turnOff] + [release].
 */
class GlyphController(private val context: Context) {

    private var manager: GlyphManager? = null
    private val main = Handler(Looper.getMainLooper())

    @Volatile var connected = false; private set
    @Volatile var registered = false; private set

    /** Reports (connected, registered). registered == false usually means a bad/absent key. */
    private var onReady: ((connected: Boolean, registered: Boolean) -> Unit)? = null

    private val callback = object : GlyphManager.Callback {
        override fun onServiceConnected(name: ComponentName?) {
            var reg = false
            try {
                // Phone (2a) == DEVICE_23111. register() returns true if the SDK accepts us.
                reg = manager?.register(Glyph.DEVICE_23111) ?: false
                registered = reg
                manager?.openSession()
                connected = true
                Log.d(TAG, "connected; register=$reg")
            } catch (e: Exception) {
                Log.e(TAG, "register/openSession failed", e)
            }
            main.post { onReady?.invoke(connected, reg) }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            connected = false
            Log.d(TAG, "service disconnected")
        }
    }

    fun init(onReady: ((connected: Boolean, registered: Boolean) -> Unit)? = null) {
        this.onReady = onReady
        manager = GlyphManager.getInstance(context.applicationContext)
        manager?.init(callback)
    }

    /** Light the C-strip up to [level] (0f..1f). No audio needed. */
    fun setProgress(level: Float) {
        val mgr = manager ?: return
        if (!connected) return
        try {
            val frame: GlyphFrame = mgr.glyphFrameBuilder
                .buildChannel(Glyph.Code_23111.C_1) // any C index selects the C strip
                .build()
            mgr.displayProgress(frame, (level.coerceIn(0f, 1f) * 100).toInt())
        } catch (e: Exception) {
            Log.e(TAG, "setProgress failed", e)
        }
    }

    /** Same as setProgress but also flashes the A/B zones on loud peaks (used for audio sync). */
    fun setLevel(level: Float) {
        setProgress(level)
        val mgr = manager ?: return
        if (connected && level > PEAK_THRESHOLD) {
            try {
                val flash = mgr.glyphFrameBuilder
                    .buildChannel(Glyph.Code_23111.A)
                    .buildChannel(Glyph.Code_23111.B)
                    .build()
                mgr.toggle(flash)
            } catch (e: Exception) {
                Log.e(TAG, "peak flash failed", e)
            }
        }
    }

    /** A self-contained up/down sweep so you can see the lights without playing any sound. */
    fun runSweep(passes: Int = 2) {
        val stepMs = 40L
        var t = 0
        val total = passes * 50 // 25 up + 25 down per pass
        val tick = object : Runnable {
            override fun run() {
                if (!connected || t > total) { turnOff(); return }
                val phase = t % 50
                val level = if (phase <= 25) phase / 25f else (50 - phase) / 25f
                setProgress(level)
                t++
                main.postDelayed(this, stepMs)
            }
        }
        main.post(tick)
    }

    fun turnOff() {
        try { manager?.turnOff() } catch (e: Exception) { Log.e(TAG, "turnOff failed", e) }
    }

    fun release() {
        try {
            manager?.turnOff()
            manager?.closeSession()
            manager?.unInit()
        } catch (e: Exception) {
            Log.e(TAG, "release failed", e)
        }
        manager = null
        connected = false
        registered = false
    }

    companion object {
        private const val TAG = "GlyphController"
        private const val PEAK_THRESHOLD = 0.7f
    }
}
