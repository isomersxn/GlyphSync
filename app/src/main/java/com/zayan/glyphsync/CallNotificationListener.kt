package com.zayan.glyphsync

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

/**
 * Watches every posted notification and detects WhatsApp's incoming-call banner.
 * When one appears it starts [GlyphSyncService]; when it's dismissed/answered it
 * stops it. This is what turns "a call is ringing" into "drive the Glyphs".
 */
class CallNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!isWhatsAppIncomingCall(sbn)) return
        Log.d(TAG, "WhatsApp incoming call detected -> start sync")
        startService(
            Intent(this, GlyphSyncService::class.java)
                .setAction(GlyphSyncService.ACTION_START)
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName != WHATSAPP_PKG) return
        // Call banner gone -> answered, declined, or missed. Stop driving Glyphs.
        Log.d(TAG, "WhatsApp call notification removed -> stop sync")
        startService(
            Intent(this, GlyphSyncService::class.java)
                .setAction(GlyphSyncService.ACTION_STOP)
        )
    }

    private fun isWhatsAppIncomingCall(sbn: StatusBarNotification): Boolean {
        if (sbn.packageName != WHATSAPP_PKG) return false
        val n = sbn.notification ?: return false

        // WhatsApp tags its ringing call as CATEGORY_CALL. This is the reliable signal.
        if (n.category == Notification.CATEGORY_CALL) return true

        // Fallback: match on the banner text in case the category is absent on some builds.
        val extras = n.extras ?: return false
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val blob = "$title $text".lowercase()
        return blob.contains("incoming voice call") ||
            blob.contains("incoming video call") ||
            blob.contains("whatsapp call")
    }

    companion object {
        private const val TAG = "CallNotifListener"
        private const val WHATSAPP_PKG = "com.whatsapp"
        // For WhatsApp Business, also match "com.whatsapp.w4b".
    }
}
