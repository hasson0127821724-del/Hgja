package com.nfcpay.app.ui.theme

import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────────────────────
// NFC Pay – Design System 2026 – Monochrome Liquid Glass Color Palette
// Philosophy: Absolute trust through simplicity and rigor
// ─────────────────────────────────────────────────────────────────────────────

// ── Backgrounds ──────────────────────────────────────────────────────────────
val DeepBackground    = Color(0xFF0A0A0A) // Deep Black – Main background
val MediumBackground  = Color(0xFF111111) // Cards and secondary containers
val SurfaceBackground = Color(0xFF1A1A1A) // Buttons and interactive elements
val ElevatedSurface   = Color(0xFF222222) // Elevated elements

// ── Text (4 Levels) ──────────────────────────────────────────────────────────
val TextPrimary   = Color(0xFFFFFFFF) // Headings, balances, main data
val TextSecondary = Color(0xFFE5E5E5) // Secondary descriptive texts
val TextMuted     = Color(0xFFA3A3A3) // Hints, dates, notes
val TextDisabled  = Color(0xFF555555) // Disabled elements

// ── Status Colors (Money) ─────────────────────────────────────────────────────
val ColorSuccess   = Color(0xFF22C55E) // Accepted, profit, success, incoming
val ColorError     = Color(0xFFEF4444) // Rejected, error, outgoing, loss
val ColorPending   = Color(0xFFF59E0B) // Pending, warning, waiting
val ColorScheduled = Color(0xFF3B82F6) // Scheduled, future, info
val ColorEscrow    = Color(0xFF8B5CF6) // Escrow, reserved
val ColorInfo      = Color(0xFF06B6D4) // Info, general notification

// ── Glass Overlays (opacity-based) ───────────────────────────────────────────
val GlassLight  = Color(0x08FFFFFF) // 03% white – dividers, footer
val GlassMedium = Color(0x0DFFFFFF) // 05% white – main cards
val GlassHeavy  = Color(0x12FFFFFF) // 07% white – modals, sheets

// ── Borders ───────────────────────────────────────────────────────────────────
val BorderSubtle  = Color(0x0DFFFFFF) // 5%  – light dividers
val BorderDefault = Color(0x14FFFFFF) // 8%  – standard borders
val BorderStrong  = Color(0x26FFFFFF) // 15% – prominent borders
val BorderGlow    = Color(0x40FFFFFF) // 25% – glowing focus borders

// ── Chip Gold (NFC card chip color) ──────────────────────────────────────────
val ChipGold      = Color(0xFFD4A843)
val ChipGoldLight = Color(0xFFE8C96A)

// ── Pure references ───────────────────────────────────────────────────────────
val PureBlack = Color(0xFF000000)
val PureWhite = Color(0xFFFFFFFF)
