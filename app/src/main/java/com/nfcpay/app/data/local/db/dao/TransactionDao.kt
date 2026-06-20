package com.nfcpay.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nfcpay.app.data.local.db.entities.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE wallet_id = :walletId ORDER BY timestamp DESC")
    fun observeForWallet(walletId: String): Flow<List<TransactionEntity>>

    @Query("SELECT balance_after_minor FROM transactions WHERE wallet_id = :walletId ORDER BY timestamp ASC")
    fun observeBalanceHistoryMinor(walletId: String): Flow<List<Long>>

    @Query("SELECT * FROM transactions WHERE wallet_id = :walletId ORDER BY atc ASC")
    suspend fun getAllForWalletOrderedByAtc(walletId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE nonce = :nonce LIMIT 1")
    suspend fun findByNonce(nonce: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE nonce = :nonce LIMIT 1")
    fun findByNonceBlocking(nonce: String): TransactionEntity?

    @Query("""
        SELECT COALESCE(SUM(amount_minor), 0) FROM transactions
        WHERE wallet_id = :walletId AND type = 'DEBIT' AND status = 'APPROVED'
        AND timestamp >= :sinceEpochMillis
    """)
    suspend fun sumDebitsSince(walletId: String, sinceEpochMillis: Long): Long

    @Query("""
        SELECT COALESCE(SUM(amount_minor), 0) FROM transactions
        WHERE wallet_id = :walletId AND type = 'DEBIT' AND status = 'APPROVED'
        AND timestamp >= :sinceEpochMillis
    """)
    fun sumDebitsSinceBlocking(walletId: String, sinceEpochMillis: Long): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun insertBlocking(transaction: TransactionEntity)
}
