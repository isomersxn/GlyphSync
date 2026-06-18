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
 * Control panel: grant the two permissions, and test the Glyphs both with and
 * without sound so we can tell exactly what works.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private var glyph: GlyphController? = null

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

        // ── No-sound test: proves the Glyph hardware/SDK works on its own ──────────
        b.btnTestGlyph.setOnClickListener {
            b.glyphStatus.text = "Connecting to Glyphs…"
            glyph?.release()
            glyph = GlyphController(this).also { gc ->
                gc.init { connected, registered ->
                    when {
                        !connected -> b.glyphStatus.text =
                            "❌ Couldn't reach the Glyph service. Are you on a Nothing Phone (2a)?"
                        !registered -> b.glyphStatus.text =
                            "❌ Glyph service reached but it rejected the app (key problem)."
                        else -> {
                            b.glyphStatus.text = "✅ Connected! Watch the lights sweep."
                            gc.runSweep()
                        }
                    }
                }
            }
        }

        // ── With-sound test: the real feature (needs audio actually playing) ──────
        b.btnTest.setOnClickListener {
            startService(
                Intent(this, GlyphSyncService::class.java).setAction(GlyphSyncService.ACTION_START)
            )
            b.glyphStatus.text = "Playing? Make sure music/video is playing out loud, then watch."
        }
        b.btnTestStop.setOnClickListener {
            startService(
                Intent(this, GlyphSyncService::class.java).setAction(GlyphSyncService.ACTION_STOP)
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
        b.statusMic.text = getString(R.string.status_mic, if (micGranted) "✅" else "❌")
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

    override fun onDestroy() {
        glyph?.release()
        glyph = null
        super.onDestroy()
    }

    companion object {
        private const val REQ_MIC = 1
    }
}
