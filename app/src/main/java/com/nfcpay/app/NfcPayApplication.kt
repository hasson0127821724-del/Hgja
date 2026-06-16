package com.nfcpay.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay Application
// ─────────────────────────────────────────────────────────────────────────────

class NfcPayApplication : Application() {

    companion object {
        private const val TAG = "NfcPayApp"

        const val NOTIFICATION_CHANNEL_NFC = "nfc_payment_channel"
        const val NOTIFICATION_CHANNEL_TRANSACTIONS = "transaction_channel"

        lateinit var instance: NfcPayApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        Log.i(TAG, "NFC Pay Application starting")
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            // NFC Payment service channel
            NotificationChannel(
                NOTIFICATION_CHANNEL_NFC,
                "NFC Payment Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notifications for active NFC payment sessions"
                setShowBadge(false)
                manager.createNotificationChannel(this)
            }

            // Transaction notifications channel
            NotificationChannel(
                NOTIFICATION_CHANNEL_TRANSACTIONS,
                "Transaction Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time alerts for incoming and outgoing transactions"
                enableLights(true)
                enableVibration(true)
                manager.createNotificationChannel(this)
            }

            Log.d(TAG, "Notification channels created")
        }
    }
}
