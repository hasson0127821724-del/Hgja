package com.nfcpay.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay always uses dark theme – Monochrome Liquid Glass 2026
// ─────────────────────────────────────────────────────────────────────────────

private val NfcPayDarkColorScheme = darkColorScheme(
    // Primary = pure white (buttons, interactive)
    primary             = TextPrimary,
    onPrimary           = PureBlack,
    primaryContainer    = SurfaceBackground,
    onPrimaryContainer  = TextPrimary,

    // Secondary = muted white
    secondary             = TextMuted,
    onSecondary           = PureBlack,
    secondaryContainer    = ElevatedSurface,
    onSecondaryContainer  = TextSecondary,

    // Tertiary = accent (success green)
    tertiary             = ColorSuccess,
    onTertiary           = PureBlack,
    tertiaryContainer    = ColorSuccess.copy(alpha = 0.15f),
    onTertiaryContainer  = ColorSuccess,

    // Backgrounds
    background    = DeepBackground,
    onBackground  = TextPrimary,
    surface       = MediumBackground,
    onSurface     = TextPrimary,

    // Surface variants (glass cards)
    surfaceVariant     = GlassMedium,
    onSurfaceVariant   = TextMuted,
    surfaceTint        = TextPrimary,

    // Error
    error     = ColorError,
    onError   = PureBlack,
    errorContainer     = ColorError.copy(alpha = 0.15f),
    onErrorContainer   = ColorError,

    // Outlines (borders)
    outline      = BorderDefault,
    outlineVariant = BorderSubtle,

    // Inverse
    inverseSurface    = TextPrimary,
    inverseOnSurface  = DeepBackground,
    inversePrimary    = DeepBackground,

    // Scrim
    scrim = PureBlack.copy(alpha = 0.7f)
)

@Composable
fun NfcPayTheme(
    content: @Composable () -> Unit
) {
    // Always dark – financial app enforces dark mode
    val colorScheme = NfcPayDarkColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = DeepBackground.toArgb()
            window.navigationBarColor = DeepBackground.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = NfcPayTypography,
        content     = content
    )
}
