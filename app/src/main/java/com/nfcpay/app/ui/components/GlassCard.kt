package com.nfcpay.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nfcpay.app.ui.theme.*

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay Glass Components – Liquid Glass 2026 Design System
// Achieves glass look without blur (compatible with minSdk 26)
// ─────────────────────────────────────────────────────────────────────────────

enum class GlassLevel(val bgAlpha: Float, val borderAlpha: Float) {
    LIGHT(0.03f, 0.05f),   // glassLight  – dividers, footer
    MEDIUM(0.05f, 0.08f),  // glassMedium – main cards
    HEAVY(0.07f, 0.10f)    // glassHeavy  – modals, sheets
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    level: GlassLevel = GlassLevel.MEDIUM,
    cornerRadius: Dp = 20.dp,
    borderWidth: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val backgroundColor = Color.White.copy(alpha = level.bgAlpha)
    val borderColor = Color.White.copy(alpha = level.borderAlpha)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundColor)
            .border(
                width = borderWidth,
                color = borderColor,
                shape = RoundedCornerShape(cornerRadius)
            )
            .padding(contentPadding)
    ) {
        content()
    }
}

@Composable
fun GlassRow(
    modifier: Modifier = Modifier,
    level: GlassLevel = GlassLevel.MEDIUM,
    cornerRadius: Dp = 16.dp,
    borderWidth: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    content: @Composable RowScope.() -> Unit
) {
    val backgroundColor = Color.White.copy(alpha = level.bgAlpha)
    val borderColor = Color.White.copy(alpha = level.borderAlpha)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundColor)
            .border(
                width = borderWidth,
                color = borderColor,
                shape = RoundedCornerShape(cornerRadius)
            )
            .padding(contentPadding)
    ) {
        content()
    }
}

@Composable
fun GlassContainer(
    modifier: Modifier = Modifier,
    level: GlassLevel = GlassLevel.MEDIUM,
    cornerRadius: Dp = 20.dp,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val backgroundColor = Color.White.copy(alpha = level.bgAlpha)
    val borderColor = Color.White.copy(alpha = level.borderAlpha)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundColor)
            .border(
                width = borderWidth,
                color = borderColor,
                shape = RoundedCornerShape(cornerRadius)
            )
    ) {
        content()
    }
}

// ── Shimmer loading effect ─────────────────────────────────────────────────────
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.White.copy(alpha = 0.06f))
    )
}

// ── Glass Divider ─────────────────────────────────────────────────────────────
@Composable
fun GlassDivider(
    modifier: Modifier = Modifier,
    alpha: Float = 0.08f
) {
    HorizontalDivider(
        modifier = modifier,
        color = Color.White.copy(alpha = alpha),
        thickness = 0.5.dp
    )
}

// ── Vertical gradient overlay (for card bottom fade) ─────────────────────────
@Composable
fun BottomGradientOverlay(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        DeepBackground.copy(alpha = 0.8f),
                        DeepBackground
                    )
                )
            )
    )
}
