package com.nfcpay.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import com.nfcpay.app.data.local.db.NfcPayDatabase
import com.nfcpay.app.data.local.db.entities.WalletEntity
import com.nfcpay.app.security.KeyManager
import com.nfcpay.app.security.PinManager
import com.nfcpay.app.wallet.WalletEngine
import com.nfcpay.app.wallet.toMinorUnits
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay Application
//
// This is where the local payment system actually comes alive:
//  - the Android Keystore signing key is generated once, on first run
//  - the Room ledger database is opened
//  - new wallets are seeded with a starting balance via a REAL, signed,
//    ledger-logged CREDIT transaction (channel "TOP_UP") rather than by
//    writing a balance number directly — so even demo data is backed by
//    the same integrity guarantees as everything a user does afterwards.
//    A brand-new wallet therefore starts with genuinely EMPTY transaction
//    history beyond that one funding event, which is the honest behaviour
//    of a real ledger rather than fabricated demo rows.
// ─────────────────────────────────────────────────────────────────────────────

private data class WalletSeed(
    val type: String,
    val startingBalance: Double,
    val dailyLimit: Double,
    val isPrimaryForNfc: Boolean
)

class NfcPayApplication : Application() {

    companion object {
        private const val TAG = "NfcPayApp"

        const val NOTIFICATION_CHANNEL_NFC = "nfc_payment_channel"
        const val NOTIFICATION_CHANNEL_TRANSACTIONS = "transaction_channel"

        lateinit var instance: NfcPayApplication
            private set
    }

    /** Process-lifetime scope for one-off startup work (key generation, DB seeding). */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: NfcPayDatabase by lazy { NfcPayDatabase.getInstance(this) }
    val walletEngine: WalletEngine by lazy { WalletEngine(database) }
    val pinManager: PinManager by lazy { PinManager(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
        Log.i(TAG, "NFC Pay Application starting")
        createNotificationChannels()

        appScope.launch {
            try {
                KeyManager.ensureKeyExists()
                seedWalletsIfEmpty()
            } catch (e: Exception) {
                // Never let a startup hiccup (e.g. an emulator with limited
                // Keystore support, or a transient I/O error) crash the
                // whole app before the UI even has a chance to render.
                Log.e(TAG, "Startup initialization failed: ${e.message}", e)
            }
        }
    }

    private suspend fun seedWalletsIfEmpty() {
        val walletDao = database.walletDao()
        if (walletDao.count() > 0) {
            Log.d(TAG, "Wallets already present — skipping seed")
            return
        }

        val today = LocalDate.now(ZoneOffset.UTC).toEpochDay()
        val now = System.currentTimeMillis()

        val seeds = listOf(
            WalletSeed(type = "PERSONAL", startingBalance = 15_420.50, dailyLimit = 5_000.0, isPrimaryForNfc = true),
            WalletSeed(type = "SAVINGS", startingBalance = 42_000.00, dailyLimit = 5_000.0, isPrimaryForNfc = false),
            WalletSeed(type = "MERCHANT", startingBalance = 8_750.25, dailyLimit = 5_000.0, isPrimaryForNfc = false)
        )

        seeds.forEachIndexed { index, seed ->
            val walletId = UUID.randomUUID().toString()

            walletDao.insert(
                WalletEntity(
                    id = walletId,
                    type = seed.type,
                    balanceMinor = 0L, // funded just below via a real signed CREDIT
                    currency = "SDG",
                    status = "ACTIVE",
                    dailyLimitMinor = seed.dailyLimit.toMinorUnits(),
                    dailySpentMinor = 0L,
                    dailySpentResetEpochDay = today,
                    nextAtc = 1L,
                    isPrimaryForNfc = seed.isPrimaryForNfc,
                    createdAt = now + index // stable, distinct ordering
                )
            )

            walletEngine.credit(
                walletId = walletId,
                amountMinor = seed.startingBalance.toMinorUnits(),
                channel = "TOP_UP",
                counterPartyId = "SYSTEM",
                counterPartyName = "Initial top-up",
                note = "Starting balance"
            )
        }

        Log.i(TAG, "Seeded ${seeds.size} wallets, each funded via a signed ledger transaction")
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            NotificationChannel(
                NOTIFICATION_CHANNEL_NFC,
                "NFC Payment Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notifications for active NFC payment sessions"
                setShowBadge(false)
                manager.createNotificationChannel(this)
            }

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
