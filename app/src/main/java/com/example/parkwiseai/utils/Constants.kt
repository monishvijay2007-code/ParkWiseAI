package com.example.parkwiseai.utils

import android.os.Build
import com.example.parkwiseai.BuildConfig

object Constants {
    const val DEFAULT_BASE_URL = BuildConfig.API_BASE_URL
    const val EMULATOR_BASE_URL = "http://10.0.2.2:5000/"
    const val LOCAL_USB_BASE_URL = "http://127.0.0.1:5000/"

    fun isEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT.orEmpty()
        val model = Build.MODEL.orEmpty()
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val brand = Build.BRAND.orEmpty()
        val device = Build.DEVICE.orEmpty()
        val product = Build.PRODUCT.orEmpty()
        val hardware = Build.HARDWARE.orEmpty()
        return fingerprint.startsWith("generic") ||
            fingerprint.startsWith("unknown") ||
            model.contains("google_sdk") ||
            model.contains("Emulator") ||
            model.contains("Android SDK built for x86") ||
            manufacturer.contains("Genymotion") ||
            (brand.startsWith("generic") && device.startsWith("generic")) ||
            product.contains("sdk") ||
            product.contains("emulator") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu")
    }

    /**
     * In debug builds, emulators reach the host via 10.0.2.2:5000 while physical USB devices
     * reach the host via 127.0.0.1:5000 (paired with `adb reverse tcp:5000 tcp:5000`).
     */
    fun defaultBaseUrl(): String {
        if (!BuildConfig.DEBUG) return DEFAULT_BASE_URL
        return if (isEmulator()) EMULATOR_BASE_URL else LOCAL_USB_BASE_URL
    }

    fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return defaultBaseUrl()
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "http://$trimmed"
        }
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }
    const val BOOKING_GRACE_PERIOD_MINUTES = 15
    const val QUEUE_OFFER_EXPIRY_MINUTES = 5
    const val HORIZONTAL_PADDING_DP = 22
    const val BUTTON_MIN_HEIGHT_DP = 54
    const val BUTTON_CORNER_RADIUS_DP = 16
    const val CARD_CORNER_RADIUS_DP = 20

    const val ROLE_DRIVER = "DRIVER"
    const val ROLE_OFFICER = "OFFICER"
    const val ROLE_ADMIN = "ADMIN"

    val VEHICLE_TYPES = listOf("Car", "Two-Wheeler", "SUV", "EV", "Emergency")
    val PERMIT_TYPES = listOf("Single Visit", "Daily", "Monthly")
    val PAYMENT_METHODS = listOf("UPI (Simulated)", "Debit/Credit Card (Simulated)", "ParkWise Wallet (Simulated)")
    val ISSUE_TYPES = listOf(
        "Slot Occupied by Another Vehicle",
        "QR Scanner / Gate Malfunction",
        "Damaged Barrier or Signage",
        "Overcharge / Billing Query",
        "Unauthorized Vehicle in Priority Slot",
        "Other"
    )
}
