package com.nfcpay.app.wallet

import java.math.BigDecimal
import java.math.RoundingMode

// ─────────────────────────────────────────────────────────────────────────────
// Money – all real balance/ledger math happens in Long minor units (cents).
//
// Why: Double/Float currency arithmetic accumulates rounding error across many
// transactions (e.g. 0.1 + 0.2 != 0.3 in IEEE-754). A real ledger must never
// drift. The UI layer (existing screens, AppUiState) keeps using Double for
// display convenience — these helpers are the ONLY boundary where Double
// touches the persisted ledger, and the conversion is exact for amounts with
// at most 2 decimal places, which is all this app ever displays or accepts.
// ─────────────────────────────────────────────────────────────────────────────

private const val MINOR_UNITS_PER_MAJOR = 100L

/** Converts a UI-facing Double amount (e.g. 125.50) to exact minor units (12550). */
fun Double.toMinorUnits(): Long =
    BigDecimal(this.toString())
        .multiply(BigDecimal(MINOR_UNITS_PER_MAJOR))
        .setScale(0, RoundingMode.HALF_UP)
        .toLong()

/** Converts persisted minor units (12550) back to a UI-facing Double (125.50). */
fun Long.toMajorUnits(): Double =
    BigDecimal(this)
        .divide(BigDecimal(MINOR_UNITS_PER_MAJOR))
        .setScale(2, RoundingMode.HALF_UP)
        .toDouble()

/** Formats minor units directly as a "125.50" string without an intermediate Double. */
fun Long.toMajorUnitsString(): String =
    BigDecimal(this)
        .divide(BigDecimal(MINOR_UNITS_PER_MAJOR))
        .setScale(2, RoundingMode.HALF_UP)
        .toPlainString()

/** True if this minor-unit amount is positive (a valid payable/sendable amount). */
fun Long.isPositiveAmount(): Boolean = this > 0L
