package com.nfcpay.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.nfcpay.app.data.local.db.entities.WalletEntity
import kotlinx.coroutines.flow.Flow

// ─────────────────────────────────────────────────────────────────────────────
// WalletDao
//
// Two access styles are intentional:
//  - suspend fun / Flow  → used by the ViewModel (main-safe, coroutine context)
//  - plain blocking fun  → used by NfcPayService.processCommandApdu(), which is
//    a framework callback that cannot suspend. It already runs on a Binder
//    thread (never the main thread), so a direct blocking Room call there is
//    safe and is the documented pattern for HCE services that need local I/O.
// ─────────────────────────────────────────────────────────────────────────────

@Dao
interface WalletDao {

    @Query("SELECT * FROM wallets ORDER BY created_at ASC")
    fun observeAll(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets ORDER BY created_at ASC")
    suspend fun getAll(): List<WalletEntity>

    @Query("SELECT * FROM wallets WHERE id = :walletId LIMIT 1")
    suspend fun getById(walletId: String): WalletEntity?

    @Query("SELECT * FROM wallets WHERE id = :walletId LIMIT 1")
    fun getByIdBlocking(walletId: String): WalletEntity?

    @Query("SELECT * FROM wallets WHERE is_primary_for_nfc = 1 LIMIT 1")
    fun getPrimaryForNfcBlocking(): WalletEntity?

    @Query("SELECT COUNT(*) FROM wallets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(wallet: WalletEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(wallets: List<WalletEntity>)

    @Update
    suspend fun update(wallet: WalletEntity)

    @Update
    fun updateBlocking(wallet: WalletEntity)
}
