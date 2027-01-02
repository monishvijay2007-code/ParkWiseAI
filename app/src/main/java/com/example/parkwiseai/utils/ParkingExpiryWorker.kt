package com.example.parkwiseai.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.example.parkwiseai.R
import java.util.concurrent.TimeUnit

class ParkingExpiryWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val bookingRef = inputData.getString(KEY_BOOKING_REF) ?: return Result.success()
        val locationName = inputData.getString(KEY_LOCATION_NAME) ?: "ParkWise Hub"
        val slotCode = inputData.getString(KEY_SLOT_CODE) ?: ""

        if (ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Parking Expiry Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts 15 minutes before your ParkWise parking session expires."
        }
        manager.createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_splash_logo)
            .setContentTitle("Parking Expiring in 15 Minutes")
            .setContentText("Session $bookingRef at $locationName (Bay $slotCode) expires soon. Tap to extend.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(bookingRef.hashCode(), notification)
        return Result.success()
    }

    companion object {
        private const val CHANNEL_ID = "parkwise_expiry_alerts"
        private const val KEY_BOOKING_REF = "booking_ref"
        private const val KEY_LOCATION_NAME = "location_name"
        private const val KEY_SLOT_CODE = "slot_code"

        fun schedule(
            context: Context,
            bookingRef: String,
            locationName: String,
            slotCode: String,
            delayMinutes: Long
        ) {
            val safeDelay = delayMinutes.coerceAtLeast(1L)
            val data = workDataOf(
                KEY_BOOKING_REF to bookingRef,
                KEY_LOCATION_NAME to locationName,
                KEY_SLOT_CODE to slotCode
            )
            val request = OneTimeWorkRequestBuilder<ParkingExpiryWorker>()
                .setInitialDelay(safeDelay, TimeUnit.MINUTES)
                .setInputData(data)
                .addTag("expiry_$bookingRef")
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "expiry_$bookingRef",
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun cancel(context: Context, bookingRef: String) {
            WorkManager.getInstance(context).cancelUniqueWork("expiry_$bookingRef")
        }
    }
}
