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
    val user: User = User(
        fullName = "Ahmad Hassan",
        email = "ahmad@example.com",
        paymentId = "482019",
        avatarInitial = 'A',
        kycLevel = 2
    ),
    val wallets: List<Wallet> = listOf(
        Wallet(type = WalletType.PERSONAL, balance = 15_420.50, dailySpent = 1_200.0),
        Wallet(type = WalletType.SAVINGS, balance = 42_000.00),
        Wallet(type = WalletType.MERCHANT, balance = 8_750.25)
    ),
    val transactions: List<Transaction> = generateSampleTransactions(),
    val balanceVisible: Boolean = true,
    val activeWalletIndex: Int = 0,
    val isMerchantMode: Boolean = false,
    val balanceHistory: List<Double> = listOf(
        14200.0, 15800.0, 13900.0, 16200.0, 14800.0, 15100.0, 15420.5
    ),
    val nfcCard: NfcCard? = NfcCard(lastFourDigits = "4829"),
    val isLoading: Boolean = false,
    val error: String? = null
) {
    val activeWallet: Wallet get() = wallets.getOrElse(activeWalletIndex) { wallets.first() }
    val displayBalance: String get() = if (balanceVisible) {
        "%.2f".format(activeWallet.balance)
    } else "●●●●●●"
}

private fun generateSampleTransactions(): List<Transaction> = listOf(
    Transaction(
        type = TransactionType.CREDIT,
        channel = PaymentChannel.NFC_CARD,
        amount = 2500.0,
        counterPartyName = "Fatima Al-Rashid",
        counterPartyId = "192847",
        status = TransactionStatus.APPROVED,
        timestamp = System.currentTimeMillis() - 1_800_000,
        reference = "TXN-001"
    ),
    Transaction(
        type = TransactionType.DEBIT,
        channel = PaymentChannel.QR_DYNAMIC,
        amount = 450.0,
        fee = 5.0,
        counterPartyName = "Al-Nile Market",
        counterPartyId = "773621",
        status = TransactionStatus.APPROVED,
        timestamp = System.currentTimeMillis() - 7_200_000,
        reference = "TXN-002"
    ),
    Transaction(
        type = TransactionType.DEBIT,
        channel = PaymentChannel.ID_CODE,
        amount = 800.0,
        counterPartyName = "Omar Khalid",
        counterPartyId = "385920",
        status = TransactionStatus.APPROVED,
        timestamp = System.currentTimeMillis() - 86_400_000,
        reference = "TXN-003"
    ),
    Transaction(
        type = TransactionType.CREDIT,
        channel = PaymentChannel.HCE,
        amount = 5000.0,
        counterPartyName = "Salary Deposit",
        counterPartyId = "000000",
        status = TransactionStatus.APPROVED,
        timestamp = System.currentTimeMillis() - 172_800_000,
        reference = "TXN-004"
    ),
    Transaction(
        type = TransactionType.DEBIT,
        channel = PaymentChannel.NFC_CARD,
        amount = 200.0,
        counterPartyName = "Bus Transport Co.",
        counterPartyId = "881234",
        status = TransactionStatus.APPROVED,
        timestamp = System.currentTimeMillis() - 259_200_000,
        reference = "TXN-005"
    ),
    Transaction(
        type = TransactionType.DEBIT,
        channel = PaymentChannel.PAYMENT_LINK,
        amount = 1200.0,
        counterPartyName = "University Fees",
        counterPartyId = "554433",
        status = TransactionStatus.PENDING,
        timestamp = System.currentTimeMillis() - 345_600_000,
        reference = "TXN-006"
    ),
    Transaction(
        type = TransactionType.CREDIT,
        channel = PaymentChannel.QR_STATIC,
        amount = 3500.0,
        counterPartyName = "Client Payment",
        counterPartyId = "229988",
        status = TransactionStatus.APPROVED,
        timestamp = System.currentTimeMillis() - 432_000_000,
        reference = "TXN-007"
    )
)
