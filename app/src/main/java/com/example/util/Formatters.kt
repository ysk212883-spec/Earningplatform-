package com.example.util

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private val indianPhoneRegex = Regex("^[6-9][0-9]{9}$")
private val utrRegex = Regex("^[A-Z0-9]{10,22}$")
private val upiRegex = Regex("^[a-zA-Z0-9._\\-]{2,50}@[a-zA-Z]{2,30}$")

fun isValidIndianPhone(raw: String): Boolean = indianPhoneRegex.matches(raw.trim())

fun normalizeUtr(raw: String): String =
    raw.trim().uppercase(Locale.US).replace(Regex("\\s+"), "")

fun isValidUtrNumber(raw: String): Boolean = utrRegex.matches(normalizeUtr(raw))

fun isValidOptionalUpi(raw: String): Boolean {
    val trimmed = raw.trim()
    return trimmed.isEmpty() || upiRegex.matches(trimmed)
}

/**
 * Formats numbers using the Indian numbering system (e.g., 100000 -> "1,00,000").
 */
fun formatIndianNumber(value: Long): String {
    val isNegative = value < 0
    val s = kotlin.math.abs(value).toString()
    val formatted = if (s.length <= 3) {
        s
    } else {
        val lastThree = s.takeLast(3)
        val remaining = s.dropLast(3)
        val grouped = remaining.reversed().chunked(2).joinToString(",").reversed()
        "$grouped,$lastThree"
    }
    return if (isNegative) "-$formatted" else formatted
}

fun formatInr(amount: Long): String = "₹${formatIndianNumber(amount)}"

fun formatCredits(credits: Long): String = "${formatIndianNumber(credits)} CR"

fun formatTimestamp(ts: Timestamp?): String {
    val effective = ts ?: return "Just now"
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
    return sdf.format(effective.toDate())
}

fun formatDateShort(ts: Timestamp?): String {
    val effective = ts ?: return "Pending"
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
    return sdf.format(effective.toDate())
}

fun maskPhone(raw: String): String {
    val digits = raw.trim()
    return if (digits.length == 10) "+91 ${digits.take(2)}••••${digits.takeLast(4)}"
    else if (digits.isEmpty()) "Not added" else "+91 $digits"
}
