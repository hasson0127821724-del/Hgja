package com.nfcpay.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nfcpay.app.ui.theme.*
import kotlin.math.min

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay – Animation Component Library
// ─────────────────────────────────────────────────────────────────────────────

// ── NFC Ripple Rings (3 staggered waves) ─────────────────────────────────────
@Composable
fun NfcRipples(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    active: Boolean = true,
    ringCount: Int = 3
) {
    val infiniteTransition = rememberInfiniteTransition(label = "nfc_ripples")
    val periodMs = 2000

    val alphas = List(ringCount) { index ->
        infiniteTransition.animateFloat(
            initialValue = 0.6f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = periodMs,
                    delayMillis = index * (periodMs / ringCount),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "ripple_alpha_$index"
        )
    }

    val scales = List(ringCount) { index ->
        infiniteTransition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = periodMs,
                    delayMillis = index * (periodMs / ringCount),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "ripple_scale_$index"
        )
    }

    Canvas(modifier = modifier) {
        if (!active) return@Canvas
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxRadius = min(size.width, size.height) * 0.48f

        for (i in 0 until ringCount) {
            val radius = maxRadius * scales[i].value
            drawCircle(
                color = color.copy(alpha = alphas[i].value),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

// ── NFC Scan Line (moving horizontal line) ────────────────────────────────────
@Composable
fun NfcScanLine(
    modifier: Modifier = Modifier,
    color: Color = Color.White.copy(alpha = 0.6f)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_y"
    )

    Canvas(modifier = modifier) {
        val y = size.height * progress
        drawLine(
            color = color,
            start = Offset(size.width * 0.1f, y),
            end = Offset(size.width * 0.9f, y),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Glow below the line
        drawLine(
            color = color.copy(alpha = 0.15f),
            start = Offset(0f, y + 4.dp.toPx()),
            end = Offset(size.width, y + 4.dp.toPx()),
            strokeWidth = 6.dp.toPx()
        )
    }
}

// ── NFC Chip Shimmer (diagonal gold shimmer) ──────────────────────────────────
@Composable
fun ChipShimmer(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "chip_shimmer")
    val progress by infiniteTransition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    Canvas(modifier = modifier) {
        val shimmerWidth = size.width * 0.3f
        val x = size.width * progress
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    ChipGoldLight.copy(alpha = 0.4f),
                    Color.Transparent
                ),
                start = Offset(x - shimmerWidth, 0f),
                end = Offset(x + shimmerWidth, size.height)
            )
        )
    }
}

// ── Success Checkmark (animated draw) ────────────────────────────────────────
@Composable
fun AnimatedCheckmark(
    modifier: Modifier = Modifier,
    color: Color = ColorSuccess,
    strokeWidth: Dp = 3.dp
) {
    var triggered by remember { mutableStateOf(false) }
    val progress by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "checkmark"
    )

    LaunchedEffect(Unit) { triggered = true }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r  = min(size.width, size.height) * 0.4f

        // Circle background
        drawCircle(
            color = color.copy(alpha = 0.15f),
            radius = r * 1.2f,
            center = Offset(cx, cy)
        )

        // Circle outline
        drawCircle(
            color = color,
            radius = r * 1.2f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx())
        )

        // Checkmark path (two segments)
        if (progress > 0f) {
            val p1x = cx - r * 0.45f
            val p1y = cy
            val p2x = cx - r * 0.05f
            val p2y = cy + r * 0.4f
            val p3x = cx + r * 0.55f
            val p3y = cy - r * 0.35f

            val path = Path()
            if (progress <= 0.5f) {
                val t = progress / 0.5f
                path.moveTo(p1x, p1y)
                path.lineTo(p1x + (p2x - p1x) * t, p1y + (p2y - p1y) * t)
            } else {
                val t = (progress - 0.5f) / 0.5f
                path.moveTo(p1x, p1y)
                path.lineTo(p2x, p2y)
                path.lineTo(p2x + (p3x - p2x) * t, p2y + (p3y - p2y) * t)
            }

            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = strokeWidth.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

// ── Error X mark (shake animation handled outside) ───────────────────────────
@Composable
fun AnimatedXMark(
    modifier: Modifier = Modifier,
    color: Color = ColorError
) {
    var triggered by remember { mutableStateOf(false) }
    val progress by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = tween(400, easing = FastOutSlowInEasing),
        label = "xmark"
    )
    LaunchedEffect(Unit) { triggered = true }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r  = min(size.width, size.height) * 0.4f

        drawCircle(
            color = color.copy(alpha = 0.15f),
            radius = r * 1.2f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = color,
            radius = r * 1.2f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx())
        )

        if (progress > 0f) {
            val offset = r * 0.45f * progress
            val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            drawLine(color, Offset(cx - offset, cy - offset), Offset(cx + offset, cy + offset), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(cx + offset, cy - offset), Offset(cx - offset, cy + offset), stroke.width, StrokeCap.Round)
        }
    }
}

// ── Diagonal shimmer (for cards / skeleton loading) ──────────────────────────
@Composable
fun DiagonalShimmer(
    modifier: Modifier = Modifier,
    baseColor: Color = Color.White.copy(alpha = 0.04f),
    shimmerColor: Color = Color.White.copy(alpha = 0.10f)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "diag_shimmer")
    val progress by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "diag_progress"
    )

    Canvas(modifier = modifier.alpha(1f)) {
        drawRect(color = baseColor)
        val start = Offset(size.width * progress - size.width * 0.3f, 0f)
        val end   = Offset(size.width * progress + size.width * 0.3f, size.height)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, shimmerColor, Color.Transparent),
                start = start, end = end
            )
        )
    }
}

// ── Balance mini line chart ────────────────────────────────────────────────────
@Composable
fun MiniLineChart(
    values: List<Double>,
    modifier: Modifier = Modifier,
    color: Color = Color.White.copy(alpha = 0.7f),
    fillAlpha: Float = 0.08f
) {
    var revealed by remember { mutableStateOf(false) }
    val revealProgress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "chart_reveal"
    )
    LaunchedEffect(Unit) { revealed = true }

    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas

        val min = values.min()
        val max = values.max()
        val range = (max - min).coerceAtLeast(1.0)
        val w = size.width
        val h = size.height
        val dotR = 3.dp.toPx()

        val points = values.mapIndexed { i, v ->
            val x = w * i.toFloat() / (values.size - 1)
            val y = h - h * ((v - min) / range).toFloat() * 0.85f - h * 0.05f
            Offset(x, y)
        }

        // Reveal: only draw up to revealProgress fraction of points
        val revealIndex = ((points.size - 1) * revealProgress).toInt().coerceAtMost(points.size - 1)
        val visiblePoints = points.take(revealIndex + 1)
        if (visiblePoints.size < 2) return@Canvas

        // Fill area
        val fillPath = Path().apply {
            moveTo(visiblePoints.first().x, h)
            visiblePoints.forEach { lineTo(it.x, it.y) }
            lineTo(visiblePoints.last().x, h)
            close()
        }
        drawPath(
            fillPath,
            Brush.verticalGradient(
                colors = listOf(color.copy(alpha = fillAlpha), Color.Transparent),
                startY = 0f, endY = h
            )
        )

        // Line
        val linePath = Path().apply {
            moveTo(visiblePoints.first().x, visiblePoints.first().y)
            visiblePoints.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(linePath, color = color, style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Dots
        visiblePoints.forEach { pt ->
            drawCircle(color = color, radius = dotR, center = pt)
        }
    }
}

// ── Page indicator (horizontal lines) ────────────────────────────────────────
@Composable
fun PageIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { i ->
            val width by animateDpAsState(
                targetValue = if (i == currentPage) 40.dp else 8.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "indicator_width_$i"
            )
            val alpha by animateFloatAsState(
                targetValue = if (i == currentPage) 1f else 0.3f,
                animationSpec = tween(250),
                label = "indicator_alpha_$i"
            )
            Box(
                modifier = Modifier
                    .width(width)
                    .height(4.dp)
                    .alpha(alpha)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = Color.White,
                        cornerRadius = CornerRadius(4.dp.toPx())
                    )
                }
            }
        }
    }
}
