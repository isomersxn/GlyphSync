package com.zayan.glyphsync

import android.content.ComponentName
import android.content.Context
import android.util.Log
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphFrame
import com.nothing.ketchum.GlyphManager

/**
 * Thin wrapper around Nothing's GlyphManager.
 *
 * Lifecycle: call [init] once (it connects to the Glyph service asynchronously),
 * then [setLevel] as often as you like while a call rings, then [turnOff] + [release].
 *
 * NOTE ON API VERSIONS: the GDK's builder helper names have shifted slightly between
 * community releases (e.g. buildChannelC vs buildChannel(int)). If your jar doesn't
 * compile against the calls below, open the official sample app for your jar version
 * and match its method names — the concepts (register -> openSession -> displayProgress)
 * are stable.
 */
class GlyphController(private val context: Context) {

    private var manager: GlyphManager? = null
    @Volatile private var connected = false

    private val callback = object : GlyphManager.Callback {
        override fun onServiceConnected(name: ComponentName?) {
            try {
                // Phone (2a) == DEVICE_23111. Use DEVICE_23113 for the 2a Plus.
                manager?.register(Glyph.DEVICE_23111)
                manager?.openSession()
                connected = true
                Log.d(TAG, "Glyph session open")
            } catch (e: Exception) {
                Log.e(TAG, "register/openSession failed", e)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            connected = false
            Log.d(TAG, "Glyph service disconnected")
        }
    }

    fun init() {
        manager = GlyphManager.getInstance(context.applicationContext)
        manager?.init(callback)
    }

    /**
     * Light the C-strip as a VU meter proportional to [level] (0f..1f), and flash the
     * A/B zones on loud peaks so the lights actually "dance" with the ringtone.
     */
    fun setLevel(level: Float) {
        val mgr = manager ?: return
        if (!connected) return
        val clamped = level.coerceIn(0f, 1f)
        try {
            // Main amplitude meter on the long C channel (0..100).
            val progress = (clamped * 100).toInt()
            val cFrame: GlyphFrame = mgr.glyphFrameBuilder
                .buildChannel(Glyph.Code_23111.C_1) // any C index selects the C strip for progress
                .build()
            mgr.displayProgress(cFrame, progress)

            // Peak flash on the A/B zones.
            if (clamped > PEAK_THRESHOLD) {
                val flash: GlyphFrame = mgr.glyphFrameBuilder
                    .buildChannel(Glyph.Code_23111.A)
                    .buildChannel(Glyph.Code_23111.B)
                    .build()
                mgr.toggle(flash)
            }
        } catch (e: Exception) {
            Log.e(TAG, "setLevel failed", e)
        }
    }

    fun turnOff() {
        try {
            manager?.turnOff()
        } catch (e: Exception) {
            Log.e(TAG, "turnOff failed", e)
        }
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
    }

    companion object {
        private const val TAG = "GlyphController"
        private const val PEAK_THRESHOLD = 0.7f
    }
}
