package com.nfcpay.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nfcpay.app.data.models.*
import com.nfcpay.app.ui.components.*
import com.nfcpay.app.ui.theme.*
import com.nfcpay.app.viewmodel.AppViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HomeScreen(
    viewModel: AppViewModel,
    onSendClick: () -> Unit,
    onNfcClick: () -> Unit,
    onQrClick: () -> Unit,
    onTransactionsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onReceiveClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = DeepBackground,
        bottomBar = {
            BottomNavBar(
                onHomeClick = {},
                onSendClick = onSendClick,
                onNfcClick  = onNfcClick,
                onQrClick   = onQrClick,
                onProfileClick = onProfileClick,
                currentRoute = "home"
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // AppBar
            item {
                HomeAppBar(
                    user = uiState.user,
                    isMerchantMode = uiState.isMerchantMode,
                    onProfileClick = onProfileClick,
                    onModeToggle = { viewModel.toggleMerchantMode() }
                )
            }

            // Balance card
            item {
                Spacer(Modifier.height(8.dp))
                BalanceCard(
                    uiState = uiState,
                    onToggleVisibility = { viewModel.toggleBalanceVisibility() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                )
            }

            // Quick actions
            item {
                Spacer(Modifier.height(20.dp))
                QuickActions(
                    onSend    = onSendClick,
                    onReceive = onReceiveClick,
                    onNfc     = onNfcClick,
                    onQr      = onQrClick,
                    modifier  = Modifier.padding(horizontal = 20.dp)
                )
            }

            // Wallet selector tabs
            item {
                Spacer(Modifier.height(24.dp))
                WalletTabs(
                    wallets = uiState.wallets,
                    selectedIndex = uiState.activeWalletIndex,
                    onSelect = { viewModel.selectWallet(it) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            // Recent transactions header
            item {
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Transactions", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    TextButton(onClick = onTransactionsClick) {
                        Text("See All", color = TextMuted, fontSize = 13.sp)
                    }
                }
            }

            // Transaction list
            val recentTx = uiState.transactions.take(5)
            if (recentTx.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        Text("No transactions yet", color = TextDisabled, fontSize = 14.sp)
                    }
                }
            } else {
                items(recentTx) { tx ->
                    TransactionRow(tx = tx, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                }
            }
        }
    }
}

// ── App Bar ───────────────────────────────────────────────────────────────────
@Composable
private fun HomeAppBar(
    user: User,
    isMerchantMode: Boolean,
    onProfileClick: () -> Unit,
    onModeToggle: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (isMerchantMode) 360f else 0f,
        animationSpec = tween(300),
        label = "mode_rotation"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .statusBarsPadding(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .clickable(onClick = onProfileClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                user.avatarInitial.toString(),
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text("Welcome,", color = TextMuted, fontSize = 12.sp)
            Text(user.fullName, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }

        // Mode toggle
        GlassIconButton(
            icon = {
                Icon(
                    if (isMerchantMode) Icons.Default.Store else Icons.Default.Person,
                    contentDescription = "Toggle Mode",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp).rotate(rotation)
                )
            },
            onClick = onModeToggle,
            size = 40.dp
        )

        Spacer(Modifier.width(8.dp))

        // Notifications
        BadgedBox(badge = {
            Badge(containerColor = ColorError) {
                Text("2", fontSize = 9.sp)
            }
        }) {
            GlassIconButton(
                icon = {
                    Icon(Icons.Outlined.Notifications, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                },
                onClick = {},
                size = 40.dp
            )
        }
    }
}

// ── Balance Card ──────────────────────────────────────────────────────────────
@Composable
fun BalanceCard(uiState: AppUiState, onToggleVisibility: () -> Unit, modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier,
        level = GlassLevel.MEDIUM,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(24.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Total Balance", color = TextMuted, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                AnimatedContent(
                    targetState = uiState.displayBalance,
                    transitionSpec = {
                        slideInVertically { it } + fadeIn() togetherWith
                        slideOutVertically { -it } + fadeOut()
                    },
                    label = "balance_anim"
                ) { bal ->
                    Text(
                        text = if (uiState.balanceVisible) "SDG $bal" else "••••••",
                        color = TextPrimary,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = (-0.5).sp
                    )
                }
                Spacer(Modifier.height(4.dp))
                // Change vs last month
                val change = ((uiState.balanceHistory.last() - uiState.balanceHistory.first()) / uiState.balanceHistory.first() * 100)
                val isPositive = change >= 0
                Text(
                    text = "${if (isPositive) "▲" else "▼"} ${"%.1f".format(kotlin.math.abs(change))}% vs last month",
                    color = if (isPositive) ColorSuccess else ColorError,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            // Eye toggle
            GlassIconButton(
                icon = {
                    Icon(
                        if (uiState.balanceVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = onToggleVisibility,
                size = 40.dp
            )
        }

        Spacer(Modifier.height(20.dp))

        // Mini chart
        MiniLineChart(
            values = uiState.balanceHistory,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            color = Color.White.copy(alpha = 0.65f)
        )

        Spacer(Modifier.height(16.dp))
        GlassDivider()
        Spacer(Modifier.height(16.dp))

        // Limits row
        Row(Modifier.fillMaxWidth()) {
            BalanceStatItem(
                label = "Daily Limit",
                value = "SDG ${"%.0f".format(uiState.activeWallet.dailyLimit)}",
                modifier = Modifier.weight(1f)
            )
            BalanceStatItem(
                label = "Available Today",
                value = "SDG ${"%.0f".format(uiState.activeWallet.availableLimit)}",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BalanceStatItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = TextMuted, fontSize = 11.sp)
        Spacer(Modifier.height(2.dp))
        Text(value, color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

// ── Quick Actions ─────────────────────────────────────────────────────────────
@Composable
private fun QuickActions(
    onSend: () -> Unit, onReceive: () -> Unit,
    onNfc: () -> Unit, onQr: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        QuickActionItem(Icons.Default.Send, "Send", onSend, modifier = Modifier.weight(1f))
        QuickActionItem(Icons.Default.Download, "Receive", onReceive, modifier = Modifier.weight(1f))
        QuickActionItem(Icons.Default.Nfc, "NFC Pay", onNfc, modifier = Modifier.weight(1f))
        QuickActionItem(Icons.Default.QrCode, "QR Code", onQr, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun QuickActionItem(
    icon: ImageVector, label: String,
    onClick: () -> Unit, modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassIconButton(
            icon = { Icon(icon, contentDescription = label, tint = TextPrimary, modifier = Modifier.size(22.dp)) },
            onClick = onClick,
            size = 56.dp
        )
        Spacer(Modifier.height(6.dp))
        Text(label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

// ── Wallet tabs ───────────────────────────────────────────────────────────────
@Composable
private fun WalletTabs(
    wallets: List<Wallet>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        wallets.take(3).forEachIndexed { i, w ->
            val selected = i == selectedIndex
            val bg by animateColorAsState(
                if (selected) Color.White.copy(0.10f) else Color.White.copy(0.03f),
                animationSpec = tween(200), label = "tab_bg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Column {
                    Text(w.type.displayName, color = if (selected) TextPrimary else TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(2.dp))
                    Text("SDG ${"%.0f".format(w.balance)}", color = if (selected) TextPrimary else TextDisabled, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ── Transaction Row ───────────────────────────────────────────────────────────
@Composable
fun TransactionRow(tx: Transaction, modifier: Modifier = Modifier) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }
    val statusColor = when (tx.status) {
        TransactionStatus.APPROVED -> if (tx.isOutgoing) ColorError else ColorSuccess
        TransactionStatus.PENDING  -> ColorPending
        TransactionStatus.FAILED   -> ColorError
        TransactionStatus.REVERSED -> TextMuted
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.03f))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Icon circle
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(statusColor.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            val icon = when (tx.channel) {
                PaymentChannel.NFC_CARD, PaymentChannel.HCE -> Icons.Default.Nfc
                PaymentChannel.QR_DYNAMIC, PaymentChannel.QR_STATIC -> Icons.Default.QrCode
                PaymentChannel.PAYMENT_LINK -> Icons.Default.Link
                else -> Icons.Default.SwapHoriz
            }
            Icon(icon, null, tint = statusColor, modifier = Modifier.size(20.dp))
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(tx.counterPartyName, color = TextPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tx.channel.displayName, color = TextMuted, fontSize = 11.sp)
                Text("  ·  ", color = TextDisabled, fontSize = 11.sp)
                Text(dateFormat.format(Date(tx.timestamp)), color = TextMuted, fontSize = 11.sp)
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${if (tx.isOutgoing) "-" else "+"}${tx.currency} ${"%.2f".format(tx.amount)}",
                color = statusColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(Modifier.height(2.dp))
            val statusText = when (tx.status) {
                TransactionStatus.APPROVED -> "Done"
                TransactionStatus.PENDING  -> "Pending"
                TransactionStatus.FAILED   -> "Failed"
                TransactionStatus.REVERSED -> "Reversed"
            }
            Text(statusText, color = statusColor.copy(0.7f), fontSize = 11.sp)
        }
    }
}

// ── Bottom Navigation Bar ─────────────────────────────────────────────────────
@Composable
fun BottomNavBar(
    onHomeClick: () -> Unit,
    onSendClick: () -> Unit,
    onNfcClick: () -> Unit,
    onQrClick: () -> Unit,
    onProfileClick: () -> Unit,
    currentRoute: String
) {
    NavigationBar(
        containerColor = MediumBackground,
        modifier = Modifier.navigationBarsPadding()
    ) {
        NavigationBarItem(
            selected = currentRoute == "home",
            onClick  = onHomeClick,
            icon     = { Icon(Icons.Default.Home, null) },
            label    = { Text("Home", fontSize = 10.sp) },
            colors   = NavigationBarItemDefaults.colors(
                selectedIconColor   = TextPrimary,
                selectedTextColor   = TextPrimary,
                unselectedIconColor = TextDisabled,
                unselectedTextColor = TextDisabled,
                indicatorColor      = Color.White.copy(0.08f)
            )
        )
        NavigationBarItem(
            selected = currentRoute == "send",
            onClick  = onSendClick,
            icon     = { Icon(Icons.Default.Send, null) },
            label    = { Text("Send", fontSize = 10.sp) },
            colors   = NavigationBarItemDefaults.colors(
                selectedIconColor   = TextPrimary,
                selectedTextColor   = TextPrimary,
                unselectedIconColor = TextDisabled,
                unselectedTextColor = TextDisabled,
                indicatorColor      = Color.White.copy(0.08f)
            )
        )
        // Center NFC button
        NavigationBarItem(
            selected = currentRoute == "nfc_pay",
            onClick  = onNfcClick,
            icon     = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (currentRoute == "nfc_pay") Color.White else Color.White.copy(0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Nfc, null,
                        tint = if (currentRoute == "nfc_pay") PureBlack else TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            label    = { Text("NFC", fontSize = 10.sp) },
            colors   = NavigationBarItemDefaults.colors(
                selectedIconColor   = TextPrimary,
                selectedTextColor   = TextPrimary,
                unselectedIconColor = TextDisabled,
                unselectedTextColor = TextDisabled,
                indicatorColor      = Color.Transparent
            )
        )
        NavigationBarItem(
            selected = currentRoute == "qr",
            onClick  = onQrClick,
            icon     = { Icon(Icons.Default.QrCode, null) },
            label    = { Text("QR", fontSize = 10.sp) },
            colors   = NavigationBarItemDefaults.colors(
                selectedIconColor   = TextPrimary,
                selectedTextColor   = TextPrimary,
                unselectedIconColor = TextDisabled,
                unselectedTextColor = TextDisabled,
                indicatorColor      = Color.White.copy(0.08f)
            )
        )
        NavigationBarItem(
            selected = currentRoute == "profile",
            onClick  = onProfileClick,
            icon     = { Icon(Icons.Default.Person, null) },
            label    = { Text("Profile", fontSize = 10.sp) },
            colors   = NavigationBarItemDefaults.colors(
                selectedIconColor   = TextPrimary,
                selectedTextColor   = TextPrimary,
                unselectedIconColor = TextDisabled,
                unselectedTextColor = TextDisabled,
                indicatorColor      = Color.White.copy(0.08f)
            )
        )
    }
}
