package com.nfcpay.app.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.nfcpay.app.data.local.db.dao.LedgerDao
import com.nfcpay.app.data.local.db.dao.TransactionDao
import com.nfcpay.app.data.local.db.dao.WalletDao
import com.nfcpay.app.data.local.db.entities.LedgerEntryEntity
import com.nfcpay.app.data.local.db.entities.TransactionEntity
import com.nfcpay.app.data.local.db.entities.WalletEntity

// ─────────────────────────────────────────────────────────────────────────────
// NfcPayDatabase – the local ledger. This, not any network call, is the
// authoritative source of truth for "how much money does this device hold
// right now" — which is what makes offline NFC tap-to-pay actually work.
// ─────────────────────────────────────────────────────────────────────────────

@Database(
    entities = [
        WalletEntity::class,
        TransactionEntity::class,
        LedgerEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NfcPayDatabase : RoomDatabase() {

    abstract fun walletDao(): WalletDao
    abstract fun transactionDao(): TransactionDao
    abstract fun ledgerDao(): LedgerDao

    companion object {
        private const val DATABASE_NAME = "nfcpay.db"

        @Volatile
        private var instance: NfcPayDatabase? = null

        fun getInstance(context: Context): NfcPayDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NfcPayDatabase::class.java,
                    DATABASE_NAME
                )
                    // No prior published schema exists for this app yet, so a
                    // destructive fallback is safe; replace with real migrations
                    // before this ships with real user data on real devices.
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
        }
    }
}
