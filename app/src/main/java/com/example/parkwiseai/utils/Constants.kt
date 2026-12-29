package com.example.parkwiseai.utils

import com.example.parkwiseai.BuildConfig

object Constants {
    const val DEFAULT_BASE_URL = BuildConfig.API_BASE_URL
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
