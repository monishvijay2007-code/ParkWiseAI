package com.example.parkwiseai.utils

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeUtils {

    private val displayDateFormatter = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH)
    private val isoDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val isoDateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME
    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    private val time24Formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    fun todayDisplay(): String = LocalDate.now().format(displayDateFormatter)

    fun todayIso(): String = LocalDate.now().format(isoDateFormatter)

    fun formatIsoDate(isoDate: String): String = try {
        LocalDate.parse(isoDate.take(10), isoDateFormatter).format(displayDateFormatter)
    } catch (_: Exception) {
        isoDate
    }

    fun formatTime24To12(time24: String): String = try {
        LocalTime.parse(time24.take(5), time24Formatter).format(timeFormatter)
    } catch (_: Exception) {
        time24
    }

    fun remainingSecondsUntil(endTimeIso: String?): Long = remainingSecondsFromIso(endTimeIso)

    fun remainingSecondsFromIso(endTimeIso: String?): Long {
        if (endTimeIso.isNullOrBlank()) return 0L
        return try {
            val cleaned = endTimeIso.replace("Z", "").replace(" ", "T").take(19)
            val end = LocalDateTime.parse(cleaned, isoDateTimeFormatter)
            val diff = Duration.between(LocalDateTime.now(), end).seconds
            if (diff > 0) diff else 0L
        } catch (_: Exception) {
            0L
        }
    }

    fun formatCountdown(totalSeconds: Long): String {
        val safe = if (totalSeconds < 0) 0L else totalSeconds
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return String.format(Locale.ENGLISH, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun greetingPrefix(): String {
        val hour = LocalTime.now().hour
        return when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
}
