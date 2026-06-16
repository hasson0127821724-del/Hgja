package com.nfcpay.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nfcpay.app.data.models.*
import com.nfcpay.app.ui.components.*
import com.nfcpay.app.ui.theme.*
import com.nfcpay.app.viewmodel.AppViewModel

private enum class TxFilter(val label: String) {
    ALL("All"), SENT("Sent"), RECEIVED("Received"),
    NFC("NFC"), QR("QR"), PENDING("Pending")
}

@Composable
fun TransactionsScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var activeFilter by remember { mutableStateOf(TxFilter.ALL) }

    val filtered = remember(state.transactions, activeFilter) {
        when (activeFilter) {
            TxFilter.ALL      -> state.transactions
            TxFilter.SENT     -> state.transactions.filter { it.type == TransactionType.DEBIT }
            TxFilter.RECEIVED -> state.transactions.filter { it.type == TransactionType.CREDIT }
            TxFilter.NFC      -> state.transactions.filter { it.channel == PaymentChannel.NFC_CARD || it.channel == PaymentChannel.HCE }
            TxFilter.QR       -> state.transactions.filter { it.channel == PaymentChannel.QR_DYNAMIC || it.channel == PaymentChannel.QR_STATIC }
            TxFilter.PENDING  -> state.transactions.filter { it.status == TransactionStatus.PENDING }
        }
    }

    Scaffold(
        containerColor = DeepBackground,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    icon = { Icon(Icons.Default.ArrowBack, null, tint = TextPrimary, modifier = Modifier.size(20.dp)) },
                    onClick = onBack
                )
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Transactions", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    Text("${state.transactions.size} total", color = TextMuted, fontSize = 12.sp)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Summary stats
            item {
                TxSummaryRow(transactions = state.transactions, currency = state.activeWallet.currency)
                Spacer(Modifier.height(16.dp))
            }

            // Filter chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TxFilter.values()) { filter ->
                        FilterChipItem(
                            label = filter.label,
                            isSelected = activeFilter == filter,
                            onClick = { activeFilter = filter }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Transaction list or empty
            if (filtered.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.SearchOff, null, tint = TextDisabled, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("No transactions found", color = TextDisabled, fontSize = 15.sp)
                        Text("Try a different filter", color = TextDisabled.copy(alpha = 0.6f), fontSize = 13.sp)
                    }
                }
            } else {
                items(filtered, key = { it.id }) { tx ->
                    TransactionRow(
                        tx = tx,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

// ── Summary stats row ─────────────────────────────────────────────────────────
@Composable
private fun TxSummaryRow(transactions: List<Transaction>, currency: String) {
    val totalIn  = transactions.filter { it.type == TransactionType.CREDIT && it.status == TransactionStatus.APPROVED }.sumOf { it.amount }
    val totalOut = transactions.filter { it.type == TransactionType.DEBIT  && it.status == TransactionStatus.APPROVED }.sumOf { it.amount }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SummaryCard(
            label = "Total Received",
            value = "$currency ${"%.2f".format(totalIn)}",
            valueColor = ColorSuccess,
            modifier = Modifier.weight(1f)
        )
        SummaryCard(
            label = "Total Sent",
            value = "$currency ${"%.2f".format(totalOut)}",
            valueColor = ColorError,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryCard(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, level = GlassLevel.LIGHT, cornerRadius = 16.dp, contentPadding = PaddingValues(16.dp)) {
        Text(label, color = TextMuted, fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
        Text(value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

// ── Filter chip ───────────────────────────────────────────────────────────────
@Composable
private fun FilterChipItem(label: String, isSelected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.04f),
        animationSpec = tween(200), label = "chip_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected) PureBlack else TextMuted,
        animationSpec = tween(200), label = "chip_text"
    )

    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = textColor, fontSize = 13.sp, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal)
    }
}
