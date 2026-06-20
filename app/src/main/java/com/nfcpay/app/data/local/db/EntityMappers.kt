package com.nfcpay.app.data.local.db

import com.nfcpay.app.data.local.db.entities.TransactionEntity
import com.nfcpay.app.data.local.db.entities.WalletEntity
import com.nfcpay.app.data.models.PaymentChannel
import com.nfcpay.app.data.models.Transaction
import com.nfcpay.app.data.models.TransactionStatus
import com.nfcpay.app.data.models.TransactionType
import com.nfcpay.app.data.models.Wallet
import com.nfcpay.app.data.models.WalletStatus
import com.nfcpay.app.data.models.WalletType
import com.nfcpay.app.wallet.toMajorUnits

// ─────────────────────────────────────────────────────────────────────────────
// Entity → Domain mappers for the LOCAL Room ledger.
//
// These are deliberately separate from NfcPayRepository's DTO→Domain mappers
// (which map the REMOTE API's WalletDto/TransactionDto). Both produce the
// same UI-facing Wallet/Transaction types, but there is no naming collision:
// Kotlin resolves extension functions by receiver type, and WalletEntity vs
// WalletDto are different types, so both can define toDomain() unambiguously.
// ─────────────────────────────────────────────────────────────────────────────

fun WalletEntity.toDomain(): Wallet = Wallet(
    id = id,
    type = WalletType.valueOf(type),
    balance = balanceMinor.toMajorUnits(),
    currency = currency,
    status = WalletStatus.valueOf(status),
    dailyLimit = dailyLimitMinor.toMajorUnits(),
    dailySpent = dailySpentMinor.toMajorUnits()
)

fun TransactionEntity.toDomain(): Transaction = Transaction(
    id = id,
    type = TransactionType.valueOf(type),
    channel = PaymentChannel.valueOf(channel),
    amount = amountMinor.toMajorUnits(),
    fee = feeMinor.toMajorUnits(),
    currency = currency,
    counterPartyName = counterPartyName,
    counterPartyId = counterPartyId,
    status = TransactionStatus.valueOf(status),
    timestamp = timestamp,
    reference = reference,
    note = note
)
