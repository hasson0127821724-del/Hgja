package com.nfcpay.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nfcpay.app.data.local.TokenStore
import com.nfcpay.app.data.models.*
import com.nfcpay.app.network.NetworkModule
import com.nfcpay.app.network.NetworkResult
import com.nfcpay.app.repository.NfcPayRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay – App-wide ViewModel
// Toggle USE_MOCK_DATA = false to switch from demo data to real server
// ─────────────────────────────────────────────────────────────────────────────

class AppViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        // ── Set to false to use real server ──────────────────────────────────
        const val USE_MOCK_DATA = true
    }

    // ── Repository (lazy so it doesn't block startup) ─────────────────────────
    private val repository: NfcPayRepository by lazy {
        val context    = application.applicationContext
        val tokenStore = TokenStore(context)
        val apiService = NetworkModule.create(context)
        NfcPayRepository(apiService, tokenStore)
    }

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val _sendState = MutableStateFlow(SendUiState())
    val sendState: StateFlow<SendUiState> = _sendState.asStateFlow()

    private val _nfcState = MutableStateFlow(NfcUiState())
    val nfcState: StateFlow<NfcUiState> = _nfcState.asStateFlow()

    private val _qrState = MutableStateFlow(QrUiState())
    val qrState: StateFlow<QrUiState> = _qrState.asStateFlow()

    // ─────────────────────────────────────────────────────────────────────────
    // Initialise – load data from server or use mock
    // ─────────────────────────────────────────────────────────────────────────
    init {
        if (!USE_MOCK_DATA) {
            loadDashboard()
        }
    }

    private fun loadDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                with(repository) {
                    val profileResult = getProfile()
                    val walletsResult = getWallets()
                    val txResult      = getTransactions(pageSize = 20)

                    if (profileResult is NetworkResult.Success &&
                        walletsResult is NetworkResult.Success) {
                        val user    = profileResult.data.toDomain()
                        val wallets = walletsResult.data.map { it.toDomain() }
                        val txList  = if (txResult is NetworkResult.Success) {
                            txResult.data.transactions.map { it.toDomain() }
                        } else emptyList()

                        // Load balance history for first wallet
                        val historyResult = getBalanceHistory(wallets.first().id)
                        val history = if (historyResult is NetworkResult.Success) {
                            historyResult.data.map { it.balance }
                        } else _uiState.value.balanceHistory

                        _uiState.update {
                            it.copy(
                                user           = user,
                                wallets        = wallets,
                                transactions   = txList,
                                balanceHistory = history,
                                isLoading      = false
                            )
                        }
                    } else {
                        val errorMsg = (profileResult as? NetworkResult.Error)?.message
                            ?: "Failed to load dashboard"
                        _uiState.update { it.copy(isLoading = false, error = errorMsg) }
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Balance & Wallet
    // ─────────────────────────────────────────────────────────────────────────

    fun toggleBalanceVisibility() =
        _uiState.update { it.copy(balanceVisible = !it.balanceVisible) }

    fun toggleMerchantMode() =
        _uiState.update { it.copy(isMerchantMode = !it.isMerchantMode) }

    fun selectWallet(index: Int) =
        _uiState.update { it.copy(activeWalletIndex = index) }

    // ─────────────────────────────────────────────────────────────────────────
    // Send Flow
    // ─────────────────────────────────────────────────────────────────────────

    fun updateSendId(id: String) {
        if (id.length <= 6 && id.all { it.isDigit() })
            _sendState.update { it.copy(recipientId = id, error = null) }
    }

    fun verifyRecipient() {
        val id = _sendState.value.recipientId
        if (id.length != 6) {
            _sendState.update { it.copy(error = "Enter a valid 6-digit ID") }
            return
        }
        viewModelScope.launch {
            _sendState.update { it.copy(isVerifying = true, error = null) }
            val recipient = if (USE_MOCK_DATA) {
                delay(1200)
                Recipient(id, "A****", "***47", "mock-wallet-$id")
            } else {
                with(repository) {
                    when (val r = lookupRecipient(id)) {
                        is NetworkResult.Success -> r.data.toDomain()
                        is NetworkResult.Error   -> {
                            _sendState.update { it.copy(isVerifying = false, error = r.message) }
                            return@launch
                        }
                        else -> null
                    }
                }
            }
            _sendState.update {
                it.copy(isVerifying = false, recipient = recipient, step = SendStep.AMOUNT)
            }
        }
    }

    fun updateSendAmount(input: String) {
        val amount    = input.toDoubleOrNull() ?: 0.0
        val available = _uiState.value.activeWallet.balance
        _sendState.update {
            it.copy(amountInput = input,
                    error = if (amount > available) "Insufficient funds" else null)
        }
    }

    fun appendAmountDigit(digit: String) {
        val current = _sendState.value.amountInput
        val new = when {
            digit == "." && current.contains(".") -> current
            digit == "." && current.isEmpty()     -> "0."
            current == "0" && digit != "."        -> digit
            else                                  -> current + digit
        }
        val parts = new.split(".")
        val validated = if (parts.size > 1 && parts[1].length > 2) current else new
        updateSendAmount(validated)
    }

    fun deleteAmountDigit() {
        val c = _sendState.value.amountInput
        updateSendAmount(if (c.length <= 1) "" else c.dropLast(1))
    }

    fun executeSend() {
        val state     = _sendState.value
        val amount    = state.amountInput.toDoubleOrNull() ?: 0.0
        val available = _uiState.value.activeWallet.balance
        if (amount <= 0 || amount > available) {
            _sendState.update { it.copy(error = "Invalid amount") }
            return
        }
        viewModelScope.launch {
            _sendState.update { it.copy(isSending = true, error = null) }
            if (USE_MOCK_DATA) {
                delay(1800)
                recordLocalTransaction(
                    type = TransactionType.DEBIT,
                    channel = PaymentChannel.ID_CODE,
                    amount = amount,
                    name = state.recipient?.maskedName ?: "Unknown",
                    id = state.recipientId
                )
                _sendState.update { it.copy(isSending = false, isComplete = true) }
            } else {
                with(repository) {
                    when (val r = sendMoney(
                        recipientPaymentId = state.recipientId,
                        amount             = amount,
                        currency           = _uiState.value.activeWallet.currency,
                        sourceWalletId     = _uiState.value.activeWallet.id
                    )) {
                        is NetworkResult.Success -> {
                            loadDashboard()
                            _sendState.update { it.copy(isSending = false, isComplete = true) }
                        }
                        is NetworkResult.Error -> {
                            _sendState.update { it.copy(isSending = false, error = r.message) }
                        }
                        else -> {}
                    }
                }
            }
        }
    }

    fun resetSend()      { _sendState.value = SendUiState() }
    fun editRecipient()  { _sendState.update { it.copy(step = SendStep.RECIPIENT, recipient = null, amountInput = "") } }

    // ─────────────────────────────────────────────────────────────────────────
    // NFC Pay
    // ─────────────────────────────────────────────────────────────────────────

    fun startNfcPayment(amount: Double) =
        _nfcState.update { it.copy(amount = amount, status = NfcStatus.WAITING) }

    fun simulateNfcSuccess() {
        viewModelScope.launch {
            _nfcState.update { it.copy(status = NfcStatus.PROCESSING) }
            delay(1500)
            if (USE_MOCK_DATA) {
                recordLocalTransaction(
                    type = TransactionType.DEBIT, channel = PaymentChannel.NFC_CARD,
                    amount = _nfcState.value.amount, name = "NFC Terminal", id = "TERM-001"
                )
                _nfcState.update { it.copy(status = NfcStatus.SUCCESS) }
            } else {
                with(repository) {
                    when (val r = submitNfcPayment(
                        amount     = _nfcState.value.amount,
                        currency   = _uiState.value.activeWallet.currency,
                        terminalId = "TERM-001",
                        authToken  = "mock-auth-token",
                        walletId   = _uiState.value.activeWallet.id
                    )) {
                        is NetworkResult.Success -> {
                            loadDashboard()
                            _nfcState.update { it.copy(status = NfcStatus.SUCCESS) }
                        }
                        is NetworkResult.Error ->
                            _nfcState.update { it.copy(status = NfcStatus.FAILED, error = r.message) }
                        else -> {}
                    }
                }
            }
        }
    }

    fun simulateNfcFailure() {
        viewModelScope.launch {
            _nfcState.update { it.copy(status = NfcStatus.PROCESSING) }
            delay(1000)
            _nfcState.update { it.copy(status = NfcStatus.FAILED, error = "Card declined") }
        }
    }

    fun retryNfc()  { _nfcState.update { it.copy(status = NfcStatus.WAITING, error = null) } }
    fun resetNfc()  { _nfcState.value = NfcUiState() }

    // ─────────────────────────────────────────────────────────────────────────
    // QR Code
    // ─────────────────────────────────────────────────────────────────────────

    fun generateQrCode(amount: Double? = null) {
        viewModelScope.launch {
            if (USE_MOCK_DATA) {
                val user = _uiState.value.user
                val payload = "nfcpay://pay?id=${user.paymentId}" +
                    (if (amount != null) "&amount=$amount" else "") +
                    "&ts=${System.currentTimeMillis()}"
                _qrState.update { QrUiState(payload = payload, amount = amount, expiresAt = System.currentTimeMillis() + 60_000) }
            } else {
                with(repository) {
                    when (val r = generateQrCode(
                        walletId   = _uiState.value.activeWallet.id,
                        amount     = amount,
                        ttlSeconds = 60
                    )) {
                        is NetworkResult.Success ->
                            _qrState.update { QrUiState(
                                payload   = r.data.payload,
                                amount    = amount,
                                expiresAt = r.data.expiresAt
                            ) }
                        is NetworkResult.Error ->
                            _uiState.update { it.copy(error = r.message) }
                        else -> {}
                    }
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private fun recordLocalTransaction(
        type: TransactionType, channel: PaymentChannel,
        amount: Double, name: String, id: String
    ) {
        val tx = Transaction(
            type = type, channel = channel, amount = amount,
            counterPartyName = name, counterPartyId = id,
            status = TransactionStatus.APPROVED
        )
        _uiState.update { ui ->
            val wallets = ui.wallets.mapIndexed { i, w ->
                if (i == ui.activeWalletIndex)
                    w.copy(balance = if (type == TransactionType.DEBIT) w.balance - amount else w.balance + amount)
                else w
            }
            ui.copy(wallets = wallets, transactions = listOf(tx) + ui.transactions)
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}

// ── Supporting state classes ──────────────────────────────────────────────────

data class SendUiState(
    val step: SendStep = SendStep.RECIPIENT,
    val recipientId: String = "",
    val recipient: Recipient? = null,
    val amountInput: String = "",
    val isVerifying: Boolean = false,
    val isSending: Boolean = false,
    val isComplete: Boolean = false,
    val error: String? = null
)

enum class SendStep { RECIPIENT, AMOUNT }

data class NfcUiState(
    val status: NfcStatus = NfcStatus.IDLE,
    val amount: Double = 0.0,
    val error: String? = null
)

enum class NfcStatus { IDLE, WAITING, PROCESSING, SUCCESS, FAILED }

data class QrUiState(
    val payload: String = "",
    val amount: Double? = null,
    val expiresAt: Long = 0L
)

