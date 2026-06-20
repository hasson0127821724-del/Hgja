package com.nfcpay.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nfcpay.app.NfcPayApplication
import com.nfcpay.app.data.local.TokenStore
import com.nfcpay.app.data.local.db.toDomain
import com.nfcpay.app.data.models.*
import com.nfcpay.app.network.NetworkModule
import com.nfcpay.app.network.NetworkResult
import com.nfcpay.app.repository.NfcPayRepository
import com.nfcpay.app.repository.toDomain
import com.nfcpay.app.wallet.LedgerIntegrityReport
import com.nfcpay.app.wallet.WalletOpResult
import com.nfcpay.app.wallet.toMajorUnits
import com.nfcpay.app.wallet.toMinorUnits
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay – App-wide ViewModel
//
// The local Room ledger (via WalletEngine) is now ALWAYS the source of
// truth for spendable balance and transaction history — that's what makes
// NFC tap-to-pay work with no network at all. ENABLE_REMOTE_SYNC controls
// only an OPTIONAL secondary path (profile sync, server-side recipient
// lookup) layered on top, for if/when a real backend exists.
// ─────────────────────────────────────────────────────────────────────────────

class AppViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val ENABLE_REMOTE_SYNC = false
    }

    private val app: NfcPayApplication get() = getApplication()
    private val walletEngine get() = app.walletEngine
    private val walletDao get() = app.database.walletDao()
    private val transactionDao get() = app.database.transactionDao()

    // ── Optional remote layer (secondary, never the source of truth for balance) ─
    private val repository: NfcPayRepository by lazy {
        val context = app.applicationContext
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

    private val _integrityReport = MutableStateFlow<LedgerIntegrityReport?>(null)
    val integrityReport: StateFlow<LedgerIntegrityReport?> = _integrityReport.asStateFlow()

    // ─────────────────────────────────────────────────────────────────────────
    init {
        // Wallets and transactions are observed live from Room. A real NFC
        // tap handled entirely inside NfcPayService (a different component,
        // possibly invoked while this Activity isn't even in the foreground)
        // writes straight to the same database — these collectors are what
        // make that show up here immediately, with no callback plumbing
        // between the Service and this ViewModel at all.
        viewModelScope.launch {
            walletDao.observeAll().collect { entities ->
                _uiState.update { state -> state.copy(wallets = entities.map { e -> e.toDomain() }) }
            }
        }
        viewModelScope.launch {
            transactionDao.observeRecent(50).collect { entities ->
                _uiState.update { state -> state.copy(transactions = entities.map { e -> e.toDomain() }) }
            }
        }
        viewModelScope.launch {
            uiState
                .map { it.activeWallet.id }
                .distinctUntilChanged()
                .filter { it.isNotEmpty() }
                .flatMapLatest { walletId -> transactionDao.observeBalanceHistoryMinor(walletId) }
                .collect { minorList ->
                    if (minorList.isNotEmpty()) {
                        val majorList = minorList.map { m -> m.toMajorUnits() }
                        _uiState.update { state -> state.copy(balanceHistory = majorList) }
                    }
                }
        }
        if (ENABLE_REMOTE_SYNC) {
            loadDashboard()
        }
    }

    private fun loadDashboard() {
        viewModelScope.launch {
            when (val r = repository.getProfile()) {
                is NetworkResult.Success -> _uiState.update { it.copy(user = r.data.toDomain()) }
                is NetworkResult.Error   -> _uiState.update { it.copy(error = r.message) }
                else -> {}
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

            val recipient = if (!ENABLE_REMOTE_SYNC) {
                // No backend to resolve an arbitrary ID against. The
                // recipient is treated as an external counterparty — the
                // same way a real contactless terminal isn't a row in your
                // own wallet's database either.
                delay(600)
                Recipient(id, "A****", "***47", "external-$id")
            } else {
                when (val r = repository.lookupRecipient(id)) {
                    is NetworkResult.Success -> r.data.toDomain()
                    is NetworkResult.Error -> {
                        _sendState.update { it.copy(isVerifying = false, error = r.message) }
                        return@launch
                    }
                    else -> null
                }
            }
            _sendState.update {
                it.copy(isVerifying = false, recipient = recipient, step = SendStep.AMOUNT)
            }
        }
    }

    fun updateSendAmount(input: String) {
        val amount = input.toDoubleOrNull() ?: 0.0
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

    /**
     * Real local payment: debits the active wallet through WalletEngine —
     * atomic balance/limit check, signed transaction, hash-chained ledger
     * entry. This is the same code path NfcPayService uses for a real tap.
     */
    fun executeSend() {
        val state = _sendState.value
        val amount = state.amountInput.toDoubleOrNull() ?: 0.0
        val activeWallet = _uiState.value.activeWallet
        if (amount <= 0 || amount > activeWallet.balance) {
            _sendState.update { it.copy(error = "Invalid amount") }
            return
        }
        viewModelScope.launch {
            _sendState.update { it.copy(isSending = true, error = null) }

            val result = walletEngine.debit(
                walletId = activeWallet.id,
                amountMinor = amount.toMinorUnits(),
                channel = "ID_CODE",
                counterPartyId = state.recipientId,
                counterPartyName = state.recipient?.maskedName ?: "Unknown"
            )

            when (result) {
                is WalletOpResult.Success -> {
                    if (ENABLE_REMOTE_SYNC) {
                        repository.sendMoney(
                            recipientPaymentId = state.recipientId,
                            amount = amount,
                            currency = activeWallet.currency,
                            sourceWalletId = activeWallet.id
                        )
                    }
                    _sendState.update { it.copy(isSending = false, isComplete = true) }
                }
                is WalletOpResult.Failure -> {
                    _sendState.update { it.copy(isSending = false, error = result.message) }
                }
            }
        }
    }

    fun resetSend()     { _sendState.value = SendUiState() }
    fun editRecipient() { _sendState.update { it.copy(step = SendStep.RECIPIENT, recipient = null, amountInput = "") } }

    // ─────────────────────────────────────────────────────────────────────────
    // NFC Pay
    //
    // simulateNfcSuccess() exercises the EXACT same WalletEngine.debit() path
    // a real HCE tap uses (NfcPayService calls the blocking twin of this same
    // function) — it is not a separate fake code path, so testing it here is
    // testing the real local-payment logic, just without real hardware.
    // ─────────────────────────────────────────────────────────────────────────

    fun startNfcPayment(amount: Double) =
        _nfcState.update { it.copy(amount = amount, status = NfcStatus.WAITING) }

    fun simulateNfcSuccess() {
        viewModelScope.launch {
            _nfcState.update { it.copy(status = NfcStatus.PROCESSING) }
            delay(900)

            val activeWallet = _uiState.value.activeWallet
            val result = walletEngine.debit(
                walletId = activeWallet.id,
                amountMinor = _nfcState.value.amount.toMinorUnits(),
                channel = "NFC_CARD",
                counterPartyId = "TERM-001",
                counterPartyName = "NFC Terminal"
            )

            when (result) {
                is WalletOpResult.Success ->
                    _nfcState.update { it.copy(status = NfcStatus.SUCCESS) }
                is WalletOpResult.Failure ->
                    _nfcState.update { it.copy(status = NfcStatus.FAILED, error = result.message) }
            }
        }
    }

    fun simulateNfcFailure() {
        viewModelScope.launch {
            _nfcState.update { it.copy(status = NfcStatus.PROCESSING) }
            delay(700)
            _nfcState.update { it.copy(status = NfcStatus.FAILED, error = "Card declined") }
        }
    }

    fun retryNfc() { _nfcState.update { it.copy(status = NfcStatus.WAITING, error = null) } }
    fun resetNfc() { _nfcState.value = NfcUiState() }

    // ─────────────────────────────────────────────────────────────────────────
    // QR Code
    // ─────────────────────────────────────────────────────────────────────────

    fun generateQrCode(amount: Double? = null) {
        viewModelScope.launch {
            if (!ENABLE_REMOTE_SYNC) {
                val user = _uiState.value.user
                val payload = "nfcpay://pay?id=${user.paymentId}" +
                    (if (amount != null) "&amount=$amount" else "") +
                    "&ts=${System.currentTimeMillis()}"
                _qrState.update { QrUiState(payload = payload, amount = amount, expiresAt = System.currentTimeMillis() + 60_000) }
            } else {
                when (val r = repository.generateQrCode(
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

    // ─────────────────────────────────────────────────────────────────────────
    // Ledger Integrity — recomputes the hash chain and signatures for the
    // active wallet's entire history and cross-checks the running balance.
    // ─────────────────────────────────────────────────────────────────────────

    fun verifyLedgerIntegrity() {
        viewModelScope.launch {
            val walletId = _uiState.value.activeWallet.id
            if (walletId.isEmpty()) return@launch
            _integrityReport.value = walletEngine.verifyIntegrity(walletId)
        }
    }

    fun clearIntegrityReport() { _integrityReport.value = null }

    fun clearError() = _uiState.update { it.copy(error = null) }
}

// ── Supporting UI state classes ───────────────────────────────────────────────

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
