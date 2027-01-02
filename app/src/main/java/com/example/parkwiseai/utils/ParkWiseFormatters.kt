package com.example.parkwiseai.utils

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Principle 7 ("Slash the Zeros"): readable numeric & currency formatting.
 * Removes unnecessary trailing ".00" decimals and leading zeros from ordinary display numbers
 * while never mutating stored identifiers, plates, OTP codes, permit IDs, or countdowns.
 */
object ParkWiseFormatters {

    fun formatInr(amount: Double): String {
        val rounded = (amount * 100.0).roundToInt() / 100.0
        val whole = rounded.toLong()
        return if (abs(rounded - whole) < 0.005) {
            "₹$whole"
        } else {
            String.format(Locale.US, "₹%.2f", rounded)
        }
    }

    fun formatInrPerHour(amount: Double): String = "${formatInr(amount)}/hr"

    fun formatDistanceKm(km: Double): String {
        if (km < 0.0) return "—"
        if (km < 1.0) {
            val meters = (km * 1000.0).roundToInt().coerceAtLeast(10)
            return "$meters m"
        }
        val rounded = (km * 10.0).roundToInt() / 10.0
        val whole = rounded.toInt()
        return if (abs(rounded - whole) < 0.05) {
            "$whole km"
        } else {
            String.format(Locale.US, "%.1f km", rounded)
        }
    }

    fun formatCount(count: Int, singular: String, plural: String = "${singular}s"): String {
        val safe = count.coerceAtLeast(0)
        return if (safe == 1) "$safe $singular" else "$safe $plural"
    }

    fun stripLeadingZeros(numericText: String): String {
        val trimmed = numericText.trim()
        if (trimmed.isEmpty() || !trimmed.all { it.isDigit() }) return numericText
        return trimmed.trimStart('0').ifEmpty { "0" }
    }
}
