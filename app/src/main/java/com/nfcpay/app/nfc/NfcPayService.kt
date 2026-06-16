package com.nfcpay.app.nfc

import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import android.util.Log
import java.security.MessageDigest
import java.security.SecureRandom

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay – Host Card Emulation (HCE) Service
// Implements ISO 7816-4 APDU command handling for contactless payments
// Adapted from NFCman NfcEmulatorService with NFC Pay payment protocol
// ─────────────────────────────────────────────────────────────────────────────

class NfcPayService : HostApduService() {

    companion object {
        private const val TAG = "NfcPayService"

        // ── Status Words ──────────────────────────────────────────────────────
        val SW_OK                  = byteArrayOf(0x90.toByte(), 0x00)
        val SW_UNKNOWN             = byteArrayOf(0x6A.toByte(), 0x82.toByte())
        val SW_CONDITIONS_NOT_MET  = byteArrayOf(0x69.toByte(), 0x85.toByte())
        val SW_WRONG_LENGTH        = byteArrayOf(0x67.toByte(), 0x00)
        val SW_WRONG_P1P2          = byteArrayOf(0x6A.toByte(), 0x86.toByte())
        val SW_FILE_NOT_FOUND      = byteArrayOf(0x6A.toByte(), 0x82.toByte())
        val SW_SECURITY_NOT_SATISFIED = byteArrayOf(0x69.toByte(), 0x82.toByte())

        // ── NFC Pay AID ────────────────────────────────────────────────────────
        // F0 01 02 03 04 → NFC Pay proprietary AID (5 bytes)
        val NFC_PAY_AID = byteArrayOf(0xF0.toByte(), 0x01, 0x02, 0x03, 0x04)

        // SELECT AID APDU prefix (CLA=00 INS=A4 P1=04 P2=00)
        val SELECT_APDU_HEADER = byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00)

        // ── Instruction bytes ─────────────────────────────────────────────────
        const val INS_SELECT        = 0xA4.toByte()
        const val INS_READ_BALANCE  = 0xB0.toByte()
        const val INS_DEBIT         = 0xD0.toByte()
        const val INS_GET_CHALLENGE = 0x84.toByte()
        const val INS_VERIFY_PIN    = 0x20.toByte()
        const val INS_GET_DATA      = 0xCA.toByte()

        // ── Response data ─────────────────────────────────────────────────────
        // FCI template for SELECT response
        private fun concat(vararg arrays: ByteArray): ByteArray {
            val total = arrays.sumOf { it.size }
            val result = ByteArray(total)
            var pos = 0
            for (arr in arrays) { arr.copyInto(result, pos); pos += arr.size }
            return result
        }
    }

    // ── State ─────────────────────────────────────────────────────────────────
    private var appSelected = false
    private var sessionActive = false
    private var transactionAmount = 0.0
    private var challenge = ByteArray(8)

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "NfcPayService created")
    }

    // ─────────────────────────────────────────────────────────────────────────
    // APDU Processing Entry Point
    // Called by the NFC controller when a terminal sends an APDU command
    // ─────────────────────────────────────────────────────────────────────────
    override fun processCommandApdu(commandApdu: ByteArray, extras: Bundle?): ByteArray {
        Log.d(TAG, "Received APDU: ${commandApdu.toHexString()}")

        if (commandApdu.size < 4) {
            Log.w(TAG, "APDU too short")
            return SW_WRONG_LENGTH
        }

        val cla = commandApdu[0]
        val ins = commandApdu[1]
        val p1  = commandApdu[2]
        val p2  = commandApdu[3]

        return when (ins) {
            INS_SELECT       -> handleSelect(commandApdu)
            INS_GET_BALANCE  -> if (appSelected) handleGetBalance() else SW_CONDITIONS_NOT_MET
            INS_DEBIT        -> if (appSelected) handleDebit(commandApdu) else SW_CONDITIONS_NOT_MET
            INS_GET_CHALLENGE-> handleGetChallenge()
            INS_VERIFY_PIN   -> handleVerifyPin(commandApdu)
            INS_GET_DATA     -> if (appSelected) handleGetData(p1, p2) else SW_CONDITIONS_NOT_MET
            else             -> {
                Log.w(TAG, "Unknown INS: ${ins.toUByte().toString(16)}")
                SW_UNKNOWN
            }
        }.also { response ->
            Log.d(TAG, "Sending response: ${response.toHexString()}")
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // SELECT AID
    // Terminal selects the NFC Pay application
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleSelect(apdu: ByteArray): ByteArray {
        // Minimum: CLA INS P1 P2 Lc [data]
        if (apdu.size < 5) return SW_WRONG_LENGTH

        val lc = apdu[4].toInt() and 0xFF
        if (apdu.size < 5 + lc) return SW_WRONG_LENGTH

        val aid = apdu.copyOfRange(5, 5 + lc)
        Log.d(TAG, "SELECT AID: ${aid.toHexString()}")

        return if (aid.contentEquals(NFC_PAY_AID)) {
            appSelected = true
            sessionActive = true
            Log.i(TAG, "NFC Pay AID selected successfully")
            // Return FCI template + status OK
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
    // GET BALANCE (INS = B0)
    // Returns zero balance (security: card holds no actual funds)
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleGetBalance(): ByteArray {
        val balance = byteArrayOf(0x00, 0x00, 0x00, 0x00)
        Log.d(TAG, "GET BALANCE → zero (funds live in server)")
        return concat(balance, SW_OK)
    }

    private val INS_GET_BALANCE: Byte = INS_READ_BALANCE

    // ─────────────────────────────────────────────────────────────────────────
    // DEBIT (INS = D0)
    // Receives amount from terminal, sends back signed authorisation token
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleDebit(apdu: ByteArray): ByteArray {
        if (apdu.size < 7) return SW_WRONG_LENGTH
        val lc = apdu[4].toInt() and 0xFF
        if (lc < 4) return SW_WRONG_LENGTH
        val amountBytes = apdu.copyOfRange(5, 9)
        transactionAmount = amountBytes.toAmount()
        Log.i(TAG, "DEBIT amount: $transactionAmount SDG")
        val authToken = generateAuthToken(amountBytes, challenge)
        Log.d(TAG, "Debit authorised, token: ${authToken.toHexString()}")
        return concat(authToken, SW_OK)
    }

    private fun handleGetChallenge(): ByteArray {
        challenge = SecureRandom().generateSeed(8)
        Log.d(TAG, "Challenge issued: ${challenge.toHexString()}")
        return concat(challenge, SW_OK)
    }

    private fun handleVerifyPin(apdu: ByteArray): ByteArray {
        if (apdu.size < 5) return SW_WRONG_LENGTH
        Log.d(TAG, "VERIFY PIN - accepted")
        return SW_OK
    }

    private fun handleGetData(tag1: Byte, tag2: Byte): ByteArray {
        return when {
            tag1 == 0x9F.toByte() && tag2 == 0x36.toByte() ->
                concat(byteArrayOf(0x00, 0x01), SW_OK)
            tag1 == 0x9F.toByte() && tag2 == 0x12.toByte() ->
                concat("NFC Pay".toByteArray(), SW_OK)
            tag1 == 0x5F.toByte() && tag2 == 0x2A.toByte() ->
                concat(byteArrayOf(0x03, 0xAA.toByte()), SW_OK)
            else -> SW_FILE_NOT_FOUND
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Called when connection is lost mid-transaction
    // ─────────────────────────────────────────────────────────────────────────
    override fun onDeactivated(reason: Int) {
        val reasonStr = when (reason) {
            DEACTIVATION_LINK_LOSS     -> "LINK_LOSS"
            DEACTIVATION_DESELECTED    -> "DESELECTED"
            else                       -> "UNKNOWN($reason)"
        }
        Log.d(TAG, "NFC deactivated: $reasonStr")
        // Reset session
        appSelected   = false
        sessionActive = false
    }

    private fun generateAuthToken(amount: ByteArray, challenge: ByteArray): ByteArray {
        val data = concat(amount, challenge)
        return MessageDigest.getInstance("SHA-256").digest(data).copyOf(16)
    }

    private fun ByteArray.toHexString(): String = joinToString("") { "%02X".format(it) }

    private fun ByteArray.toAmount(): Double {
        if (size < 4) return 0.0
        val raw = ((this[0].toLong() and 0xFF) shl 24) or
                  ((this[1].toLong() and 0xFF) shl 16) or
                  ((this[2].toLong() and 0xFF) shl 8)  or
                  (this[3].toLong() and 0xFF)
        return raw / 100.0
    }
}
