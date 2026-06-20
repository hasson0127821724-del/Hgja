package com.nfcpay.app.data.models

import java.util.UUID

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay – Core Data Models
// ─────────────────────────────────────────────────────────────────────────────

// ── User ─────────────────────────────────────────────────────────────────────
data class User(
    val id: String = UUID.randomUUID().toString(),
    val fullName: String = "",
    val email: String = "",
    val paymentId: String = "",     // 6-digit ID
    val avatarInitial: Char = 'U',
    val kycLevel: Int = 1
)

// ── Wallet ────────────────────────────────────────────────────────────────────
data class Wallet(
    val id: String = UUID.randomUUID().toString(),
    val type: WalletType = WalletType.PERSONAL,
    val balance: Double = 0.0,
    val currency: String = "SDG",
    val status: WalletStatus = WalletStatus.ACTIVE,
    val dailyLimit: Double = 5000.0,
    val dailySpent: Double = 0.0
) {
    val availableLimit: Double get() = dailyLimit - dailySpent
}

enum class WalletType(val displayName: String) {
    PERSONAL("Personal"),
    MERCHANT("Merchant"),
    SAVINGS("Savings"),
    ESCROW("Escrow")
}

enum class WalletStatus { ACTIVE, FROZEN, CLOSED }

// ── Transaction ───────────────────────────────────────────────────────────────
data class Transaction(
    val id: String = UUID.randomUUID().toString(),
    val type: TransactionType,
    val channel: PaymentChannel,
    val amount: Double,
    val fee: Double = 0.0,
    val currency: String = "SDG",
    val counterPartyName: String,
    val counterPartyId: String = "",
    val status: TransactionStatus,
    val timestamp: Long = System.currentTimeMillis(),
    val reference: String = "",
    val note: String = ""
) {
    val isOutgoing get() = type == TransactionType.DEBIT
    val netAmount get() = if (isOutgoing) -(amount + fee) else amount
}

enum class TransactionType { CREDIT, DEBIT }

enum class TransactionStatus {
    PENDING, APPROVED, FAILED, REVERSED
}

enum class PaymentChannel(val displayName: String) {
    NFC_CARD("NFC Card"),
    HCE("NFC Phone"),
    ID_CODE("6-Digit ID"),
    QR_DYNAMIC("QR Code"),
    QR_STATIC("Static QR"),
    PAYMENT_LINK("Payment Link"),
    TOP_UP("Top-up")
}

// ── NFC Card ──────────────────────────────────────────────────────────────────
data class NfcCard(
    val id: String = UUID.randomUUID().toString(),
    val cardType: CardType = CardType.DESFIRE_EV2,
    val lastFourDigits: String = "****",
    val status: CardStatus = CardStatus.ACTIVE,
    val issuedAt: Long = System.currentTimeMillis()
)

enum class CardType(val displayName: String) {
    DESFIRE_EV2("DESFire EV2"),
    DESFIRE_EV3("DESFire EV3"),
    HCE("HCE (Phone)")
}

enum class CardStatus { ACTIVE, BLOCKED, EXPIRED }

// ── Recipient (verification result) ─────────────────────────────────────────
data class Recipient(
    val paymentId: String,
    val maskedName: String,    // "A****" - first letter + stars
    val maskedPhone: String,   // "***XX" - stars + last two digits
    val walletId: String
)
// ── UI State ──────────────────────────────────────────────────────────────────
data class AppUiState(
    val user: User = User(),
    val wallets: List<Wallet> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val balanceVisible: Boolean = true,
    val activeWalletIndex: Int = 0,
    val isMerchantMode: Boolean = false,
    val balanceHistory: List<Double> = emptyList(),
    val nfcCard: NfcCard? = NfcCard(lastFourDigits = "4829"),
    val isLoading: Boolean = false,
    val error: String? = null
) {
    // Falls back to an explicit empty-id placeholder (never a fresh random
    // UUID) so callers can reliably detect "no real wallet yet" with a
    // simple isNotEmpty() check, e.g. while Room is still seeding on first
    // launch — this never throws even when wallets is empty.
    val activeWallet: Wallet
        get() = wallets.getOrNull(activeWalletIndex)
            ?: wallets.firstOrNull()
            ?: Wallet(id = "")

    val displayBalance: String get() = if (balanceVisible) {
        "%.2f".format(activeWallet.balance)
    } else "●●●●●●"
}
