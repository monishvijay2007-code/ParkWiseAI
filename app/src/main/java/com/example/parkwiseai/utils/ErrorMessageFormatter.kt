package com.example.parkwiseai.utils

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

enum class ErrorContext {
    NEARBY_PARKING,
    BOOKING,
    PAYMENT,
    AUTH,
    VEHICLE,
    PERMIT,
    LOCATION,
    AI_ASSISTANT,
    GENERAL
}

/**
 * Principle 14 ("Say What's Wrong"): converts raw network/JSON/backend exceptions into
 * clear, helpful, actionable messages without exposing stack traces or class names.
 */
object ErrorMessageFormatter {

    private val technicalMarkers = listOf(
        "java.", "javax.", "okhttp", "retrofit", "gson", "json", "exception",
        "sockettimeout", "connectexception", "unknownhost", "sslhandshake",
        "failed to connect to", "unable to resolve host", "econnrefused",
        "unexpected end of stream", "http 5", "500 internal"
    )

    fun fromThrowable(t: Throwable, context: ErrorContext = ErrorContext.GENERAL): String {
        return when (t) {
            is UnknownHostException, is ConnectException -> offlineMessageFor(context)
            is SocketTimeoutException -> "The server took too long to respond. Please check your connection and try again."
            is IOException -> offlineMessageFor(context)
            else -> format(t.message, context)
        }
    }

    fun format(raw: String?, context: ErrorContext = ErrorContext.GENERAL): String {
        val text = raw?.trim().orEmpty()
        val lower = text.lowercase()

        if (text.isBlank() || lower == "error" || lower == "failed" || lower == "unknown error") {
            return fallbackFor(context)
        }
        if (lower.contains("401") || lower.contains("unauthorized") || lower.contains("token expired")) {
            return "Your session has expired. Please sign in again to continue."
        }
        if (lower.contains("already reserved") || lower.contains("slot") && lower.contains("taken") || lower.contains("409")) {
            return if (context == ErrorContext.VEHICLE) {
                "This vehicle registration number is already saved in your garage."
            } else {
                "This parking space has already been reserved. Please choose another space."
            }
        }
        if (lower.contains("registration") || lower.contains("plate") && lower.contains("invalid")) {
            return "Enter a valid vehicle registration number (for example, TN 01 AB 1234)."
        }
        if (lower.contains("location") && (lower.contains("disabled") || lower.contains("permission") || lower.contains("unavailable"))) {
            return "Location access is disabled. Enable location or search for a destination manually."
        }
        if (lower.contains("payment") && (lower.contains("declined") || lower.contains("failed"))) {
            return text.takeIf { isCleanUserMessage(it) }
                ?: "Payment could not be completed. Please try again or pick another payment method."
        }
        if (lower.contains("invalid input")) {
            return fallbackFor(context)
        }
        if (technicalMarkers.any { lower.contains(it) }) {
            return offlineMessageFor(context)
        }
        return text
    }

    private fun isCleanUserMessage(msg: String): Boolean {
        val lower = msg.lowercase()
        return technicalMarkers.none { lower.contains(it) } && msg.length <= 180
    }

    private fun offlineMessageFor(context: ErrorContext): String = when (context) {
        ErrorContext.NEARBY_PARKING ->
            "Unable to load nearby parking. Check your internet connection and try again."
        ErrorContext.BOOKING ->
            "Unable to complete your booking right now. Check your connection and try again."
        ErrorContext.PAYMENT ->
            "Could not reach the payment service. No charge was confirmed — please retry once connected."
        ErrorContext.AUTH ->
            "Cannot reach ParkWise sign-in servers. Check your connection or switch to Demo Mode."
        ErrorContext.VEHICLE ->
            "Unable to sync your garage right now. Check your internet connection and try again."
        ErrorContext.PERMIT ->
            "Unable to refresh your digital permits. Showing cached passes until you reconnect."
        ErrorContext.LOCATION ->
            "Location access is disabled. Enable location or search for a destination manually."
        ErrorContext.AI_ASSISTANT ->
            "Assistant is offline right now. Check your connection and ask again in a moment."
        ErrorContext.GENERAL ->
            "Something went wrong connecting to ParkWise. Check your internet connection and try again."
    }

    private fun fallbackFor(context: ErrorContext): String = when (context) {
        ErrorContext.NEARBY_PARKING ->
            "Unable to load nearby parking. Please try again."
        ErrorContext.BOOKING ->
            "This parking space could not be booked. Please choose another space or try again."
        ErrorContext.PAYMENT ->
            "Payment could not be processed. Please retry or choose another payment method."
        ErrorContext.AUTH ->
            "Please check your email, mobile number, and password, then try again."
        ErrorContext.VEHICLE ->
            "Enter a valid vehicle registration number and complete all required fields."
        ErrorContext.PERMIT ->
            "We could not load your permit right now. Please pull to refresh and try again."
        ErrorContext.LOCATION ->
            "Location access is disabled. Enable location or search for a destination manually."
        ErrorContext.AI_ASSISTANT ->
            "I could not process that request right now. Please try rephrasing your question."
        ErrorContext.GENERAL ->
            "Unable to complete this action. Please try again."
    }
}
