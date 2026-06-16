package com.nfcpay.app.network.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay – API Data Transfer Objects (DTOs)
// All fields match the server JSON contract exactly
// ─────────────────────────────────────────────────────────────────────────────

// ── Generic envelope ──────────────────────────────────────────────────────────
@Serializable
data class ApiResponse<T>(
    @SerialName("success") val success: Boolean,
    @SerialName("data")    val data: T? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("code")    val code: Int = 0
)

@Serializable
data class ApiError(
    @SerialName("code")    val code: Int,
    @SerialName("message") val message: String,
    @SerialName("details") val details: String? = null
)

// ── Auth ──────────────────────────────────────────────────────────────────────
@Serializable
data class LoginRequest(
    @SerialName("email")    val email: String,
    @SerialName("password") val password: String,
    @SerialName("device_id") val deviceId: String
)

@Serializable
data class LoginResponse(
    @SerialName("access_token")  val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("expires_in")    val expiresIn: Long,
    @SerialName("user")          val user: UserDto
)

@Serializable
data class RefreshTokenRequest(
    @SerialName("refresh_token") val refreshToken: String
)

@Serializable
data class BiometricAuthRequest(
    @SerialName("user_id")   val userId: String,
    @SerialName("challenge") val challenge: String,
    @SerialName("signature") val signature: String
)

// ── User ──────────────────────────────────────────────────────────────────────
@Serializable
data class UserDto(
    @SerialName("id")           val id: String,
    @SerialName("full_name")    val fullName: String,
    @SerialName("email")        val email: String,
    @SerialName("payment_id")   val paymentId: String,
    @SerialName("kyc_level")    val kycLevel: Int,
    @SerialName("phone")        val phone: String? = null,
    @SerialName("created_at")   val createdAt: Long = 0L
)

// ── Wallet ────────────────────────────────────────────────────────────────────
@Serializable
data class WalletDto(
    @SerialName("id")           val id: String,
    @SerialName("type")         val type: String,
    @SerialName("balance")      val balance: Double,
    @SerialName("currency")     val currency: String,
    @SerialName("status")       val status: String,
    @SerialName("daily_limit")  val dailyLimit: Double,
    @SerialName("daily_spent")  val dailySpent: Double
)

// ── Recipient lookup ──────────────────────────────────────────────────────────
@Serializable
data class RecipientLookupRequest(
    @SerialName("payment_id") val paymentId: String
)

@Serializable
data class RecipientDto(
    @SerialName("payment_id")   val paymentId: String,
    @SerialName("masked_name")  val maskedName: String,
    @SerialName("masked_phone") val maskedPhone: String,
    @SerialName("wallet_id")    val walletId: String
)

// ── Send Money ────────────────────────────────────────────────────────────────
@Serializable
data class SendMoneyRequest(
    @SerialName("recipient_payment_id") val recipientPaymentId: String,
    @SerialName("amount")               val amount: Double,
    @SerialName("currency")             val currency: String,
    @SerialName("note")                 val note: String = "",
    @SerialName("source_wallet_id")     val sourceWalletId: String
)

@Serializable
data class SendMoneyResponse(
    @SerialName("transaction_id") val transactionId: String,
    @SerialName("status")         val status: String,
    @SerialName("amount")         val amount: Double,
    @SerialName("fee")            val fee: Double,
    @SerialName("reference")      val reference: String,
    @SerialName("timestamp")      val timestamp: Long
)

// ── NFC Payment ───────────────────────────────────────────────────────────────
@Serializable
data class NfcPaymentRequest(
    @SerialName("amount")      val amount: Double,
    @SerialName("currency")    val currency: String,
    @SerialName("terminal_id") val terminalId: String,
    @SerialName("auth_token")  val authToken: String,   // from HCE session
    @SerialName("wallet_id")   val walletId: String
)

@Serializable
data class NfcPaymentResponse(
    @SerialName("transaction_id") val transactionId: String,
    @SerialName("status")         val status: String,
    @SerialName("receipt_url")    val receiptUrl: String? = null
)

// ── QR Code ───────────────────────────────────────────────────────────────────
@Serializable
data class GenerateQrRequest(
    @SerialName("wallet_id") val walletId: String,
    @SerialName("amount")    val amount: Double? = null,
    @SerialName("ttl_secs")  val ttlSeconds: Int = 60
)

@Serializable
data class QrCodeDto(
    @SerialName("payload")     val payload: String,
    @SerialName("expires_at")  val expiresAt: Long,
    @SerialName("qr_id")       val qrId: String
)

// ── Transactions ──────────────────────────────────────────────────────────────
@Serializable
data class TransactionDto(
    @SerialName("id")                val id: String,
    @SerialName("type")              val type: String,        // CREDIT / DEBIT
    @SerialName("channel")           val channel: String,     // NFC_CARD etc.
    @SerialName("amount")            val amount: Double,
    @SerialName("fee")               val fee: Double = 0.0,
    @SerialName("currency")          val currency: String,
    @SerialName("counterparty_name") val counterPartyName: String,
    @SerialName("counterparty_id")   val counterPartyId: String,
    @SerialName("status")            val status: String,
    @SerialName("timestamp")         val timestamp: Long,
    @SerialName("reference")         val reference: String,
    @SerialName("note")              val note: String = ""
)

@Serializable
data class TransactionListResponse(
    @SerialName("transactions") val transactions: List<TransactionDto>,
    @SerialName("total")        val total: Int,
    @SerialName("page")         val page: Int,
    @SerialName("page_size")    val pageSize: Int
)

// ── Balance History ────────────────────────────────────────────────────────────
@Serializable
data class BalanceHistoryDto(
    @SerialName("date")    val date: String,
    @SerialName("balance") val balance: Double
)
