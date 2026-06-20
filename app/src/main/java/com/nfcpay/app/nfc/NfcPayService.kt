package com.nfcpay.app.nfc

import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import android.util.Base64
import android.util.Log
import com.nfcpay.app.NfcPayApplication
import com.nfcpay.app.security.PinManager
import com.nfcpay.app.security.ReplayGuard
import com.nfcpay.app.wallet.FailureReason
import com.nfcpay.app.wallet.WalletOpResult
import com.nfcpay.app.wallet.toMajorUnits

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay – Host Card Emulation (HCE) Service
//
// This service does real work, not a placeholder: a successful DEBIT here
// calls straight into WalletEngine, which atomically checks the wallet's
// actual persisted balance and daily limit, appends a hash-chained ledger
// entry, writes a signed TransactionEntity row, and returns the real ECDSA
// signature (from the Android Keystore key) as the APDU's authorisation
// token. Because the result is written through Room, it shows up in the
// UI (Home/Transactions screens) immediately via the Flow they observe —
// no separate callback wiring needed between this Service and any Activity.
// ─────────────────────────────────────────────────────────────────────────────

class NfcPayService : HostApduService() {

    companion object {
        private const val TAG = "NfcPayService"

        // ── Status Words (ISO 7816-4 standard codes) ────────────────────────────
        val SW_OK                     = byteArrayOf(0x90.toByte(), 0x00)
        val SW_UNKNOWN                = byteArrayOf(0x6A.toByte(), 0x82.toByte())
        val SW_CONDITIONS_NOT_MET     = byteArrayOf(0x69.toByte(), 0x85.toByte())
        val SW_WRONG_LENGTH           = byteArrayOf(0x67.toByte(), 0x00)
        val SW_WRONG_P1P2             = byteArrayOf(0x6A.toByte(), 0x86.toByte())
        val SW_FILE_NOT_FOUND         = byteArrayOf(0x6A.toByte(), 0x82.toByte())
        val SW_SECURITY_NOT_SATISFIED = byteArrayOf(0x69.toByte(), 0x82.toByte())
        val SW_AUTH_METHOD_BLOCKED    = byteArrayOf(0x69.toByte(), 0x83.toByte())

        // ── Status Words (NFC Pay proprietary, 6Fxx vendor-defined range) ───────
        val SW_INSUFFICIENT_FUNDS   = byteArrayOf(0x6F.toByte(), 0x01)
        val SW_DAILY_LIMIT_EXCEEDED = byteArrayOf(0x6F.toByte(), 0x02)
        val SW_DUPLICATE_NONCE      = byteArrayOf(0x6F.toByte(), 0x03)
        val SW_CHALLENGE_EXPIRED    = byteArrayOf(0x6F.toByte(), 0x04)
        val SW_PIN_REQUIRED         = byteArrayOf(0x6F.toByte(), 0x05)

        // ── NFC Pay AID: F0 01 02 03 04 (proprietary, 5 bytes) ──────────────────
        val NFC_PAY_AID = byteArrayOf(0xF0.toByte(), 0x01, 0x02, 0x03, 0x04)

        // ── Instruction bytes ─────────────────────────────────────────────────
        const val INS_SELECT        = 0xA4.toByte()
        const val INS_READ_BALANCE  = 0xB0.toByte()
        const val INS_DEBIT         = 0xD0.toByte()
        const val INS_GET_CHALLENGE = 0x84.toByte()
        const val INS_VERIFY_PIN    = 0x20.toByte()
        const val INS_GET_DATA      = 0xCA.toByte()

        /** Transactions at or above this amount require a prior successful VERIFY PIN. */
        const val PIN_REQUIRED_THRESHOLD_MINOR = 5_000L // 50.00 in major units

        private fun concat(vararg arrays: ByteArray): ByteArray {
            val total = arrays.sumOf { it.size }
            val result = ByteArray(total)
            var pos = 0
            for (arr in arrays) { arr.copyInto(result, pos); pos += arr.size }
            return result
        }
    }

    // ── Session state (reset on SELECT and on deactivation) ────────────────────
    private var appSelected = false
    private var transactionAmount = 0.0 // last debited amount, for logging only
    private var pinVerifiedThisSession = false

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "NfcPayService created")
    }

    // ─────────────────────────────────────────────────────────────────────────
    // APDU Processing Entry Point.
    //
    // Runs on a Binder thread supplied by the system — NOT the main thread —
    // which is what makes the blocking Room calls inside handleDebit() safe.
    // ─────────────────────────────────────────────────────────────────────────
    override fun processCommandApdu(commandApdu: ByteArray, extras: Bundle?): ByteArray {
        Log.d(TAG, "Received APDU: ${commandApdu.toHexString()}")

        if (commandApdu.size < 4) {
            Log.w(TAG, "APDU too short")
            return SW_WRONG_LENGTH
        }

        val ins = commandApdu[1]
        val p1  = commandApdu[2]
        val p2  = commandApdu[3]

        return when (ins) {
            INS_SELECT        -> handleSelect(commandApdu)
            INS_GET_CHALLENGE -> if (appSelected) handleGetChallenge() else SW_CONDITIONS_NOT_MET
            INS_VERIFY_PIN    -> if (appSelected) handleVerifyPin(commandApdu) else SW_CONDITIONS_NOT_MET
            INS_READ_BALANCE  -> if (appSelected) handleGetBalance() else SW_CONDITIONS_NOT_MET
            INS_DEBIT         -> if (appSelected) handleDebit(commandApdu) else SW_CONDITIONS_NOT_MET
            INS_GET_DATA      -> if (appSelected) handleGetData(p1, p2) else SW_CONDITIONS_NOT_MET
            else -> {
                Log.w(TAG, "Unknown INS: ${ins.toUByte().toString(16)}")
                SW_UNKNOWN
            }
        }.also { response ->
            Log.d(TAG, "Sending response: ${response.toHexString()}")
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // SELECT AID
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleSelect(apdu: ByteArray): ByteArray {
        if (apdu.size < 5) return SW_WRONG_LENGTH

        val lc = apdu[4].toInt() and 0xFF
        if (apdu.size < 5 + lc) return SW_WRONG_LENGTH

        val aid = apdu.copyOfRange(5, 5 + lc)
        Log.d(TAG, "SELECT AID: ${aid.toHexString()}")

        // A new SELECT starts a fresh session: any PIN verification from a
        // previous session must not carry over to this one.
        pinVerifiedThisSession = false

        return if (aid.contentEquals(NFC_PAY_AID)) {
            appSelected = true
            Log.i(TAG, "NFC Pay AID selected successfully")
            buildSelectResponse()
        } else {
            Log.w(TAG, "Unknown AID: ${aid.toHexString()}")
            appSelected = false
            SW_FILE_NOT_FOUND
        }
    }

    private fun buildSelectResponse(): ByteArray {
        val appLabel = "NFC PAY".toByteArray(Charsets.US_ASCII)
        return concat(
            byteArrayOf(
                0x6F,
                (NFC_PAY_AID.size + appLabel.size + 4).toByte(),
                0x84.toByte(),
                NFC_PAY_AID.size.toByte()
            ),
            NFC_PAY_AID,
            byteArrayOf(0x50, appLabel.size.toByte()),
            appLabel,
            SW_OK
        )
    }

    // ─────────────────────────────────────────────────────────────────────────
    // GET CHALLENGE (INS = 84)
    // Issues a fresh single-use, time-limited nonce via ReplayGuard. This
    // same nonce becomes the persisted transaction's unique `nonce` column
    // if a DEBIT follows, so the exact same challenge can never authorise
    // two debits — not even across an app restart.
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleGetChallenge(): ByteArray {
        val bytes = ReplayGuard.issueChallenge()
        return concat(bytes, SW_OK)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // VERIFY PIN (INS = 20)
    // PIN digits are sent as raw ASCII bytes in the data field (e.g. "1234").
    // Backed by PinManager: salted PBKDF2 hash, EncryptedSharedPreferences,
    // with attempt-count lockout against brute-force guessing.
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleVerifyPin(apdu: ByteArray): ByteArray {
        if (apdu.size < 5) return SW_WRONG_LENGTH
        val lc = apdu[4].toInt() and 0xFF
        if (lc == 0 || apdu.size < 5 + lc) return SW_WRONG_LENGTH

        val pin = String(apdu.copyOfRange(5, 5 + lc), Charsets.US_ASCII)
        val pinManager = NfcPayApplication.instance.pinManager

        if (!pinManager.hasPinSet()) {
            // No PIN configured yet — nothing to verify against. Treat as
            // satisfied so the user isn't locked out of a feature they
            // never opted into; the PIN-required gate in handleDebit()
            // checks hasPinSet() before demanding this step at all.
            pinVerifiedThisSession = true
            return SW_OK
        }

        return when (val result = pinManager.verifyPin(pin)) {
            is PinManager.VerifyResult.Success -> {
                pinVerifiedThisSession = true
                Log.i(TAG, "PIN verified")
                SW_OK
            }
            is PinManager.VerifyResult.WrongPin -> {
                Log.w(TAG, "Wrong PIN, ${result.remainingAttempts} attempts remaining")
                SW_SECURITY_NOT_SATISFIED
            }
            is PinManager.VerifyResult.LockedOut -> {
                Log.w(TAG, "PIN verification locked out for ${result.retryAfterMs}ms")
                SW_AUTH_METHOD_BLOCKED
            }
            is PinManager.VerifyResult.NoPinSet -> {
                pinVerifiedThisSession = true
                SW_OK
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // GET BALANCE (INS = B0)
    // Always returns zero. The real balance lives in the local ledger and is
    // never exposed to an unauthenticated tap — the same privacy posture a
    // real contactless card takes (anyone with a reader should not be able
    // to learn your balance just by tapping).
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleGetBalance(): ByteArray {
        Log.d(TAG, "GET BALANCE → zero (real balance is never exposed to an unauthenticated reader)")
        return concat(byteArrayOf(0x00, 0x00, 0x00, 0x00), SW_OK)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // DEBIT (INS = D0) — the real local payment.
    //
    // 1. Requires a fresh, unconsumed challenge (replay defence layers 1+2).
    // 2. Requires VERIFY PIN first if the amount is at/above the threshold.
    // 3. Calls WalletEngine.debitBlocking() — atomic balance + limit check,
    //    hash-chained ledger append, signed TransactionEntity write.
    // 4. On success, consumes the challenge (replay defence layer 2) and
    //    returns the transaction's real ECDSA signature as the auth token.
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleDebit(apdu: ByteArray): ByteArray {
        if (apdu.size < 9) return SW_WRONG_LENGTH
        val lc = apdu[4].toInt() and 0xFF
        if (lc < 4 || apdu.size < 5 + lc) return SW_WRONG_LENGTH

        val activeChallenge = ReplayGuard.currentChallengeHexOrNull()
            ?: return SW_CHALLENGE_EXPIRED
        if (!ReplayGuard.isValid(activeChallenge)) return SW_CHALLENGE_EXPIRED

        val amountMinor = apdu.copyOfRange(5, 9).toAmountMinor()
        if (amountMinor <= 0L) return SW_WRONG_LENGTH
        transactionAmount = amountMinor.toMajorUnits()

        val pinManager = NfcPayApplication.instance.pinManager
        if (amountMinor >= PIN_REQUIRED_THRESHOLD_MINOR &&
            pinManager.hasPinSet() &&
            !pinVerifiedThisSession
        ) {
            Log.w(TAG, "DEBIT of $transactionAmount requires PIN — not yet verified this session")
            return SW_PIN_REQUIRED
        }

        val app = NfcPayApplication.instance
        val wallet = app.database.walletDao().getPrimaryForNfcBlocking()
        if (wallet == null) {
            Log.e(TAG, "No primary NFC wallet configured")
            return SW_CONDITIONS_NOT_MET
        }

        Log.i(TAG, "DEBIT amount: $transactionAmount ${wallet.currency}")

        val result = app.walletEngine.debitBlocking(
            walletId = wallet.id,
            amountMinor = amountMinor,
            channel = "HCE",
            counterPartyId = "TERMINAL",
            counterPartyName = "NFC Terminal",
            nonce = activeChallenge
        )

        return when (result) {
            is WalletOpResult.Success -> {
                ReplayGuard.consumeActiveChallenge()
                Log.i(TAG, "DEBIT approved, new balance ${result.newBalanceMinor.toMajorUnits()}")
                val signatureBytes = Base64.decode(result.transaction.signature, Base64.NO_WRAP)
                concat(signatureBytes, SW_OK)
            }
            is WalletOpResult.Failure -> {
                Log.w(TAG, "DEBIT rejected: ${result.reason} — ${result.message}")
                when (result.reason) {
                    FailureReason.INSUFFICIENT_FUNDS   -> SW_INSUFFICIENT_FUNDS
                    FailureReason.DAILY_LIMIT_EXCEEDED  -> SW_DAILY_LIMIT_EXCEEDED
                    FailureReason.DUPLICATE_NONCE       -> SW_DUPLICATE_NONCE
                    FailureReason.WALLET_FROZEN         -> SW_CONDITIONS_NOT_MET
                    FailureReason.WALLET_NOT_FOUND       -> SW_CONDITIONS_NOT_MET
                    FailureReason.INVALID_AMOUNT        -> SW_WRONG_LENGTH
                    FailureReason.UNKNOWN_ERROR          -> SW_CONDITIONS_NOT_MET
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // GET DATA (INS = CA)
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleGetData(tag1: Byte, tag2: Byte): ByteArray {
        return when {
            tag1 == 0x9F.toByte() && tag2 == 0x36.toByte() ->
                concat(byteArrayOf(0x00, 0x01), SW_OK) // Application Transaction Counter (legacy tag)
            tag1 == 0x9F.toByte() && tag2 == 0x12.toByte() ->
                concat("NFC Pay".toByteArray(), SW_OK) // Application Preferred Name
            tag1 == 0x5F.toByte() && tag2 == 0x2A.toByte() ->
                concat(byteArrayOf(0x03, 0xAA.toByte()), SW_OK) // Currency Code: SDG = 938 = 0x03AA
            else -> SW_FILE_NOT_FOUND
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Called when connection is lost mid-transaction
    // ─────────────────────────────────────────────────────────────────────────
    override fun onDeactivated(reason: Int) {
        val reasonStr = when (reason) {
            DEACTIVATION_LINK_LOSS  -> "LINK_LOSS"
            DEACTIVATION_DESELECTED -> "DESELECTED"
            else                    -> "UNKNOWN($reason)"
        }
        Log.d(TAG, "NFC deactivated: $reasonStr")
        appSelected = false
        pinVerifiedThisSession = false
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────
    private fun ByteArray.toHexString(): String = joinToString("") { "%02X".format(it) }

    /** Interprets a 4-byte big-endian field as the amount directly in minor units (cents). */
    private fun ByteArray.toAmountMinor(): Long {
        if (size < 4) return 0L
        return ((this[0].toLong() and 0xFF) shl 24) or
               ((this[1].toLong() and 0xFF) shl 16) or
               ((this[2].toLong() and 0xFF) shl 8)  or
               (this[3].toLong() and 0xFF)
    }
}
