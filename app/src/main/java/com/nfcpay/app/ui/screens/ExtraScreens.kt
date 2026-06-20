package com.nfcpay.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Help
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nfcpay.app.ui.components.*
import com.nfcpay.app.ui.theme.*
import com.nfcpay.app.viewmodel.AppViewModel

// ─────────────────────────────────────────────────────────────────────────────
// Receive Screen
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun ReceiveScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = DeepBackground,
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(icon = { Icon(Icons.Default.ArrowBack, null, tint = TextPrimary, modifier = Modifier.size(20.dp)) }, onClick = onBack)
                Spacer(Modifier.width(16.dp))
                Text("Receive Money", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            Text("Share your payment ID", color = TextMuted, fontSize = 14.sp)
            Spacer(Modifier.height(32.dp))

            // Big payment ID
            GlassCard(level = GlassLevel.MEDIUM, cornerRadius = 24.dp, contentPadding = PaddingValues(32.dp), modifier = Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier.size(72.dp).clip(CircleShape).background(Color.White.copy(0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(state.user.avatarInitial.toString(), color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 28.sp)
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(state.user.fullName, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    Spacer(Modifier.height(8.dp))
                    GlassDivider()
                    Spacer(Modifier.height(20.dp))
                    Text("Payment ID", color = TextMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        state.user.paymentId.chunked(1).joinToString(" "),
                        color = TextPrimary,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 6.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("Share this ID so others can send you money", color = TextMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            }

            Spacer(Modifier.height(24.dp))

            MorphingButton(text = "Share Payment ID", onClick = {}, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            OutlineButton(text = "Show QR Code", onClick = onBack, modifier = Modifier.fillMaxWidth())
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Profile Screen
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun ProfileScreen(viewModel: AppViewModel, onBack: () -> Unit, onLogout: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val integrityReport by viewModel.integrityReport.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = DeepBackground,
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(icon = { Icon(Icons.Default.ArrowBack, null, tint = TextPrimary, modifier = Modifier.size(20.dp)) }, onClick = onBack)
                Spacer(Modifier.width(16.dp))
                Text("Profile", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(16.dp))

            // Avatar + name
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(state.user.avatarInitial.toString(), color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 26.sp)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(state.user.fullName, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    Text(state.user.email, color = TextMuted, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    KycBadge(level = state.user.kycLevel)
                }
            }

            Spacer(Modifier.height(24.dp))

            // Stats
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ProfileStatCard("Wallets", state.wallets.size.toString(), modifier = Modifier.weight(1f))
                ProfileStatCard("Transactions", state.transactions.size.toString(), modifier = Modifier.weight(1f))
                ProfileStatCard("KYC Level", state.user.kycLevel.toString(), modifier = Modifier.weight(1f))
            }

            Spacer(Modifier.height(24.dp))

            // Settings items
            GlassCard(level = GlassLevel.MEDIUM, cornerRadius = 20.dp, contentPadding = PaddingValues(0.dp)) {
                val menuItems = listOf(
                    ProfileMenuEntry(Icons.Default.CreditCard, "My Cards"),
                    ProfileMenuEntry(Icons.Default.Security, "Security Settings"),
                    ProfileMenuEntry(Icons.Default.Notifications, "Notifications"),
                    ProfileMenuEntry(Icons.Default.Language, "Language & Region"),
                    ProfileMenuEntry(Icons.Outlined.Help, "Help & Support")
                )
                menuItems.forEachIndexed { i, entry ->
                    ProfileMenuItem(icon = entry.icon, label = entry.label, onClick = {})
                    if (i < menuItems.lastIndex) GlassDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }

            Spacer(Modifier.height(20.dp))

            // Ledger integrity verification — recomputes the hash chain and
            // every transaction's signature for the active wallet, and
            // cross-checks the running balance against what's stored.
            GlassCard(level = GlassLevel.MEDIUM, cornerRadius = 20.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, null, tint = TextMuted, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Ledger Integrity", color = TextPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(
                            "Re-verify the signed transaction chain for ${state.activeWallet.type.displayName}",
                            color = TextMuted, fontSize = 12.sp
                        )
                    }
                }

                integrityReport?.let { report ->
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.size(18.dp)) {
                            if (report.isValid) AnimatedCheckmark(modifier = Modifier.size(18.dp))
                            else AnimatedXMark(modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (report.isValid) "Verified" else "Integrity check failed",
                                color = if (report.isValid) ColorSuccess else ColorError,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Text(report.message, color = TextMuted, fontSize = 12.sp)
                            Text(
                                "${report.entryCount} ledger ${if (report.entryCount == 1) "entry" else "entries"} checked",
                                color = TextDisabled, fontSize = 11.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                OutlineButton(
                    text = if (integrityReport == null) "Verify Now" else "Re-Verify",
                    onClick = { viewModel.verifyLedgerIntegrity() },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(20.dp))

            // Logout
            OutlineButton(text = "Sign Out", onClick = onLogout, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(8.dp))
            Text("NFC Pay v1.0.0  ·  DESFire EV2 Security", color = TextDisabled, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

private data class ProfileMenuEntry(
    val icon: ImageVector,
    val label: String
)

@Composable
private fun KycBadge(level: Int) {
    val color = when (level) {
        1 -> ColorPending
        2 -> ColorInfo
        else -> ColorSuccess
    }
    Box(
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(color.copy(0.15f)).padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text("KYC Level $level", color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ProfileStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, level = GlassLevel.LIGHT, cornerRadius = 16.dp, contentPadding = PaddingValues(14.dp)) {
        Text(value, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(Modifier.height(2.dp))
        Text(label, color = TextMuted, fontSize = 11.sp)
    }
}

@Composable
private fun ProfileMenuItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(0.06f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(label, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, null, tint = TextDisabled, modifier = Modifier.size(18.dp))
    }
}
