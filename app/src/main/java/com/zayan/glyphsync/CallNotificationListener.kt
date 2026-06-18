package com.zayan.glyphsync

import android.app.Notification
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

/**
 * Detects WhatsApp's incoming-call notification and, as a DECISIVE TEST, drives a
 * solid bright Glyph of our own directly from here (no audio, no separate foreground
 * service — both of which the OS can block in the background).
 *
 * If you see this steady bright light during a WhatsApp call, our app can override the
 * system glyph and we can add real ringtone sync. If you only see the stock random
 * pattern, the OS is reserving call-time glyphs for itself.
 */
class CallNotificationListener : NotificationListenerService() {

    private val main = Handler(Looper.getMainLooper())
    private var glyph: GlyphController? = null
    @Volatile private var active = false

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!isWhatsAppIncomingCall(sbn)) return
        if (active) return            // ignore repeat updates for the same call
        active = true
        Log.d(TAG, "WhatsApp incoming call detected -> drive solid glyph")
        startSolidOverride()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName != WHATSAPP_PKG) return
        if (!active) return
        Log.d(TAG, "WhatsApp call gone -> stop")
        stopOverride()
    }

    private fun startSolidOverride() {
        glyph?.release()
        glyph = GlyphController(this).also { gc ->
            gc.init { connected, registered ->
                if (connected && registered) {
                    main.post(pulse)        // re-assert our light continuously
                } else {
                    Log.e(TAG, "glyph not available during call (connected=$connected, reg=$registered)")
                }
            }
        }
    }

    // Steady-bright with a slow breath so it's obviously "alive" and clearly ours,
    // re-asserted every 150ms to fight the system glyph for control.
    private val pulse = object : Runnable {
        private var t = 0
        override fun run() {
            if (!active) return
            // Oscillate between 65% and 100% — always clearly lit, never a meter.
            val phase = (t % 20) / 20f                 // 0..1
            val breath = 0.65f + 0.35f * kotlin.math.abs(1f - 2f * phase)
            glyph?.setProgress(breath)
            t++
            main.postDelayed(this, 150)
        }
    }

    private fun stopOverride() {
        active = false
        main.removeCallbacks(pulse)
        glyph?.turnOff()
        glyph?.release()
        glyph = null
    }

    override fun onListenerDisconnected() {
        stopOverride()
        super.onListenerDisconnected()
    }

    private fun isWhatsAppIncomingCall(sbn: StatusBarNotification): Boolean {
        if (sbn.packageName != WHATSAPP_PKG) return false
        val n = sbn.notification ?: return false
        if (n.category == Notification.CATEGORY_CALL) return true

        val extras = n.extras ?: return false
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val blob = "$title $text".lowercase()
        return blob.contains("incoming voice call") ||
            blob.contains("incoming video call") ||
            blob.contains("whatsapp call") ||
            blob.contains("calling")
    }

    companion object {
        private const val TAG = "CallNotifListener"
        private const val WHATSAPP_PKG = "com.whatsapp"
    }
}
