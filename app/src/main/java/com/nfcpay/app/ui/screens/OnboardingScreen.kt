package com.nfcpay.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nfcpay.app.ui.components.*
import com.nfcpay.app.ui.theme.*
import kotlin.math.min

private data class OnboardingPage(
    val title: String,
    val description: String,
    val icon: @Composable (Modifier) -> Unit
)

@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val pages = remember {
        listOf(
            OnboardingPage(
                title = "Tap. Pay. Done.",
                description = "Pay with your NFC card or phone in a single tap. No cash, no hassle, no waiting.",
                icon = { mod -> NfcIconAnim(mod) }
            ),
            OnboardingPage(
                title = "Your 6-Digit ID",
                description = "Send money instantly to anyone using their unique 6-digit payment ID. No card needed.",
                icon = { mod -> IdIconAnim(mod) }
            ),
            OnboardingPage(
                title = "Bank-Grade Security",
                description = "AES-256 hardware encryption, mutual authentication, and zero balance on chip. Your money is always safe.",
                icon = { mod -> ShieldIconAnim(mod) }
            )
        )
    }

    val pagerState = rememberPagerState { pages.size }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBackground)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            OnboardingPageContent(
                page = pages[pageIndex],
                modifier = Modifier.fillMaxSize()
            )
        }

        // Bottom controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 52.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PageIndicator(
                pageCount = pages.size,
                currentPage = pagerState.currentPage
            )

            Spacer(Modifier.height(32.dp))

            MorphingButton(
                text = if (pagerState.currentPage == pages.lastIndex) "Get Started" else "Next",
                onClick = onComplete,
                modifier = Modifier.fillMaxWidth()
            )

            if (pagerState.currentPage < pages.lastIndex) {
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = onComplete) {
                    Text("Skip", color = TextMuted, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun OnboardingPageContent(page: OnboardingPage, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.height(48.dp))

        // Icon
        page.icon(Modifier.size(140.dp))

        Spacer(Modifier.height(56.dp))

        Text(
            text = page.title,
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 34.sp,
            letterSpacing = (-0.5).sp
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = page.description,
            color = TextMuted,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        Spacer(Modifier.height(160.dp))
    }
}

// ── Page Icons ────────────────────────────────────────────────────────────────

@Composable
private fun NfcIconAnim(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "nfc_ob")
    val alpha1 by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "a1"
    )
    Canvas(modifier = modifier) {
        val cx = size.width / 2f; val cy = size.height / 2f
        val r = min(size.width, size.height) * 0.18f
        drawCircle(Color.White, r, Offset(cx, cy))
        listOf(0.36f to 1f, 0.52f to 0.6f, 0.68f to alpha1).forEach { (scale, a) ->
            drawCircle(Color.White.copy(a), r * scale, Offset(cx, cy), style = Stroke(3.dp.toPx()))
        }
    }
}

@Composable
private fun IdIconAnim(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "id_ob")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "cursor"
    )
    GlassContainer(
        modifier = modifier.padding(16.dp),
        level = GlassLevel.MEDIUM,
        cornerRadius = 16.dp
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(6) { i ->
                    Canvas(Modifier.size(width = 20.dp, height = 32.dp)) {
                        val r = CornerRadius(4.dp.toPx())
                        if (i < 5) {
                            drawRoundRect(Color.White, cornerRadius = r)
                        } else {
                            drawRoundRect(Color.White.copy(alpha = cursorAlpha), cornerRadius = r)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShieldIconAnim(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "shield_ob")
    val glow by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "shield_glow"
    )
    Canvas(modifier = modifier) {
        val cx = size.width / 2f; val cy = size.height / 2f
        val r = min(size.width, size.height) * 0.38f
        drawCircle(ColorSuccess.copy(alpha = glow * 0.15f), r * 1.3f, Offset(cx, cy))
        drawCircle(Color.White.copy(alpha = 0.08f), r, Offset(cx, cy))
        drawCircle(Color.White.copy(alpha = 0.12f), r, Offset(cx, cy), style = Stroke(3.dp.toPx()))
        val path = Path().apply {
            moveTo(cx - r * 0.35f, cy)
            lineTo(cx - r * 0.05f, cy + r * 0.35f)
            lineTo(cx + r * 0.45f, cy - r * 0.30f)
        }
        drawPath(path, ColorSuccess, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
