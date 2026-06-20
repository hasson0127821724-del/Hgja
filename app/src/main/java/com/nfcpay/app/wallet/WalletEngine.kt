package com.nfcpay.app.wallet

import android.util.Log
import androidx.room.withTransaction
import com.nfcpay.app.data.local.db.NfcPayDatabase
import com.nfcpay.app.data.local.db.entities.LEDGER_GENESIS_HASH
import com.nfcpay.app.data.local.db.entities.LedgerEntryEntity
import com.nfcpay.app.data.local.db.entities.TransactionEntity
import com.nfcpay.app.data.local.db.entities.WalletEntity
import com.nfcpay.app.security.KeyManager
import com.nfcpay.app.security.ReplayGuard
import kotlinx.coroutines.runBlocking
import java.security.MessageDigest
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

// ─────────────────────────────────────────────────────────────────────────────
// WalletEngine – the local payment system itself.
//
// Every balance-affecting operation here:
//   1. Runs inside a single Room @Transaction (ACID — never leaves the
//      WalletEntity.balanceMinor and the LedgerEntryEntity history out of sync,
//      even if the process dies mid-write).
//   2. Checks real constraints (sufficient balance, daily limit) BEFORE
//      committing anything.
//   3. Appends an immutable, hash-chained ledger row and writes a signed
//      TransactionEntity row in the same transaction.
//   4. Rejects any nonce that has ever been used before (DB-enforced unique
//      index, not just an in-memory check) — the actual replay defence.
//
// `debit`/`credit` are suspend functions for the ViewModel. `debitBlocking`
// is a synchronous wrapper for NfcPayService.processCommandApdu(), which is
// a non-suspending framework callback that already runs off the main thread.
// ─────────────────────────────────────────────────────────────────────────────

sealed class WalletOpResult {
    data class Success(
        val transaction: TransactionEntity,
        val newBalanceMinor: Long
    ) : WalletOpResult()

    data class Failure(val reason: FailureReason, val message: String) : WalletOpResult()
}

enum class FailureReason {
    INSUFFICIENT_FUNDS,
    DAILY_LIMIT_EXCEEDED,
    WALLET_NOT_FOUND,
    WALLET_FROZEN,
    DUPLICATE_NONCE,
    INVALID_AMOUNT,
    UNKNOWN_ERROR
}

class WalletEngine(private val database: NfcPayDatabase) {

    companion object {
        private const val TAG = "WalletEngine"
    }

    private val walletDao = database.walletDao()
    private val transactionDao = database.transactionDao()
    private val ledgerDao = database.ledgerDao()

    // ─────────────────────────────────────────────────────────────────────
    // DEBIT – money leaves the wallet (send, NFC tap-to-pay, top-up purchase fee, etc.)
    // ─────────────────────────────────────────────────────────────────────

    suspend fun debit(
        walletId: String,
        amountMinor: Long,
        feeMinor: Long = 0L,
        channel: String,
        counterPartyId: String,
        counterPartyName: String,
        note: String = "",
        nonce: String = ReplayGuard.generateTransactionNonce()
    ): WalletOpResult = database.withTransaction {
        applyDebit(walletId, amountMinor, feeMinor, channel, counterPartyId, counterPartyName, note, nonce)
    }

    /** Blocking wrapper for use inside HostApduService.processCommandApdu(). */
    fun debitBlocking(
        walletId: String,
        amountMinor: Long,
        feeMinor: Long = 0L,
        channel: String,
        counterPartyId: String,
        counterPartyName: String,
        note: String = "",
        nonce: String
    ): WalletOpResult = runBlocking {
        debit(walletId, amountMinor, feeMinor, channel, counterPartyId, counterPartyName, note, nonce)
    }

    private suspend fun applyDebit(
        walletId: String,
        amountMinor: Long,
        feeMinor: Long,
        channel: String,
        counterPartyId: String,
        counterPartyName: String,
        note: String,
        nonce: String
    ): WalletOpResult {
        if (amountMinor <= 0L) {
            return WalletOpResult.Failure(FailureReason.INVALID_AMOUNT, "Amount must be positive")
        }

        val wallet = walletDao.getById(walletId)
            ?: return WalletOpResult.Failure(FailureReason.WALLET_NOT_FOUND, "Wallet not found")

        if (wallet.status != "ACTIVE") {
            return WalletOpResult.Failure(FailureReason.WALLET_FROZEN, "Wallet is ${wallet.status.lowercase()}")
        }

        if (transactionDao.findByNonce(nonce) != null) {
            Log.w(TAG, "Rejected duplicate nonce — replay attempt: $nonce")
            return WalletOpResult.Failure(FailureReason.DUPLICATE_NONCE, "This transaction has already been processed")
        }

        val total = amountMinor + feeMinor
        if (total > wallet.balanceMinor) {
            return WalletOpResult.Failure(FailureReason.INSUFFICIENT_FUNDS, "Insufficient funds")
        }

        val resetWallet = rolloverDailyLimitIfNeeded(wallet)
        if (resetWallet.dailySpentMinor + total > resetWallet.dailyLimitMinor) {
            return WalletOpResult.Failure(FailureReason.DAILY_LIMIT_EXCEEDED, "Daily spending limit exceeded")
        }

        val newBalance = resetWallet.balanceMinor - total
        val atc = resetWallet.nextAtc
        val now = System.currentTimeMillis()

        val signature = KeyManager.sign(
            KeyManager.canonicalTransactionPayload(
                walletId = walletId, atc = atc, type = "DEBIT", channel = channel,
                amountMinor = amountMinor, counterPartyId = counterPartyId,
                nonce = nonce, timestamp = now
            )
        )

        val transaction = TransactionEntity(
            id = UUID.randomUUID().toString(),
            walletId = walletId,
            type = "DEBIT",
            channel = channel,
            amountMinor = amountMinor,
            feeMinor = feeMinor,
            currency = resetWallet.currency,
            counterPartyName = counterPartyName,
            counterPartyId = counterPartyId,
            status = "APPROVED",
            timestamp = now,
            reference = "TXN-${atc.toString().padStart(6, '0')}",
            note = note,
            atc = atc,
            nonce = nonce,
            balanceAfterMinor = newBalance,
            signature = signature
        )

        appendLedgerEntry(
            walletId = walletId,
            sequenceNumber = atc,
            deltaMinor = -total,
            balanceAfterMinor = newBalance,
            transactionId = transaction.id,
            timestamp = now
        )

        transactionDao.insert(transaction)
        walletDao.update(
            resetWallet.copy(
                balanceMinor = newBalance,
                dailySpentMinor = resetWallet.dailySpentMinor + total,
                nextAtc = atc + 1
            )
        )

        Log.i(TAG, "DEBIT ${total.toMajorUnitsString()} from $walletId, new balance ${newBalance.toMajorUnitsString()}")
        return WalletOpResult.Success(transaction, newBalance)
    }

    // ─────────────────────────────────────────────────────────────────────
    // CREDIT – money enters the wallet (receive, top-up, refund)
    // ─────────────────────────────────────────────────────────────────────

    suspend fun credit(
        walletId: String,
        amountMinor: Long,
        channel: String,
        counterPartyId: String,
        counterPartyName: String,
        note: String = "",
        nonce: String = ReplayGuard.generateTransactionNonce()
    ): WalletOpResult = database.withTransaction {
        if (amountMinor <= 0L) {
            return@withTransaction WalletOpResult.Failure(FailureReason.INVALID_AMOUNT, "Amount must be positive")
        }

        val wallet = walletDao.getById(walletId)
            ?: return@withTransaction WalletOpResult.Failure(FailureReason.WALLET_NOT_FOUND, "Wallet not found")

        if (transactionDao.findByNonce(nonce) != null) {
            return@withTransaction WalletOpResult.Failure(FailureReason.DUPLICATE_NONCE, "This transaction has already been processed")
        }

        val newBalance = wallet.balanceMinor + amountMinor
        val atc = wallet.nextAtc
        val now = System.currentTimeMillis()

        val signature = KeyManager.sign(
            KeyManager.canonicalTransactionPayload(
                walletId = walletId, atc = atc, type = "CREDIT", channel = channel,
                amountMinor = amountMinor, counterPartyId = counterPartyId,
                nonce = nonce, timestamp = now
            )
        )

        val transaction = TransactionEntity(
            id = UUID.randomUUID().toString(),
            walletId = walletId,
            type = "CREDIT",
            channel = channel,
            amountMinor = amountMinor,
            feeMinor = 0L,
            currency = wallet.currency,
            counterPartyName = counterPartyName,
            counterPartyId = counterPartyId,
            status = "APPROVED",
            timestamp = now,
            reference = "TXN-${atc.toString().padStart(6, '0')}",
            note = note,
            atc = atc,
            nonce = nonce,
            balanceAfterMinor = newBalance,
            signature = signature
        )

        appendLedgerEntry(
            walletId = walletId,
            sequenceNumber = atc,
            deltaMinor = amountMinor,
            balanceAfterMinor = newBalance,
            transactionId = transaction.id,
            timestamp = now
        )

        transactionDao.insert(transaction)
        walletDao.update(wallet.copy(balanceMinor = newBalance, nextAtc = atc + 1))

        Log.i(TAG, "CREDIT ${amountMinor.toMajorUnitsString()} to $walletId, new balance ${newBalance.toMajorUnitsString()}")
        WalletOpResult.Success(transaction, newBalance)
    }

    // ─────────────────────────────────────────────────────────────────────
    // Daily limit rollover
    // ─────────────────────────────────────────────────────────────────────

    private suspend fun rolloverDailyLimitIfNeeded(wallet: WalletEntity): WalletEntity {
        val today = LocalDate.now(ZoneOffset.UTC).toEpochDay()
        if (wallet.dailySpentResetEpochDay == today) return wallet
        val reset = wallet.copy(dailySpentMinor = 0L, dailySpentResetEpochDay = today)
        walletDao.update(reset)
        return reset
    }

    // ─────────────────────────────────────────────────────────────────────
    // Hash-chained ledger append
    // ─────────────────────────────────────────────────────────────────────

    private suspend fun appendLedgerEntry(
        walletId: String,
        sequenceNumber: Long,
        deltaMinor: Long,
        balanceAfterMinor: Long,
        transactionId: String,
        timestamp: Long
    ) {
        val previous = ledgerDao.getLatestForWallet(walletId)
        val previousHash = previous?.entryHash ?: LEDGER_GENESIS_HASH

        val entryHash = sha256Hex(
            "$previousHash|$walletId|$sequenceNumber|$deltaMinor|$balanceAfterMinor|$timestamp"
        )
        val signature = KeyManager.sign(KeyManager.canonicalLedgerPayload(entryHash))

        ledgerDao.insert(
            LedgerEntryEntity(
                id = UUID.randomUUID().toString(),
                walletId = walletId,
                sequenceNumber = sequenceNumber,
                deltaMinor = deltaMinor,
                balanceAfterMinor = balanceAfterMinor,
                transactionId = transactionId,
                timestamp = timestamp,
                previousEntryHash = previousHash,
                entryHash = entryHash,
                signature = signature
            )
        )
    }

    // ─────────────────────────────────────────────────────────────────────
    // Integrity verification – recompute the chain and confirm nothing in
    // ledger history was altered outside this engine, and that the wallet's
    // cached balance matches what the ledger actually sums to.
    // ─────────────────────────────────────────────────────────────────────

    suspend fun verifyIntegrity(walletId: String): LedgerIntegrityReport {
        val entries = ledgerDao.getAllForWallet(walletId)
        val wallet = walletDao.getById(walletId)
            ?: return LedgerIntegrityReport(false, 0, "Wallet not found", 0L, 0L)

        var expectedPreviousHash = LEDGER_GENESIS_HASH
        var runningBalance = 0L

        for (entry in entries) {
            if (entry.previousEntryHash != expectedPreviousHash) {
                return LedgerIntegrityReport(
                    false, entries.size,
                    "Hash chain broken at sequence ${entry.sequenceNumber}",
                    runningBalance, wallet.balanceMinor
                )
            }
            val recomputedHash = sha256Hex(
                "${entry.previousEntryHash}|${entry.walletId}|${entry.sequenceNumber}|${entry.deltaMinor}|${entry.balanceAfterMinor}|${entry.timestamp}"
            )
            if (recomputedHash != entry.entryHash) {
                return LedgerIntegrityReport(
                    false, entries.size,
                    "Entry hash mismatch at sequence ${entry.sequenceNumber} — data was altered",
                    runningBalance, wallet.balanceMinor
                )
            }
            if (!KeyManager.verify(KeyManager.canonicalLedgerPayload(entry.entryHash), entry.signature)) {
                return LedgerIntegrityReport(
                    false, entries.size,
                    "Signature invalid at sequence ${entry.sequenceNumber}",
                    runningBalance, wallet.balanceMinor
                )
            }
            runningBalance += entry.deltaMinor
            expectedPreviousHash = entry.entryHash
        }

        val balancesMatch = runningBalance == wallet.balanceMinor
        return LedgerIntegrityReport(
            isValid = balancesMatch,
            entryCount = entries.size,
            message = if (balancesMatch) "Ledger verified: all signatures and hash chain intact"
                      else "Chain valid but balance mismatch — recomputed=$runningBalance stored=${wallet.balanceMinor}",
            recomputedBalanceMinor = runningBalance,
            storedBalanceMinor = wallet.balanceMinor
        )
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

data class LedgerIntegrityReport(
    val isValid: Boolean,
    val entryCount: Int,
    val message: String,
    val recomputedBalanceMinor: Long,
    val storedBalanceMinor: Long
)
