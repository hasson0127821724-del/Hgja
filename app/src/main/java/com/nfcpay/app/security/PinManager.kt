package com.nfcpay.app.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

// ─────────────────────────────────────────────────────────────────────────────
// PinManager – PIN-gated authorisation for higher-value transactions.
//
// The PIN itself is never stored. Only a salted PBKDF2 hash is, inside
// EncryptedSharedPreferences (itself backed by a Keystore-protected master
// key). Verification is rate-limited: MAX_ATTEMPTS consecutive failures
// locks PIN verification out for LOCKOUT_MS, which is real protection
// against a brute-force guessing loop sent over the NFC channel.
// ─────────────────────────────────────────────────────────────────────────────

class PinManager(context: Context) {

    companion object {
        private const val TAG = "PinManager"
        private const val PREFS_NAME = "nfcpay_secure_prefs"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_FAILED_ATTEMPTS = "pin_failed_attempts"
        private const val KEY_LOCKOUT_UNTIL = "pin_lockout_until"

        private const val PBKDF2_ITERATIONS = 120_000
        private const val KEY_LENGTH_BITS = 256
        const val MAX_ATTEMPTS = 3
        const val LOCKOUT_MS = 30_000L
    }

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun hasPinSet(): Boolean = prefs.contains(KEY_PIN_HASH)

    fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .putString(KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()
        Log.i(TAG, "PIN set")
    }

    sealed class VerifyResult {
        object Success : VerifyResult()
        object NoPinSet : VerifyResult()
        data class WrongPin(val remainingAttempts: Int) : VerifyResult()
        data class LockedOut(val retryAfterMs: Long) : VerifyResult()
    }

    fun verifyPin(pin: String): VerifyResult {
        val lockoutUntil = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        val now = System.currentTimeMillis()
        if (now < lockoutUntil) {
            return VerifyResult.LockedOut(lockoutUntil - now)
        }
        if (!hasPinSet()) return VerifyResult.NoPinSet

        val storedHash = Base64.decode(prefs.getString(KEY_PIN_HASH, ""), Base64.NO_WRAP)
        val salt = Base64.decode(prefs.getString(KEY_PIN_SALT, ""), Base64.NO_WRAP)
        val candidateHash = hashPin(pin, salt)

        return if (storedHash.contentEquals(candidateHash)) {
            prefs.edit().putInt(KEY_FAILED_ATTEMPTS, 0).apply()
            VerifyResult.Success
        } else {
            val attempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
            if (attempts >= MAX_ATTEMPTS) {
                prefs.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, 0)
                    .putLong(KEY_LOCKOUT_UNTIL, now + LOCKOUT_MS)
                    .apply()
                Log.w(TAG, "PIN locked out after $attempts failed attempts")
                VerifyResult.LockedOut(LOCKOUT_MS)
            } else {
                prefs.edit().putInt(KEY_FAILED_ATTEMPTS, attempts).apply()
                VerifyResult.WrongPin(MAX_ATTEMPTS - attempts)
            }
        }
    }

    private fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }
}
