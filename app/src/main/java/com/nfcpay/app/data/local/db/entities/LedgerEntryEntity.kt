package com.nfcpay.app.data.local.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// ─────────────────────────────────────────────────────────────────────────────
// LedgerEntryEntity – append-only, hash-chained ledger rows.
//
// This table is NEVER updated or deleted after insert. Each row's
// `previousEntryHash` is SHA-256 of the prior entry's own hash plus this
// entry's core fields, forming a tamper-evident chain per wallet: if any
// historical row were altered outside the app, every subsequent hash in
// the chain would fail to recompute, and WalletEngine.verifyIntegrity()
// would detect it.
//
// `sequenceNumber` is the per-wallet Application Transaction Counter (ATC).
// `balanceAfterMinor` lets the engine recompute and cross-check the wallet's
// running balance by replaying entries in order — this table, not
// WalletEntity.balanceMinor, is the actual source of truth; the wallet's
// balance column is a cached projection kept in sync atomically on write.
// ─────────────────────────────────────────────────────────────────────────────

@Entity(
    tableName = "ledger_entries",
    indices = [
        Index(value = ["wallet_id", "sequence_number"], unique = true)
    ],
    foreignKeys = [
        ForeignKey(
            entity = WalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["wallet_id"]
        )
    ]
)
data class LedgerEntryEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "wallet_id")
    val walletId: String,

    @ColumnInfo(name = "sequence_number")
    val sequenceNumber: Long,          // monotonic per wallet; this entry's ATC value

    @ColumnInfo(name = "delta_minor")
    val deltaMinor: Long,              // signed: positive = credit, negative = debit

    @ColumnInfo(name = "balance_after_minor")
    val balanceAfterMinor: Long,

    @ColumnInfo(name = "transaction_id")
    val transactionId: String,         // FK reference (by id) to the originating TransactionEntity

    @ColumnInfo(name = "timestamp")
    val timestamp: Long,

    @ColumnInfo(name = "previous_entry_hash")
    val previousEntryHash: String,     // hash of the prior entry in this wallet's chain

    @ColumnInfo(name = "entry_hash")
    val entryHash: String,             // SHA-256(previousEntryHash + this entry's core fields)

    @ColumnInfo(name = "signature")
    val signature: String              // Base64 ECDSA signature over entryHash
)

/** Fixed seed used as `previousEntryHash` for the very first ledger entry of any wallet. */
const val LEDGER_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000"
