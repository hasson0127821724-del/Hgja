package com.nfcpay.app.data.local.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

// ─────────────────────────────────────────────────────────────────────────────
// WalletEntity – the persisted source of truth for a wallet's spendable balance.
//
// `balanceMinor` is always kept in sync with the SUM of LedgerEntryEntity.delta
// for this wallet — never mutated except inside WalletEngine's atomic
// @Transaction methods, alongside a matching ledger row. See LedgerEntryEntity.
// ─────────────────────────────────────────────────────────────────────────────

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "type")
    val type: String,                  // WalletType.name (PERSONAL, MERCHANT, SAVINGS, ESCROW)

    @ColumnInfo(name = "balance_minor")
    val balanceMinor: Long,            // current balance in minor units (cents)

    @ColumnInfo(name = "currency")
    val currency: String,

    @ColumnInfo(name = "status")
    val status: String,                // WalletStatus.name

    @ColumnInfo(name = "daily_limit_minor")
    val dailyLimitMinor: Long,

    @ColumnInfo(name = "daily_spent_minor")
    val dailySpentMinor: Long,

    @ColumnInfo(name = "daily_spent_reset_epoch_day")
    val dailySpentResetEpochDay: Long, // epoch day on which dailySpentMinor was last reset to 0

    @ColumnInfo(name = "next_atc")
    val nextAtc: Long,                 // next Application Transaction Counter to assign

    @ColumnInfo(name = "is_primary_for_nfc")
    val isPrimaryForNfc: Boolean,      // which wallet NFC tap-to-pay debits by default

    @ColumnInfo(name = "created_at")
    val createdAt: Long
)
