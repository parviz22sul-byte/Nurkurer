package com.rork.app.ui

import androidx.compose.ui.graphics.Color
import com.rork.app.model.OrderStatus
import com.rork.app.model.Tariff
import com.rork.app.model.VerificationStatus
import com.rork.app.ui.theme.Brand
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern

/**
 * Detects phone-number-like digit sequences in free-text fields.
 *
 * Matches:
 * - 5+ consecutive digits (e.g. "992777003", "1234567")
 * - digit groups separated by spaces/dashes/parens totalling 7+ digits
 *   (e.g. "+992 77 700 39 55", "(992) 777-00-39")
 *
 * Short numbers like weights ("2 кг", "3.5") or prices are NOT flagged
 * because they contain fewer than 5 consecutive digits.
 */
private val PHONE_LIKE_PATTERN: Pattern = Pattern.compile(
    "\\d(?:[\\s\\-().]?\\d){6,}"
)

private val LONG_DIGIT_RUN: Pattern = Pattern.compile("\\d{5,}")

fun containsPhoneNumber(text: String): Boolean {
    if (text.isBlank()) return false
    return PHONE_LIKE_PATTERN.matcher(text).find() ||
        LONG_DIGIT_RUN.matcher(text).find()
}

fun OrderStatus.labelKey(): String = when (this) {
    OrderStatus.SEARCHING -> "status_searching"
    OrderStatus.FOUND -> "status_found"
    OrderStatus.GOING -> "status_going"
    OrderStatus.PICKED_UP -> "status_picked_up"
    OrderStatus.IN_TRANSIT -> "status_in_transit"
    OrderStatus.DELIVERED -> "status_delivered"
    OrderStatus.COMPLETED -> "status_completed"
    OrderStatus.CANCELLED -> "status_cancelled"
}

fun OrderStatus.color(): Color = when (this) {
    OrderStatus.SEARCHING -> Brand.Info
    OrderStatus.FOUND, OrderStatus.GOING -> Brand.Blue
    OrderStatus.PICKED_UP, OrderStatus.IN_TRANSIT -> Brand.Cyan
    OrderStatus.DELIVERED, OrderStatus.COMPLETED -> Brand.Success
    OrderStatus.CANCELLED -> Brand.Danger
}

fun VerificationStatus.labelKey(): String = when (this) {
    VerificationStatus.NOT_STARTED -> "verif_not_started"
    VerificationStatus.PENDING -> "verif_pending"
    VerificationStatus.APPROVED -> "verif_approved"
    VerificationStatus.REJECTED -> "verif_rejected"
}

fun VerificationStatus.color(): Color = when (this) {
    VerificationStatus.NOT_STARTED -> Brand.InkMuted
    VerificationStatus.PENDING -> Brand.Warning
    VerificationStatus.APPROVED -> Brand.Success
    VerificationStatus.REJECTED -> Brand.Danger
}

fun Tariff.labelKey(): String = if (this == Tariff.WALK) "tariff_walk" else "tariff_auto"

fun formatDate(ts: Long): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(ts))

fun formatMoney(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

/** Ensures a phone number starts with the +992 (Tajikistan) prefix. */
fun ensurePhonePrefix(phone: String?): String {
    val p = (phone ?: "").trim()
    return when {
        p.startsWith("+992") -> p
        p.isEmpty() -> "+992"
        else -> {
            val digits = p.filter { it.isDigit() }
            if (digits.startsWith("992")) "+992" + digits.drop(3)
            else "+992$digits"
        }
    }
}

fun formatRelativeTime(ts: Long): String {
    val diff = System.currentTimeMillis() - ts
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    return when {
        seconds < 60 -> "Только что"
        minutes < 60 -> "$minutes мин. назад"
        hours < 24 -> "$hours ч. назад"
        else -> formatDate(ts)
    }
}
