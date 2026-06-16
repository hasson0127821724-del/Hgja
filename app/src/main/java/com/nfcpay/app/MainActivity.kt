package com.nfcpay.app

import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.nfcpay.app.navigation.NfcPayNavGraph
import com.nfcpay.app.ui.theme.DeepBackground
import com.nfcpay.app.ui.theme.NfcPayTheme

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay – Main Activity
// Hosts Compose NavHost and manages NFC foreground dispatch
// ─────────────────────────────────────────────────────────────────────────────

class MainActivity : ComponentActivity() {

    companion object {
        private const val TAG = "MainActivity"
    }

    // ── NFC ──────────────────────────────────────────────────────────────────
    private var nfcAdapter: NfcAdapter? = null
    private var pendingIntent: PendingIntent? = null
    private val techFilters = arrayOf(
        arrayOf("android.nfc.tech.IsoDep"),
        arrayOf("android.nfc.tech.NfcA"),
        arrayOf("android.nfc.tech.NfcB")
    )

    // ─────────────────────────────────────────────────────────────────────────
    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash screen (required before super.onCreate for API 31+)
        installSplashScreen()

        super.onCreate(savedInstanceState)

        // Edge-to-edge display
        enableEdgeToEdge()

        // ── NFC Adapter setup ─────────────────────────────────────────────────
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        if (nfcAdapter == null) {
            Log.w(TAG, "NFC not available on this device")
        }

        // Pending intent for foreground dispatch (API-safe flags)
        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            pendingIntentFlags
        )

        // ── Compose UI ────────────────────────────────────────────────────────
        setContent {
            NfcPayTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DeepBackground)
                ) {
                    val navController = rememberNavController()
                    NfcPayNavGraph(navController = navController)
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Lifecycle – NFC Foreground Dispatch
    // When the app is in foreground, intercept NFC intents before other apps
    // ─────────────────────────────────────────────────────────────────────────

    override fun onResume() {
        super.onResume()
        enableNfcForegroundDispatch()
    }

    override fun onPause() {
        super.onPause()
        disableNfcForegroundDispatch()
    }

    private fun enableNfcForegroundDispatch() {
        val adapter = nfcAdapter ?: return
        if (!adapter.isEnabled) {
            Log.w(TAG, "NFC is disabled")
            return
        }
        try {
            val intentFilters = arrayOf(
                IntentFilter(NfcAdapter.ACTION_TECH_DISCOVERED),
                IntentFilter(NfcAdapter.ACTION_TAG_DISCOVERED)
            )
            adapter.enableForegroundDispatch(this, pendingIntent, intentFilters, techFilters)
            Log.d(TAG, "NFC foreground dispatch enabled")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to enable NFC foreground dispatch: ${e.message}")
        }
    }

    private fun disableNfcForegroundDispatch() {
        try {
            nfcAdapter?.disableForegroundDispatch(this)
            Log.d(TAG, "NFC foreground dispatch disabled")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to disable NFC foreground dispatch: ${e.message}")
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Handle incoming NFC intent (card reading mode)
    // ─────────────────────────────────────────────────────────────────────────
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Log.d(TAG, "onNewIntent: ${intent.action}")

        when (intent.action) {
            NfcAdapter.ACTION_TECH_DISCOVERED,
            NfcAdapter.ACTION_TAG_DISCOVERED -> {
                val tag: Tag? = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
                if (tag != null) {
                    handleNfcTag(tag)
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Process a discovered NFC tag (reader mode – not HCE)
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleNfcTag(tag: Tag) {
        Log.i(TAG, "NFC Tag discovered: ${tag.id?.toHexString() ?: "unknown"}")
        Log.d(TAG, "Tech list: ${tag.techList.joinToString()}")

        // Try IsoDep (ISO 14443-4) first – most payment cards
        val isoDep = IsoDep.get(tag)
        if (isoDep != null) {
            readIsoDepTag(isoDep)
            return
        }

        Toast.makeText(this, "NFC tag detected (UID: ${tag.id?.toHexString()})", Toast.LENGTH_SHORT).show()
    }

    private fun readIsoDepTag(isoDep: IsoDep) {
        Thread {
            try {
                isoDep.connect()
                isoDep.timeout = 2000

                // SELECT NFC Pay AID
                val selectAid = byteArrayOf(
                    0x00, 0xA4.toByte(), 0x04, 0x00,  // CLA INS P1 P2
                    0x05,                              // Lc (AID length)
                    0xF0.toByte(), 0x01, 0x02, 0x03, 0x04 // AID
                )

                val response = isoDep.transceive(selectAid)
                Log.i(TAG, "Card SELECT response: ${response.toHexString()}")

                runOnUiThread {
                    val sw1 = response.getOrNull(response.size - 2)
                    val sw2 = response.getOrNull(response.size - 1)
                    val msg = if (sw1 == 0x90.toByte() && sw2 == 0x00.toByte()) {
                        "✓ NFC Pay card detected"
                    } else {
                        "Card found (SW: ${"%02X%02X".format(sw1 ?: 0, sw2 ?: 0)})"
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "IsoDep error: ${e.message}")
                runOnUiThread {
                    Toast.makeText(this, "Error reading NFC card", Toast.LENGTH_SHORT).show()
                }
            } finally {
                try { isoDep.close() } catch (_: Exception) {}
            }
        }.start()
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Utility
    // ─────────────────────────────────────────────────────────────────────────
    private fun ByteArray.toHexString(): String =
        joinToString("") { "%02X".format(it) }
}
