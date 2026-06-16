package com.nfcpay.app.network.api

import retrofit2.Response
import retrofit2.http.*

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay – Retrofit API Service Interface
// Base URL: https://api.nfcpay.app/v1/
// Auth:     Bearer token (JWT) in Authorization header
// ─────────────────────────────────────────────────────────────────────────────

interface NfcPayApiService {

    // ── Authentication ────────────────────────────────────────────────────────

    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<ApiResponse<LoginResponse>>

    @POST("auth/refresh")
    suspend fun refreshToken(
        @Body request: RefreshTokenRequest
    ): Response<ApiResponse<LoginResponse>>

    @POST("auth/biometric")
    suspend fun biometricAuth(
        @Body request: BiometricAuthRequest
    ): Response<ApiResponse<LoginResponse>>

    @POST("auth/logout")
    suspend fun logout(): Response<ApiResponse<Unit>>

    // ── User & Profile ────────────────────────────────────────────────────────

    @GET("user/me")
    suspend fun getProfile(): Response<ApiResponse<UserDto>>

    @GET("user/biometric/challenge")
    suspend fun getBiometricChallenge(): Response<ApiResponse<Map<String, String>>>

    // ── Wallets ───────────────────────────────────────────────────────────────

    @GET("wallets")
    suspend fun getWallets(): Response<ApiResponse<List<WalletDto>>>

    @GET("wallets/{id}")
    suspend fun getWallet(
        @Path("id") walletId: String
    ): Response<ApiResponse<WalletDto>>

    @GET("wallets/{id}/history")
    suspend fun getBalanceHistory(
        @Path("id") walletId: String,
        @Query("days") days: Int = 7
    ): Response<ApiResponse<List<BalanceHistoryDto>>>

    // ── Recipients ────────────────────────────────────────────────────────────

    @POST("recipients/lookup")
    suspend fun lookupRecipient(
        @Body request: RecipientLookupRequest
    ): Response<ApiResponse<RecipientDto>>

    // ── Send Money ────────────────────────────────────────────────────────────

    @POST("payments/send")
    suspend fun sendMoney(
        @Body request: SendMoneyRequest
    ): Response<ApiResponse<SendMoneyResponse>>

    // ── NFC Payments ──────────────────────────────────────────────────────────

    @POST("payments/nfc")
    suspend fun submitNfcPayment(
        @Body request: NfcPaymentRequest
    ): Response<ApiResponse<NfcPaymentResponse>>

    // ── QR Codes ──────────────────────────────────────────────────────────────

    @POST("qr/generate")
    suspend fun generateQrCode(
        @Body request: GenerateQrRequest
    ): Response<ApiResponse<QrCodeDto>>

    // ── Transactions ──────────────────────────────────────────────────────────

    @GET("transactions")
    suspend fun getTransactions(
        @Query("page")      page: Int = 1,
        @Query("page_size") pageSize: Int = 20,
        @Query("type")      type: String? = null,
        @Query("channel")   channel: String? = null,
        @Query("status")    status: String? = null
    ): Response<ApiResponse<TransactionListResponse>>

    @GET("transactions/{id}")
    suspend fun getTransaction(
        @Path("id") transactionId: String
    ): Response<ApiResponse<TransactionDto>>
}
