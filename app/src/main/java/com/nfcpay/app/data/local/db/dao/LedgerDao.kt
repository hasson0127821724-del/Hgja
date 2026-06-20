package com.nfcpay.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nfcpay.app.data.local.db.entities.LedgerEntryEntity

// ─────────────────────────────────────────────────────────────────────────────
// LedgerDao – append-only by design. There is intentionally no @Update or
// @Delete here: ledger rows are immutable once written.
// ─────────────────────────────────────────────────────────────────────────────

@Dao
interface LedgerDao {

    @Query("SELECT * FROM ledger_entries WHERE wallet_id = :walletId ORDER BY sequence_number ASC")
    suspend fun getAllForWallet(walletId: String): List<LedgerEntryEntity>

    @Query("SELECT * FROM ledger_entries WHERE wallet_id = :walletId ORDER BY sequence_number DESC LIMIT 1")
    suspend fun getLatestForWallet(walletId: String): LedgerEntryEntity?

    @Query("SELECT * FROM ledger_entries WHERE wallet_id = :walletId ORDER BY sequence_number DESC LIMIT 1")
    fun getLatestForWalletBlocking(walletId: String): LedgerEntryEntity?

    @Query("SELECT COUNT(*) FROM ledger_entries WHERE wallet_id = :walletId")
    suspend fun countForWallet(walletId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: LedgerEntryEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun insertBlocking(entry: LedgerEntryEntity)
}
