package com.nfcpay.app.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nfcpay.app.ui.theme.*

// ─────────────────────────────────────────────────────────────────────────────
// MorphingButton – Primary CTA button for NFC Pay
// States: IDLE → LOADING → SUCCESS/ERROR
// ─────────────────────────────────────────────────────────────────────────────

enum class ButtonState { IDLE, LOADING, SUCCESS, ERROR }

@Composable
fun MorphingButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: ButtonState = ButtonState.IDLE,
    enabled: Boolean = true,
    height: Dp = 56.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "button_scale"
    )

    val bgColor by animateColorAsState(
        targetValue = when {
            !enabled         -> Color.White.copy(alpha = 0.1f)
            state == ButtonState.SUCCESS -> ColorSuccess
            state == ButtonState.ERROR   -> ColorError
            else             -> Color.White
        },
        animationSpec = tween(300),
        label = "button_color"
    )

    val textColor by animateColorAsState(
        targetValue = when {
            !enabled -> TextDisabled
            state == ButtonState.SUCCESS || state == ButtonState.ERROR -> PureWhite
            else -> PureBlack
        },
        animationSpec = tween(300),
        label = "button_text_color"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = rememberRipple(color = PureBlack.copy(alpha = 0.1f)),
                enabled = enabled && state == ButtonState.IDLE,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = state,
            transitionSpec = {
                fadeIn(animationSpec = tween(200)) togetherWith
                fadeOut(animationSpec = tween(150))
            },
            label = "button_content"
        ) { btnState ->
            when (btnState) {
                ButtonState.LOADING -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = PureBlack,
                        strokeWidth = 2.5.dp
                    )
                }
                ButtonState.SUCCESS -> {
                    Text("✓  Done", color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
                ButtonState.ERROR -> {
                    Text("✗  Failed", color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
                ButtonState.IDLE -> {
                    Text(
                        text = text,
                        color = textColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

// ── Secondary / outline button ─────────────────────────────────────────────────
@Composable
fun OutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 52.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "outline_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, BorderDefault, RoundedCornerShape(14.dp))
            .background(GlassMedium)
            .clickable(
                interactionSource = interactionSource,
                indication = rememberRipple(color = Color.White.copy(alpha = 0.1f)),
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) TextPrimary else TextDisabled,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp
        )
    }
}

// ── Icon Action Button (small, circle) ───────────────────────────────────────
@Composable
fun GlassIconButton(
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "icon_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .clip(CircleShape)
            .background(GlassMedium)
            .border(1.dp, BorderDefault, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = rememberRipple(color = Color.White.copy(alpha = 0.1f), bounded = false),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}

// ── Numpad button ─────────────────────────────────────────────────────────────
@Composable
fun NumpadKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "numpad_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .size(width = 88.dp, height = 64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(GlassLight)
            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = rememberRipple(color = Color.White.copy(alpha = 0.08f)),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Normal
        )
    }
}
