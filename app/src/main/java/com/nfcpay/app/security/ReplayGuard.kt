package com.nfcpay.app.security

import android.util.Log
import java.security.SecureRandom

// ─────────────────────────────────────────────────────────────────────────────
// ReplayGuard – defends the NFC HCE channel against replay attacks.
//
// Two independent layers, both required to pass:
//  1. Freshness  – a GET_CHALLENGE nonce is only valid for a short window
//                  after issuance (CHALLENGE_TTL_MS). An old captured APDU
//                  exchange replayed later is rejected on age alone.
//  2. Single-use – once a challenge is consumed by a successful DEBIT, it is
//                  cleared immediately, so the exact same challenge cannot
//                  authorise a second debit even within the freshness window.
//
// A persisted third layer lives in TransactionEntity.nonce, which is
// UNIQUE-indexed in Room: even if both checks here were somehow bypassed,
// the database itself refuses to insert a transaction with a nonce that was
// ever committed before.
// ─────────────────────────────────────────────────────────────────────────────

object ReplayGuard {

    private const val TAG = "ReplayGuard"
    private const val CHALLENGE_TTL_MS = 30_000L // 30 seconds

    private val secureRandom = SecureRandom()

    @Volatile private var activeChallengeHex: String? = null
    @Volatile private var activeChallengeIssuedAt: Long = 0L

    /** Issues a fresh 8-byte challenge and remembers it as the only currently-valid one. */
    fun issueChallenge(): ByteArray {
        val bytes = ByteArray(8)
        secureRandom.nextBytes(bytes)
        activeChallengeHex = bytes.toHex()
        activeChallengeIssuedAt = System.currentTimeMillis()
        Log.d(TAG, "Challenge issued: $activeChallengeHex")
        return bytes
    }

    /**
     * Returns the currently active challenge's hex string, or null if none has
     * been issued (or it was already consumed). Does not consume or validate
     * freshness — callers should still check [isValid] before trusting it.
     */
    fun currentChallengeHexOrNull(): String? = activeChallengeHex

    /**
     * Validates that [challengeHex] is the currently active, unexpired challenge.
     * Does NOT consume it — call [consumeActiveChallenge] only after the debit
     * that uses it has actually succeeded, so a failed debit can still retry.
     */
    fun isValid(challengeHex: String): Boolean {
        val active = activeChallengeHex ?: return false
        if (active != challengeHex) {
            Log.w(TAG, "Challenge mismatch — possible replay attempt")
            return false
        }
        val age = System.currentTimeMillis() - activeChallengeIssuedAt
        if (age > CHALLENGE_TTL_MS) {
            Log.w(TAG, "Challenge expired (age=${age}ms) — rejecting as stale")
            return false
        }
        return true
    }

    /** Marks the active challenge as spent. A second DEBIT attempt with it will fail [isValid]. */
    fun consumeActiveChallenge() {
        Log.d(TAG, "Challenge consumed: $activeChallengeHex")
        activeChallengeHex = null
        activeChallengeIssuedAt = 0L
    }

    /** Generates a fresh random nonce string for use as a transaction's unique identifier. */
    fun generateTransactionNonce(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
