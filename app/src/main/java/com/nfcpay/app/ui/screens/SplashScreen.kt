package com.nfcpay.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nfcpay.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.min

@Composable
fun SplashScreen(onComplete: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    var exit    by remember { mutableStateOf(false) }

    val alpha by animateFloatAsState(
        targetValue = if (exit) 0f else if (visible) 1f else 0f,
        animationSpec = tween(600),
        label = "splash_alpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (exit) 1.08f else if (visible) 1f else 0.85f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "splash_scale"
    )

    LaunchedEffect(Unit) {
        delay(100)
        visible = true
        delay(2000)
        exit = true
        delay(600)
        onComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBackground),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .alpha(alpha)
                .scale(scale),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Animated NFC logo
            AnimatedNfcLogo(
                modifier = Modifier.size(96.dp)
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = "NFC Pay",
                color = TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Tap. Pay. Done.",
                color = TextMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun AnimatedNfcLogo(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "nfc_logo")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "logo_pulse"
    )

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = min(size.width, size.height) / 2f

        // Center dot
        drawCircle(color = Color.White, radius = maxR * 0.16f, center = Offset(cx, cy))

        // Ring 1 (close)
        drawCircle(
            color = Color.White,
            radius = maxR * 0.36f,
            center = Offset(cx, cy),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        // Ring 2 (medium)
        drawCircle(
            color = Color.White.copy(alpha = 0.6f),
            radius = maxR * 0.60f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // Ring 3 (outer – animates)
        drawCircle(
            color = Color.White.copy(alpha = (1f - pulse) * 0.4f),
            radius = maxR * (0.75f + 0.25f * pulse),
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
