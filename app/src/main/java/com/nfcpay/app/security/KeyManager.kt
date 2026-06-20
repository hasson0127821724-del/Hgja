package com.nfcpay.app.security

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec

// ─────────────────────────────────────────────────────────────────────────────
// KeyManager – non-exportable EC (secp256r1) key pair in the Android Keystore.
//
// API-level safety: StrongBoxUnavailableException and setIsStrongBoxBacked()
// were both added in API 28. Our minSdk is 26, so they are guarded behind
// explicit Build.VERSION.SDK_INT >= P checks. On API 26/27 the key is still
// hardware-backed via the TEE — just not in a dedicated Secure Element.
// ─────────────────────────────────────────────────────────────────────────────

object KeyManager {

    private const val TAG = "KeyManager"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "nfcpay_signing_key_v1"
    private const val SIGNATURE_ALGORITHM = "SHA256withECDSA"

    private val keyStore: KeyStore by lazy {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    }

    @Synchronized
    fun ensureKeyExists() {
        if (keyStore.containsAlias(KEY_ALIAS)) {
            Log.d(TAG, "Signing key already present")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            generateKeyApi28WithFallback()
        } else {
            generateKey(useStrongBox = false)
        }
    }

    // Separate function purely for readability; the real safety comes from
    // the SDK_INT check at the call site in ensureKeyExists().
    private fun generateKeyApi28WithFallback() {
        try {
            generateKey(useStrongBox = true)
        } catch (e: android.security.keystore.StrongBoxUnavailableException) {
            Log.w(TAG, "StrongBox unavailable — retrying with TEE-backed key")
            generateKey(useStrongBox = false)
        }
    }

    private fun generateKey(useStrongBox: Boolean) {
        val generator = KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEYSTORE
        )
        val specBuilder = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
        )
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setUserAuthenticationRequired(false)

        if (useStrongBox && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            specBuilder.setIsStrongBoxBacked(true)
        }

        generator.initialize(specBuilder.build())
        generator.generateKeyPair()
        Log.i(TAG, "Signing key generated (StrongBox=$useStrongBox)")
    }

    private fun privateKey(): PrivateKey {
        ensureKeyExists()
        val entry = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.PrivateKeyEntry
            ?: error("Signing key entry not found after ensureKeyExists()")
        return entry.privateKey
    }

    private fun publicKey(): PublicKey {
        ensureKeyExists()
        return keyStore.getCertificate(KEY_ALIAS)?.publicKey
            ?: error("Public key not found after ensureKeyExists()")
    }

    fun sign(data: ByteArray): String {
        val sig = Signature.getInstance(SIGNATURE_ALGORITHM).apply {
            initSign(privateKey())
            update(data)
        }
        return Base64.encodeToString(sig.sign(), Base64.NO_WRAP)
    }

    fun verify(data: ByteArray, signatureBase64: String): Boolean {
        return try {
            val sigBytes = Base64.decode(signatureBase64, Base64.NO_WRAP)
            val sig = Signature.getInstance(SIGNATURE_ALGORITHM).apply {
                initVerify(publicKey())
                update(data)
            }
            sig.verify(sigBytes)
        } catch (e: Exception) {
            Log.e(TAG, "Signature verification error: ${e.message}")
            false
        }
    }

    fun canonicalTransactionPayload(
        walletId: String, atc: Long, type: String, channel: String,
        amountMinor: Long, counterPartyId: String, nonce: String, timestamp: Long
    ): ByteArray = listOf(
        walletId, atc, type, channel, amountMinor, counterPartyId, nonce, timestamp
    ).joinToString("|").toByteArray(Charsets.UTF_8)

    fun canonicalLedgerPayload(entryHash: String): ByteArray =
        entryHash.toByteArray(Charsets.UTF_8)
}
