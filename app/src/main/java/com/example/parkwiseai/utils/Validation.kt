package com.example.parkwiseai.utils

import java.util.Locale

object Validation {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    // Supports standard Indian plates (e.g., TN01AB1234, KA03EF7890, DL8CAF5031) and BH series (22BH1234AA)
    private val INDIAN_PLATE_REGEX = Regex(
        "^([A-Z]{2}[0-9]{1,2}[A-Z]{1,3}[0-9]{4}|[0-9]{2}BH[0-9]{4}[A-Z]{1,2})$"
    )

    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

    fun isValidPassword(password: String): Boolean = password.length >= 6

    fun isValidFullName(name: String): Boolean = name.trim().length >= 2

    fun normalizePlate(plate: String): String =
        plate.uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9]"), "")

    fun isValidIndianPlate(plate: String): Boolean {
        val normalized = normalizePlate(plate)
        return INDIAN_PLATE_REGEX.matches(normalized)
    }

    fun formatPlateForDisplay(plate: String): String {
        val n = normalizePlate(plate)
        if (n.length == 10 && n[0].isLetter() && n[1].isLetter()) {
            return "${n.substring(0, 2)} ${n.substring(2, 4)} ${n.substring(4, 6)} ${n.substring(6, 10)}"
        }
        return n
    }
}
