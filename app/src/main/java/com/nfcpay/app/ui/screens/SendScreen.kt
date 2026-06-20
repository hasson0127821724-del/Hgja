package com.nfcpay.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nfcpay.app.data.models.Recipient
import com.nfcpay.app.ui.components.*
import com.nfcpay.app.ui.theme.*
import com.nfcpay.app.viewmodel.AppViewModel
import com.nfcpay.app.viewmodel.SendStep
import kotlinx.coroutines.delay

@Composable
fun SendScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onSuccess: () -> Unit
) {
    val state   by viewModel.sendState.collectAsStateWithLifecycle()
    val appState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isComplete) {
        if (state.isComplete) {
            delay(1200)
            viewModel.resetSend()
            onSuccess()
        }
    }

    Scaffold(
        containerColor = DeepBackground,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    icon = { Icon(Icons.Default.ArrowBack, null, tint = TextPrimary, modifier = Modifier.size(20.dp)) },
                    onClick = { viewModel.resetSend(); onBack() }
                )
                Spacer(Modifier.width(16.dp))
                Text("Send Money", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AnimatedContent(
                targetState = state.step,
                transitionSpec = {
                    slideInHorizontally { it } + fadeIn(tween(300)) togetherWith
                    slideOutHorizontally { -it } + fadeOut(tween(200))
                },
                label = "send_step"
            ) { step ->
                when (step) {
                    SendStep.RECIPIENT -> RecipientStep(
                        recipientId  = state.recipientId,
                        isVerifying  = state.isVerifying,
                        error        = state.error,
                        onIdChange   = { viewModel.updateSendId(it) },
                        onVerify     = { viewModel.verifyRecipient() }
                    )
                    SendStep.AMOUNT -> AmountStep(
                        recipient     = state.recipient,
                        amountInput   = state.amountInput,
                        available     = appState.activeWallet.balance,
                        currency      = appState.activeWallet.currency,
                        isSending     = state.isSending,
                        isComplete    = state.isComplete,
                        error         = state.error,
                        onDigit       = { viewModel.appendAmountDigit(it) },
                        onDelete      = { viewModel.deleteAmountDigit() },
                        onSend        = { viewModel.executeSend() },
                        onEditRecipient = { viewModel.editRecipient() }
                    )
                }
            }
        }
    }
}

// ── Step 1: Recipient ID ─────────────────────────────────────────────────────
@Composable
private fun RecipientStep(
    recipientId: String,
    isVerifying: Boolean,
    error: String?,
    onIdChange: (String) -> Unit,
    onVerify: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(32.dp))

        Text("Who are you sending to?", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text("Enter their 6-digit payment ID", color = TextMuted, fontSize = 14.sp, textAlign = TextAlign.Center)

        Spacer(Modifier.height(48.dp))

        // 6-digit boxes
        SixDigitInput(
            value = recipientId,
            onValueChange = onIdChange
        )

        Spacer(Modifier.height(8.dp))

        AnimatedVisibility(error != null) {
            Text(error ?: "", color = ColorError, fontSize = 13.sp, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(40.dp))

        MorphingButton(
            text = "Verify Recipient",
            onClick = onVerify,
            state = if (isVerifying) ButtonState.LOADING else ButtonState.IDLE,
            enabled = recipientId.length == 6 && !isVerifying,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ── 6-Digit visual input ──────────────────────────────────────────────────────
@Composable
private fun SixDigitInput(value: String, onValueChange: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(6) { i ->
            val char = value.getOrNull(i)?.toString() ?: ""
            val isCurrent = i == value.length
            val borderAlpha by animateFloatAsState(
                targetValue = if (isCurrent) 0.35f else if (char.isNotEmpty()) 0.12f else 0.06f,
                animationSpec = tween(200), label = "digit_border"
            )

            Box(
                modifier = Modifier
                    .size(width = 42.dp, height = 54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = if (char.isNotEmpty()) 0.06f else 0.03f))
                    .border(1.5.dp, Color.White.copy(alpha = borderAlpha), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (char.isNotEmpty()) {
                    Text(char, color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                } else if (isCurrent) {
                    // Blinking cursor
                    val cursorAlpha by rememberInfiniteTransition(label = "cursor").animateFloat(
                        initialValue = 1f, targetValue = 0f,
                        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "c_alpha"
                    )
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(24.dp)
                            .background(Color.White.copy(cursorAlpha))
                    )
                }
            }
        }
    }

    // Hidden capture field
    BasicTextField(
        value = value,
        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) onValueChange(it) },
        modifier = Modifier.size(0.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
    )
}

// ── Step 2: Amount & Send ─────────────────────────────────────────────────────
@Composable
private fun AmountStep(
    recipient: Recipient?,
    amountInput: String,
    available: Double,
    currency: String,
    isSending: Boolean,
    isComplete: Boolean,
    error: String?,
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onSend: () -> Unit,
    onEditRecipient: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))

        // Recipient confirmed card
        if (recipient != null) {
            RecipientConfirmedCard(recipient = recipient, onEdit = onEditRecipient)
        }

        Spacer(Modifier.height(32.dp))

        // Amount display
        val displayAmount = if (amountInput.isEmpty()) "0.00" else amountInput
        val amountScale by animateFloatAsState(
            targetValue = if (amountInput.isNotEmpty()) 1f else 0.95f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "amt_scale"
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.scale(amountScale)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(currency, color = TextMuted, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.width(6.dp))
                Text(displayAmount, color = if (error != null) ColorError else TextPrimary, fontSize = 40.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
            Text("Available: $currency ${"%.2f".format(available)}", color = TextMuted, fontSize = 12.sp)
            AnimatedVisibility(error != null) {
                Text(error ?: "", color = ColorError, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(32.dp))

        // Custom numpad
        Numpad(
            onDigit = { d ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDigit(d)
            },
            onDelete = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onDelete() },
            onDecimal = { onDigit(".") }
        )

        Spacer(Modifier.height(24.dp))

        MorphingButton(
            text = "Send  $currency ${amountInput.ifEmpty { "0.00" }}",
            onClick = onSend,
            state = when {
                isComplete -> ButtonState.SUCCESS
                isSending  -> ButtonState.LOADING
                else       -> ButtonState.IDLE
            },
            enabled = amountInput.isNotEmpty() && amountInput.toDoubleOrNull().let { it != null && it > 0 } && error == null && !isSending,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ── Recipient confirmed badge ─────────────────────────────────────────────────
@Composable
private fun RecipientConfirmedCard(
    recipient: Recipient,
    onEdit: () -> Unit
) {
    val scale by animateFloatAsState(targetValue = 1f, animationSpec = spring(stiffness = Spring.StiffnessLow), label = "r_scale")

    GlassRow(
        level = GlassLevel.MEDIUM,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        modifier = Modifier.fillMaxWidth().scale(scale)
    ) {
        // Avatar
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Text(recipient.maskedName.first().toString(), color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text("ID: ${recipient.paymentId}", color = TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
            Text("${recipient.maskedName}  ·  ${recipient.maskedPhone}", color = TextMuted, fontSize = 12.sp)
        }

        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, null, tint = TextMuted, modifier = Modifier.size(18.dp))
        }
    }
}

// ── Numpad ────────────────────────────────────────────────────────────────────
@Composable
private fun Numpad(
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onDecimal: () -> Unit
) {
    val keys = listOf(
        listOf("1","2","3"),
        listOf("4","5","6"),
        listOf("7","8","9"),
        listOf(".","0","⌫")
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        keys.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { key ->
                    NumpadKey(
                        label = key,
                        onClick = {
                            when (key) {
                                "⌫" -> onDelete()
                                "." -> onDecimal()
                                else -> onDigit(key)
                            }
                        }
                    )
                }
            }
        }
    }
}
