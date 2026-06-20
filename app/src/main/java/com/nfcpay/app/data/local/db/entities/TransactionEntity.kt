package com.nfcpay.app.data.local.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// ─────────────────────────────────────────────────────────────────────────────
// TransactionEntity – the rich, human-facing record of a money movement.
//
// Every row is cryptographically signed (`signature`) over its own canonical
// fields using the device's Android Keystore key, and carries the wallet's
// balance immediately after this transaction (`balanceAfterMinor`) as an
// immutable audit snapshot. `nonce` is unique-indexed: the same nonce can
// never be committed twice, which is the core defence against replaying a
// captured NFC APDU exchange.
// ─────────────────────────────────────────────────────────────────────────────

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["wallet_id"]),
        Index(value = ["nonce"], unique = true)
    ],
    foreignKeys = [
        ForeignKey(
            entity = WalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["wallet_id"]
        )
    ]
)
data class TransactionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "wallet_id")
    val walletId: String,

    @ColumnInfo(name = "type")
    val type: String,                  // TransactionType.name (CREDIT, DEBIT)

    @ColumnInfo(name = "channel")
    val channel: String,               // PaymentChannel.name

    @ColumnInfo(name = "amount_minor")
    val amountMinor: Long,

    @ColumnInfo(name = "fee_minor")
    val feeMinor: Long,

    @ColumnInfo(name = "currency")
    val currency: String,

    @ColumnInfo(name = "counterparty_name")
    val counterPartyName: String,

    @ColumnInfo(name = "counterparty_id")
    val counterPartyId: String,

    @ColumnInfo(name = "status")
    val status: String,                // TransactionStatus.name

    @ColumnInfo(name = "timestamp")
    val timestamp: Long,

    @ColumnInfo(name = "reference")
    val reference: String,

    @ColumnInfo(name = "note")
    val note: String,

    @ColumnInfo(name = "atc")
    val atc: Long,                     // Application Transaction Counter at time of write

    @ColumnInfo(name = "nonce")
    val nonce: String,                 // single-use value; UNIQUE — blocks literal replay

    @ColumnInfo(name = "balance_after_minor")
    val balanceAfterMinor: Long,       // wallet balance immediately after this transaction

    @ColumnInfo(name = "signature")
    val signature: String              // Base64 ECDSA signature over the canonical payload
)
