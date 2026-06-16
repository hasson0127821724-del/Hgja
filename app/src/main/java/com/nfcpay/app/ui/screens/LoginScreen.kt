package com.nfcpay.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nfcpay.app.ui.components.*
import com.nfcpay.app.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    var email    by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var appeared by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        delay(80)
        appeared = true
    }

    val cardAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(400),
        label = "card_alpha"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.96f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_scale"
    )

    fun doLogin() {
        focusManager.clearFocus()
        isLoading = true
    }

    // Simulate login
    LaunchedEffect(isLoading) {
        if (isLoading) {
            delay(1800)
            onLoginSuccess()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBackground),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .alpha(cardAlpha)
                .scale(cardScale),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Logo
            Text(
                text = "NFC Pay",
                color = TextPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Welcome back",
                color = TextMuted,
                fontSize = 15.sp
            )

            Spacer(Modifier.height(40.dp))

            // Glass card
            GlassCard(
                level = GlassLevel.MEDIUM,
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(24.dp)
            ) {
                // Email
                GlassTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Email",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    )
                )

                Spacer(Modifier.height(14.dp))

                // Password
                GlassTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Password",
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { doLogin() }),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null,
                                tint = TextMuted
                            )
                        }
                    }
                )

                Spacer(Modifier.height(8.dp))

                // Forgot password
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    TextButton(onClick = {}) {
                        Text("Forgot Password?", color = TextMuted, fontSize = 13.sp)
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Login button
                MorphingButton(
                    text = "Sign In",
                    onClick = { doLogin() },
                    state = if (isLoading) ButtonState.LOADING else ButtonState.IDLE,
                    enabled = email.isNotBlank() && password.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(16.dp))

                GlassDivider(alpha = 0.06f)

                Spacer(Modifier.height(16.dp))

                // Biometric login
                OutlineButton(
                    text = "  Biometric Login",
                    onClick = { doLogin() },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(24.dp))

            // Create account
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Don't have an account?", color = TextMuted, fontSize = 14.sp)
                TextButton(onClick = {}) {
                    Text("Create Account", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
        }
    }
}

// ── Reusable glass text field ─────────────────────────────────────────────────
@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true
) {
    var focused by remember { mutableStateOf(false) }
    val borderAlpha by animateFloatAsState(
        targetValue = if (focused) 0.25f else 0.08f,
        animationSpec = tween(200),
        label = "field_border"
    )

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = if (focused) TextSecondary else TextMuted, fontSize = 13.sp) },
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused },
        enabled = enabled,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        trailingIcon = trailingIcon,
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor   = Color.White.copy(alpha = borderAlpha),
            unfocusedBorderColor = Color.White.copy(alpha = 0.08f),
            focusedContainerColor   = Color.White.copy(alpha = 0.04f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.02f),
            focusedTextColor   = TextPrimary,
            unfocusedTextColor = TextSecondary,
            cursorColor        = TextPrimary,
            focusedLabelColor   = TextSecondary,
            unfocusedLabelColor = TextMuted
        ),
        shape = RoundedCornerShape(14.dp)
    )
}
