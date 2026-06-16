package com.nfcpay.app.repository

import android.util.Log
import com.nfcpay.app.data.local.TokenStore
import com.nfcpay.app.data.models.*
import com.nfcpay.app.network.NetworkResult
import com.nfcpay.app.network.api.*
import com.nfcpay.app.network.safeApiCall

// ─────────────────────────────────────────────────────────────────────────────
// NfcPayRepository – single source of truth for all data operations
// Decides whether to fetch from network or return cached data
// ─────────────────────────────────────────────────────────────────────────────

class NfcPayRepository(
    private val apiService: NfcPayApiService,
    private val tokenStore: TokenStore
) {
    companion object {
        private const val TAG = "NfcPayRepository"
    }

    // ── Auth ──────────────────────────────────────────────────────────────────

    suspend fun login(email: String, password: String, deviceId: String): NetworkResult<LoginResponse> {
        Log.d(TAG, "login() called for: $email")
        val result = safeApiCall {
            apiService.login(LoginRequest(email, password, deviceId))
        }
        if (result is NetworkResult.Success) {
            val data = result.data
            tokenStore.saveTokens(
                accessToken  = data.accessToken,
                refreshToken = data.refreshToken,
                expiresIn    = data.expiresIn,
                userId       = data.user.id
            )
            Log.i(TAG, "Login successful for user: ${data.user.id}")
        }
        return result
    }

    suspend fun logout() {
        safeApiCall { apiService.logout() }
        tokenStore.clearTokens()
        Log.i(TAG, "Logged out and tokens cleared")
    }

    suspend fun isLoggedIn(): Boolean = tokenStore.isLoggedIn()

    // ── User ──────────────────────────────────────────────────────────────────

    suspend fun getProfile(): NetworkResult<UserDto> {
        Log.d(TAG, "getProfile()")
        return safeApiCall { apiService.getProfile() }
    }

    // ── Wallets ───────────────────────────────────────────────────────────────

    suspend fun getWallets(): NetworkResult<List<WalletDto>> {
        Log.d(TAG, "getWallets()")
        return safeApiCall { apiService.getWallets() }
    }

    suspend fun getBalanceHistory(walletId: String, days: Int = 7): NetworkResult<List<BalanceHistoryDto>> {
        Log.d(TAG, "getBalanceHistory(walletId=$walletId, days=$days)")
        return safeApiCall { apiService.getBalanceHistory(walletId, days) }
    }

    // ── Recipients ────────────────────────────────────────────────────────────

    suspend fun lookupRecipient(paymentId: String): NetworkResult<RecipientDto> {
        Log.d(TAG, "lookupRecipient(paymentId=$paymentId)")
        return safeApiCall { apiService.lookupRecipient(RecipientLookupRequest(paymentId)) }
    }

    // ── Send Money ────────────────────────────────────────────────────────────

    suspend fun sendMoney(
        recipientPaymentId: String,
        amount: Double,
        currency: String,
        sourceWalletId: String,
        note: String = ""
    ): NetworkResult<SendMoneyResponse> {
        Log.i(TAG, "sendMoney(recipient=$recipientPaymentId, amount=$amount $currency)")
        return safeApiCall {
            apiService.sendMoney(
                SendMoneyRequest(
                    recipientPaymentId = recipientPaymentId,
                    amount             = amount,
                    currency           = currency,
                    note               = note,
                    sourceWalletId     = sourceWalletId
                )
            )
        }
    }

    // ── NFC Payments ──────────────────────────────────────────────────────────

    suspend fun submitNfcPayment(
        amount: Double,
        currency: String,
        terminalId: String,
        authToken: String,
        walletId: String
    ): NetworkResult<NfcPaymentResponse> {
        Log.i(TAG, "submitNfcPayment(amount=$amount, terminal=$terminalId)")
        return safeApiCall {
            apiService.submitNfcPayment(
                NfcPaymentRequest(
                    amount     = amount,
                    currency   = currency,
                    terminalId = terminalId,
                    authToken  = authToken,
                    walletId   = walletId
                )
            )
        }
    }

    // ── QR Codes ──────────────────────────────────────────────────────────────

    suspend fun generateQrCode(
        walletId: String,
        amount: Double? = null,
        ttlSeconds: Int = 60
    ): NetworkResult<QrCodeDto> {
        Log.d(TAG, "generateQrCode(walletId=$walletId, amount=$amount)")
        return safeApiCall {
            apiService.generateQrCode(
                GenerateQrRequest(walletId = walletId, amount = amount, ttlSeconds = ttlSeconds)
            )
        }
    }

    // ── Transactions ──────────────────────────────────────────────────────────

    suspend fun getTransactions(
        page: Int = 1,
        pageSize: Int = 20,
        type: String? = null,
        channel: String? = null,
        status: String? = null
    ): NetworkResult<TransactionListResponse> {
        Log.d(TAG, "getTransactions(page=$page, type=$type, channel=$channel)")
        return safeApiCall {
            apiService.getTransactions(page, pageSize, type, channel, status)
        }
    }

    // ── DTO → Domain model mappers ────────────────────────────────────────────

    fun UserDto.toDomain() = User(
        id           = id,
        fullName     = fullName,
        email        = email,
        paymentId    = paymentId,
        avatarInitial = fullName.firstOrNull() ?: 'U',
        kycLevel     = kycLevel
    )

    fun WalletDto.toDomain() = Wallet(
        id          = id,
        type        = when (type.uppercase()) {
                          "MERCHANT" -> WalletType.MERCHANT
                          "SAVINGS"  -> WalletType.SAVINGS
                          "ESCROW"   -> WalletType.ESCROW
                          else       -> WalletType.PERSONAL
                      },
        balance     = balance,
        currency    = currency,
        status      = when (status.uppercase()) {
                          "FROZEN" -> WalletStatus.FROZEN
                          "CLOSED" -> WalletStatus.CLOSED
                          else     -> WalletStatus.ACTIVE
                      },
        dailyLimit  = dailyLimit,
        dailySpent  = dailySpent
    )

    fun RecipientDto.toDomain() = Recipient(
        paymentId   = paymentId,
        maskedName  = maskedName,
        maskedPhone = maskedPhone,
        walletId    = walletId
    )

    fun TransactionDto.toDomain() = Transaction(
        id                = id,
        type              = if (type.uppercase() == "CREDIT") TransactionType.CREDIT else TransactionType.DEBIT,
        channel           = when (channel.uppercase()) {
                                "NFC_CARD"     -> PaymentChannel.NFC_CARD
                                "HCE"          -> PaymentChannel.HCE
                                "QR_DYNAMIC"   -> PaymentChannel.QR_DYNAMIC
                                "QR_STATIC"    -> PaymentChannel.QR_STATIC
                                "PAYMENT_LINK" -> PaymentChannel.PAYMENT_LINK
                                "TOP_UP"       -> PaymentChannel.TOP_UP
                                else           -> PaymentChannel.ID_CODE
                            },
        amount            = amount,
        fee               = fee,
        currency          = currency,
        counterPartyName  = counterPartyName,
        counterPartyId    = counterPartyId,
        status            = when (status.uppercase()) {
                                "APPROVED"  -> TransactionStatus.APPROVED
                                "FAILED"    -> TransactionStatus.FAILED
                                "REVERSED"  -> TransactionStatus.REVERSED
                                else        -> TransactionStatus.PENDING
                            },
        timestamp         = timestamp,
        reference         = reference,
        note              = note
    )
}
