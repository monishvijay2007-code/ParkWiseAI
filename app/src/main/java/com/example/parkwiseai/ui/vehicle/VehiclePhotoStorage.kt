package com.example.parkwiseai.ui.vehicle

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * Secure local-only storage for user-uploaded custom vehicle photographs.
 * - Compresses and center-crops images to max 1080x720 WebP/JPEG inside app-private `filesDir/vehicle_photos/`.
 * - Never uploads photos to external servers without explicit user consent.
 */
object VehiclePhotoStorage {
    private const val DIR_NAME = "vehicle_photos"
    private const val MAX_WIDTH = 1080
    private const val MAX_HEIGHT = 720

    private fun photoDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    fun saveFromUri(context: Context, uri: Uri, keyHint: String): String? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val sample = calculateSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, MAX_WIDTH, MAX_HEIGHT)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null
            saveBitmap(context, decoded, keyHint)
        } catch (_: Exception) {
            null
        }
    }

    fun saveBitmap(context: Context, bitmap: Bitmap, keyHint: String): String? {
        return try {
            val cropped = centerCropScale(bitmap, MAX_WIDTH, MAX_HEIGHT)
            val safeKey = keyHint.replace(Regex("[^a-zA-Z0-9_]"), "_").ifBlank { "veh" }
            val file = File(photoDir(context), "${safeKey}_${System.currentTimeMillis()}.webp")
            FileOutputStream(file).use { out ->
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                cropped.compress(format, 84, out)
            }
            if (cropped !== bitmap) cropped.recycle()
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun deletePhoto(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val f = File(path)
            if (f.exists()) f.delete()
        } catch (_: Exception) {
        }
    }

    private fun calculateSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        if (srcW <= 0 || srcH <= 0) return 1
        var sample = 1
        while ((srcW / sample) > reqW * 2 || (srcH / sample) > reqH * 2) {
            sample *= 2
        }
        return sample
    }

    private fun centerCropScale(src: Bitmap, maxW: Int, maxH: Int): Bitmap {
        val targetAspect = 16f / 10f
        val srcAspect = src.width.toFloat() / src.height.toFloat().coerceAtLeast(1f)
        val (cropW, cropH) = if (srcAspect > targetAspect) {
            (src.height * targetAspect).toInt().coerceAtMost(src.width) to src.height
        } else {
            src.width to (src.width / targetAspect).toInt().coerceAtMost(src.height)
        }
        val left = ((src.width - cropW) / 2).coerceAtLeast(0)
        val top = ((src.height - cropH) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(src, left, top, cropW.coerceAtLeast(1), cropH.coerceAtLeast(1))
        val scale = min(1f, min(maxW.toFloat() / cropped.width, maxH.toFloat() / cropped.height))
        if (scale >= 0.99f) return cropped
        val scaled = Bitmap.createScaledBitmap(
            cropped,
            (cropped.width * scale).toInt().coerceAtLeast(1),
            (cropped.height * scale).toInt().coerceAtLeast(1),
            true
        )
        if (cropped !== src) cropped.recycle()
        return scaled
    }
}
