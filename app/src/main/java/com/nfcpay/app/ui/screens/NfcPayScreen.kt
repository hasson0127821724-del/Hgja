package com.nfcpay.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nfcpay.app.data.models.NfcCard
import com.nfcpay.app.ui.components.*
import com.nfcpay.app.ui.theme.*
import com.nfcpay.app.viewmodel.AppViewModel
import com.nfcpay.app.viewmodel.NfcStatus
import kotlin.math.min

@Composable
fun NfcPayScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val appState by viewModel.uiState.collectAsStateWithLifecycle()
    val nfcState by viewModel.nfcState.collectAsStateWithLifecycle()
    val haptic  = LocalHapticFeedback.current

    // Amount for demo
    var amountEntry by remember { mutableStateOf("50.00") }

    LaunchedEffect(nfcState.status) {
        when (nfcState.status) {
            NfcStatus.SUCCESS -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                kotlinx.coroutines.delay(300)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            NfcStatus.FAILED -> {
                repeat(3) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    kotlinx.coroutines.delay(150)
                }
            }
            else -> {}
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
                    onClick = { viewModel.resetNfc(); onBack() }
                )
                Spacer(Modifier.width(16.dp))
                Text("NFC Pay", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            // Amount at top
            AmountDisplay(
                amount = amountEntry,
                currency = appState.activeWallet.currency,
                status = nfcState.status
            )

            Spacer(Modifier.height(40.dp))

            // Virtual NFC card with animations
            Box(modifier = Modifier.size(width = 300.dp, height = 185.dp)) {
                // Ripples behind card
                if (nfcState.status == NfcStatus.WAITING || nfcState.status == NfcStatus.IDLE) {
                    NfcRipples(
                        modifier = Modifier.fillMaxSize(),
                        color = Color.White.copy(alpha = 0.3f),
                        active = true
                    )
                }
                // Card
                VirtualNfcCard(
                    card = appState.nfcCard,
                    status = nfcState.status,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(Modifier.height(32.dp))

            // Status label
            StatusLabel(status = nfcState.status, error = nfcState.error)

            Spacer(Modifier.height(40.dp))

            // Actions
            when (nfcState.status) {
                NfcStatus.IDLE, NfcStatus.WAITING -> {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MorphingButton(
                            text = "Start NFC Payment",
                            onClick = { viewModel.startNfcPayment(amountEntry.toDoubleOrNull() ?: 50.0) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        // Demo buttons
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlineButton(
                                text = "Simulate ✓",
                                onClick = { viewModel.simulateNfcSuccess() },
                                modifier = Modifier.weight(1f)
                            )
                            OutlineButton(
                                text = "Simulate ✗",
                                onClick = { viewModel.simulateNfcFailure() },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                NfcStatus.PROCESSING -> {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(32.dp))
                }
                NfcStatus.SUCCESS -> {
                    MorphingButton(
                        text = "Done",
                        onClick = { viewModel.resetNfc(); onBack() },
                        state = ButtonState.SUCCESS,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                NfcStatus.FAILED -> {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MorphingButton(text = "Try Again", onClick = { viewModel.retryNfc() }, state = ButtonState.ERROR, modifier = Modifier.fillMaxWidth())
                        OutlineButton(text = "Cancel", onClick = { viewModel.resetNfc(); onBack() }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Info note
            if (nfcState.status == NfcStatus.WAITING) {
                GlassCard(level = GlassLevel.LIGHT, cornerRadius = 14.dp, contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Hold your phone near the payment terminal to complete the transaction.",
                            color = TextMuted, fontSize = 12.sp, lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }
}

// ── Amount display ────────────────────────────────────────────────────────────
@Composable
private fun AmountDisplay(amount: String, currency: String, status: NfcStatus) {
    val color by animateColorAsState(
        targetValue = when (status) {
            NfcStatus.SUCCESS -> ColorSuccess
            NfcStatus.FAILED  -> ColorError
            else -> TextPrimary
        },
        animationSpec = tween(400),
        label = "amt_color"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Amount to Pay", color = TextMuted, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "$currency  $amount",
            color = color,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = (-0.5).sp
        )
    }
}

// ── Virtual NFC Card ──────────────────────────────────────────────────────────
@Composable
private fun VirtualNfcCard(card: NfcCard?, status: NfcStatus, modifier: Modifier = Modifier) {
    val shakeOffset by animateFloatAsState(
        targetValue = 0f,
        animationSpec = if (status == NfcStatus.FAILED)
            keyframes {
                durationMillis = 300
                0f at 0
                8f at 50
                (-8f) at 100
                8f at 150
                (-8f) at 200
                0f at 300
            }
        else spring(),
        label = "shake"
    )

    val cardScale by animateFloatAsState(
        targetValue = when (status) {
            NfcStatus.SUCCESS -> 0.94f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "card_scale"
    )

    val borderColor by animateColorAsState(
        targetValue = when (status) {
            NfcStatus.SUCCESS -> ColorSuccess.copy(alpha = 0.6f)
            NfcStatus.FAILED  -> ColorError.copy(alpha = 0.6f)
            NfcStatus.PROCESSING -> Color.White.copy(alpha = 0.3f)
            else -> Color.White.copy(alpha = 0.12f)
        },
        animationSpec = tween(300),
        label = "border_color"
    )

    Box(
        modifier = modifier
            .offset(x = shakeOffset.dp)
            .scale(cardScale)
            .size(width = 280.dp, height = 170.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF1C1C1E), Color(0xFF2C2C2E)),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .border(1.5.dp, borderColor, RoundedCornerShape(20.dp))
    ) {
        // Diagonal card gloss
        DiagonalShimmer(
            modifier = Modifier.fillMaxSize(),
            shimmerColor = Color.White.copy(alpha = 0.06f)
        )

        // Scan line (only when waiting)
        if (status == NfcStatus.WAITING || status == NfcStatus.IDLE) {
            NfcScanLine(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp))
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top row: chip + NFC icon
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                // Chip
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(ChipGold, ChipGoldLight, ChipGold),
                                start = Offset(0f, 0f),
                                end = Offset(40f, 30f)
                            )
                        )
                ) {
                    ChipShimmer(modifier = Modifier.fillMaxSize())
                }

                // NFC icon + state indicator
                when (status) {
                    NfcStatus.SUCCESS -> AnimatedCheckmark(modifier = Modifier.size(36.dp))
                    NfcStatus.FAILED  -> AnimatedXMark(modifier = Modifier.size(36.dp))
                    else -> Icon(Icons.Default.Nfc, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(28.dp))
                }
            }

            // Bottom row: card number + label
            Column {
                Text(
                    text = "•••• •••• •••• ${card?.lastFourDigits ?: "••••"}",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 15.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp
                )
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("NFC Pay", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Text(card?.cardType?.displayName ?: "DESFire EV2", color = Color.White.copy(alpha = 0.4f), fontSize = 10.sp)
                }
            }
        }
    }
}

// ── Status label with animation ───────────────────────────────────────────────
@Composable
private fun StatusLabel(status: NfcStatus, error: String?) {
    AnimatedContent(
        targetState = status,
        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(200)) },
        label = "status_label"
    ) { s ->
        val (text, color) = when (s) {
            NfcStatus.IDLE       -> "Ready" to TextDisabled
            NfcStatus.WAITING    -> "Hold near reader…" to TextMuted
            NfcStatus.PROCESSING -> "Processing payment…" to ColorPending
            NfcStatus.SUCCESS    -> "Payment Successful" to ColorSuccess
            NfcStatus.FAILED     -> (error ?: "Payment Failed") to ColorError
        }
        Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}
