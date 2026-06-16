package com.nfcpay.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.nfcpay.app.ui.components.*
import com.nfcpay.app.ui.theme.*
import com.nfcpay.app.viewmodel.AppViewModel
import kotlinx.coroutines.delay

@Composable
fun QrScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val appState by viewModel.uiState.collectAsStateWithLifecycle()
    val qrState  by viewModel.qrState.collectAsStateWithLifecycle()

    var secondsLeft by remember { mutableIntStateOf(60) }
    var isExpired   by remember { mutableStateOf(false) }

    LaunchedEffect(qrState.expiresAt) {
        if (qrState.expiresAt == 0L) return@LaunchedEffect
        secondsLeft = 60
        isExpired = false
        while (secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
        isExpired = true
    }

    LaunchedEffect(Unit) {
        viewModel.generateQrCode()
    }

    val qrBitmap = remember(qrState.payload) {
        if (qrState.payload.isNotEmpty()) generateQrBitmap(qrState.payload) else null
    }

    val expiryAlpha by animateFloatAsState(
        targetValue = if (isExpired) 0.4f else 1f,
        animationSpec = tween(300),
        label = "expiry_alpha"
    )
    val timerColor = when {
        isExpired -> ColorError
        secondsLeft < 15 -> ColorPending
        else -> ColorSuccess
    }

    Scaffold(
        containerColor = DeepBackground,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(icon = { Icon(Icons.Default.ArrowBack, null, tint = TextPrimary, modifier = Modifier.size(20.dp)) }, onClick = onBack)
                Spacer(Modifier.width(16.dp))
                Text("QR Code", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            // User info
            Text(
                text = "Payment ID: ${appState.user.paymentId}",
                color = TextMuted,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(32.dp))

            // QR card
            GlassCard(
                level = GlassLevel.MEDIUM,
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(28.dp),
                modifier = Modifier.alpha(expiryAlpha)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (qrBitmap != null && !isExpired) {
                        // QR code with white background
                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .padding(12.dp)
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Payment QR Code",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else if (isExpired) {
                        Box(
                            modifier = Modifier.size(220.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(0.04f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Expired", color = ColorError, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Spacer(Modifier.height(8.dp))
                                Text("Tap refresh to generate a new code", color = TextMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
                            }
                        }
                    } else {
                        Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(36.dp))
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Timer
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isExpired) "Expired" else "Expires in",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                        if (!isExpired) {
                            Spacer(Modifier.width(6.dp))
                            // Timer arc
                            TimerCircle(
                                progress = secondsLeft / 60f,
                                color = timerColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${secondsLeft}s",
                                color = timerColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Scan this QR code to pay you",
                        color = TextMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // Action buttons
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlineButton(
                    text = "↺  Refresh",
                    onClick = {
                        isExpired = false
                        secondsLeft = 60
                        viewModel.generateQrCode()
                    },
                    modifier = Modifier.weight(1f)
                )
                MorphingButton(
                    text = "Share",
                    onClick = { /* Share intent */ },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(28.dp))

            // Note
            GlassCard(level = GlassLevel.LIGHT, cornerRadius = 14.dp, contentPadding = PaddingValues(16.dp)) {
                Text(
                    "This QR code is unique and valid for 60 seconds only. A new encrypted code is generated on each refresh.",
                    color = TextMuted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

// ── QR Generator ──────────────────────────────────────────────────────────────
private fun generateQrBitmap(content: String, size: Int = 512): Bitmap {
    val hints = mapOf(EncodeHintType.MARGIN to 1, EncodeHintType.CHARACTER_SET to "UTF-8")
    val writer = QRCodeWriter()
    val matrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size, hints)
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val black = android.graphics.Color.BLACK
    val white = android.graphics.Color.WHITE
    for (x in 0 until size) {
        for (y in 0 until size) {
            bmp.setPixel(x, y, if (matrix.get(x, y)) black else white)
        }
    }
    return bmp
}

// ── Countdown arc ─────────────────────────────────────────────────────────────
@Composable
private fun TimerCircle(progress: Float, color: Color, modifier: Modifier = Modifier) {
    val animatedProgress by animateFloatAsState(targetValue = progress, animationSpec = tween(500), label = "timer_arc")
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
        drawArc(color = color.copy(alpha = 0.2f), startAngle = -90f, sweepAngle = 360f, useCenter = false, style = stroke)
        drawArc(color = color, startAngle = -90f, sweepAngle = 360f * animatedProgress, useCenter = false, style = stroke)
    }
}
