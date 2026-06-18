package com.zayan.glyphsync

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.zayan.glyphsync.databinding.ActivityMainBinding

/**
 * Tiny control panel: walk the user through the two grants the app needs
 * (notification access + microphone) and let them fire a test sweep.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.btnNotificationAccess.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        b.btnMicPermission.setOnClickListener {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC
            )
        }
        b.btnTest.setOnClickListener {
            // Fire a one-shot test so you can see the lights without ringing yourself.
            startService(
                Intent(this, GlyphSyncService::class.java)
                    .setAction(GlyphSyncService.ACTION_START)
            )
        }
        b.btnTestStop.setOnClickListener {
            startService(
                Intent(this, GlyphSyncService::class.java)
                    .setAction(GlyphSyncService.ACTION_STOP)
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val notifGranted = notificationAccessGranted()
        val micGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        b.statusNotification.text = getString(
            R.string.status_notification, if (notifGranted) "✅" else "❌"
        )
        b.statusMic.text = getString(
            R.string.status_mic, if (micGranted) "✅" else "❌"
        )
    }

    private fun notificationAccessGranted(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver, "enabled_notification_listeners"
        ) ?: return false
        return enabled.contains(packageName)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refreshStatus()
    }

    companion object {
        private const val REQ_MIC = 1
    }
}
