package com.example.parkwiseai.ui.vehicle

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * High-performance off-main-thread image loader & selective body-paint mask recolour engine
 * for photorealistic transparent ParkWise AI vehicle renders.
 *
 * Design goals:
 * - Bounded process-wide LruCache (~24 MB) so rapid carousel swiping and list scrolling hit memory cache instantly.
 * - Zero main-thread decoding or pixel manipulation (always runs on Dispatchers.Default).
 * - If the requested colour matches the render's native paint (and finish matches), returns the untouched
 *   studio render directly without any recolouring pass.
 * - When a user selects a different colour, selectively shifts ONLY painted chassis pixels in HSV space,
 *   preserving metallic shading/highlights, transparent backgrounds, soft contact shadows, black tyres,
 *   dark glass, bright LED headlights, red taillights/calipers, and alloy wheel highlights.
 */
object VehiclePaintRecolorEngine {

    private const val MAX_CACHE_BYTES = 24 * 1024 * 1024 // 24 MB cap

    private val bitmapCache = object : LruCache<String, ImageBitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            value.width * value.height * 4
    }

    /**
     * Loads and optionally recolours a photorealistic vehicle render.
     * Safe to call from Compose `produceState`.
     */
    suspend fun loadOrRecolor(
        context: Context,
        resId: Int,
        targetColor: Color,
        targetIsMatte: Boolean,
        nativePaintHex: String,
        nativeHasChromaticPaint: Boolean,
        isTwoWheeler: Boolean = false
    ): ImageBitmap? {
        if (resId == 0) return null
        val targetHex = VehiclePaintCatalog.colorToHex(targetColor)
        val cacheKey = "${resId}_${targetHex}_${if (targetIsMatte) "m" else "g"}"
        bitmapCache.get(cacheKey)?.let { return it }

        val appCtx = context.applicationContext
        return withContext(Dispatchers.Default) {
            bitmapCache.get(cacheKey)?.let { return@withContext it }

            val options = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inScaled = false
            }
            val raw = runCatching { BitmapFactory.decodeResource(appCtx.resources, resId, options) }
                .getOrNull() ?: return@withContext null

            val nativeColor = parseHexColor(nativePaintHex)
            val colorDistance = rgbDistance(targetColor, nativeColor)
            val useOriginal = colorDistance < 0.085f && !targetIsMatte

            val resultBitmap = if (useOriginal) {
                raw
            } else {
                val mutable = recolorBodyPanels(
                    src = raw,
                    targetColor = targetColor,
                    targetIsMatte = targetIsMatte,
                    nativeColor = nativeColor,
                    nativeHasChromaticPaint = nativeHasChromaticPaint,
                    isTwoWheeler = isTwoWheeler
                )
                if (mutable !== raw) raw.recycle()
                mutable
            }

            val imgBitmap = resultBitmap.asImageBitmap()
            bitmapCache.put(cacheKey, imgBitmap)
            imgBitmap
        }
    }

    /**
     * Clears cached bitmaps (invoke from Application.onTrimMemory if needed).
     */
    fun clearCache() {
        bitmapCache.evictAll()
    }

    /**
     * Pure pixel-level selective body-paint mask transform (also directly testable in androidTest).
     */
    internal fun recolorBodyPanels(
        src: Bitmap,
        targetColor: Color,
        targetIsMatte: Boolean,
        nativeColor: Color,
        nativeHasChromaticPaint: Boolean,
        isTwoWheeler: Boolean
    ): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val targetHsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(
            (targetColor.red * 255f).toInt().coerceIn(0, 255),
            (targetColor.green * 255f).toInt().coerceIn(0, 255),
            (targetColor.blue * 255f).toInt().coerceIn(0, 255),
            targetHsv
        )
        val nativeHsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(
            (nativeColor.red * 255f).toInt().coerceIn(0, 255),
            (nativeColor.green * 255f).toInt().coerceIn(0, 255),
            (nativeColor.blue * 255f).toInt().coerceIn(0, 255),
            nativeHsv
        )

        val tH = targetHsv[0]
        val tS = targetHsv[1]
        val tV = targetHsv[2]
        val nH = nativeHsv[0]
        val nV = max(0.32f, nativeHsv[2])

        val isTargetAchromatic = tS < 0.14f
        val isTargetDark = tV < 0.30f
        val isTargetWhite = tV > 0.88f && tS < 0.12f

        val pixelHsv = FloatArray(3)
        // Lower-band alloy/tyre region protection (keeps wheels & brakes natural on 4-wheelers)
        val lowerWheelY = if (isTwoWheeler) h * 0.90f else h * 0.56f
        val windowZoneTop = if (isTwoWheeler) 0f else h * 0.08f
        val windowZoneBot = if (isTwoWheeler) 0f else h * 0.44f

        for (y in 0 until h) {
            val rowOffset = y * w
            val inWheelBand = !isTwoWheeler && y >= lowerWheelY
            val inWindowBand = !isTwoWheeler && y >= windowZoneTop && y <= windowZoneBot

            for (x in 0 until w) {
                val idx = rowOffset + x
                val argb = pixels[idx]
                val a = (argb ushr 24) and 0xFF
                // Keep transparent background & soft ground contact shadows completely untouched
                if (a < 48) continue

                val r = (argb ushr 16) and 0xFF
                val g = (argb ushr 8) and 0xFF
                val b = argb and 0xFF

                android.graphics.Color.RGBToHSV(r, g, b, pixelHsv)
                val pH = pixelHsv[0]
                val pS = pixelHsv[1]
                val pV = pixelHsv[2]

                // Always protect deep blacks (tyres, rubber, grilles, dark wheel arches, shadow cavities)
                if (pV < 0.19f) continue

                // Protect bright white LED headlights & chrome glare
                if (pV > 0.93f && pS < 0.14f) continue

                // Protect red taillights, brake lights & red calipers (unless native car itself is red)
                val isRedLight = (pH >= 342f || pH <= 16f) && pS > 0.42f && !(nativeHasChromaticPaint && (nH >= 340f || nH <= 20f))
                if (isRedLight) continue

                // Protect blue/amber turn signals or EV badges if source isn't blue/amber
                val isBrightAmber = pH in 24f..54f && pS > 0.65f && pV > 0.55f && !(nativeHasChromaticPaint && nH in 20f..60f)
                if (isBrightAmber) continue

                // Compute continuous paint-mask weight (0f = leave untouched, 1f = full body paint)
                val weight = if (nativeHasChromaticPaint) {
                    // Chromatic renders (e.g. Electric Teal Nexon EV): target the native paint hue cleanly!
                    val hueDiff = hueDistance(pH, nH)
                    when {
                        hueDiff > 44f -> 0f
                        pS < 0.18f -> 0f
                        else -> {
                            val hFactor = (1f - (hueDiff - 18f) / 26f).coerceIn(0f, 1f)
                            val sFactor = ((pS - 0.18f) / 0.24f).coerceIn(0f, 1f)
                            hFactor * sFactor
                        }
                    }
                } else {
                    // Neutral metallic renders (Silver / Grey / White): isolate smooth painted panels
                    // while protecting dark tyres, dark tinted glass & low-saturation alloy spokes.
                    if (pS > 0.34f) {
                        0f // Keep coloured accents (lime trim, blue racing graphics, gold forks, amber blinkers)
                    } else if (inWheelBand && pV < 0.46f) {
                        0f // Preserve tyre sidewalls & dark wheel cavities
                    } else {
                        // Gentle wheel-arch circular protection for neutral 4-wheelers
                        val xNorm = x.toFloat() / max(1, w - 1)
                        val yNorm = y.toFloat() / max(1, h - 1)
                        val nearRearWheel = !isTwoWheeler && inWheelBand && hypotSq(xNorm - 0.18f, yNorm - 0.69f) < 0.017f
                        val nearFrontWheel = !isTwoWheeler && inWheelBand && hypotSq(xNorm - 0.59f, yNorm - 0.72f) < 0.022f
                        if (nearRearWheel || nearFrontWheel) {
                            0f
                        } else if (inWindowBand && pV < 0.40f) {
                            0f // Preserve dark tinted windshield & side windows
                        } else {
                            // Smooth transition for metallic body brightness
                            val vFactor = ((pV - 0.22f) / 0.18f).coerceIn(0f, 1f)
                            val satFade = (1f - (pS - 0.16f) / 0.18f).coerceIn(0f, 1f)
                            vFactor * satFade
                        }
                    }
                }

                if (weight <= 0.02f) continue

                // Compute recoloured pixel preserving metallic specular luminance
                val relLum = (pV / nV).coerceIn(0.18f, 1.48f)
                val outH: Float
                val outS: Float
                val outV: Float

                when {
                    isTargetWhite -> {
                        outH = tH
                        outS = tS * 0.45f
                        outV = (0.58f + relLum * 0.34f).coerceIn(0.32f, 0.97f)
                    }
                    isTargetDark -> {
                        // Matte Black subtly flattens harsh specular highlights while staying legible
                        val contrast = if (targetIsMatte) 0.52f else 0.78f
                        val baseLift = if (targetIsMatte) 0.13f else 0.10f
                        outH = tH
                        outS = tS * (if (targetIsMatte) 0.65f else 0.85f)
                        outV = (baseLift + (relLum - 0.3f).coerceAtLeast(0f) * tV * contrast * 2.2f).coerceIn(0.08f, 0.68f)
                    }
                    isTargetAchromatic -> {
                        outH = tH
                        outS = tS
                        val contrast = if (targetIsMatte) 0.75f else 1.0f
                        outV = (tV * (0.28f + 0.72f * (relLum * contrast))).coerceIn(0.14f, 0.96f)
                    }
                    else -> {
                        outH = tH
                        // Keep specular highlights slightly brighter/desaturated for authentic metallic clearcoat
                        val highlightDesat = if (relLum > 1.08f && !targetIsMatte) (1f - (relLum - 1.08f) * 0.75f).coerceIn(0.55f, 1f) else 1f
                        outS = (tS * highlightDesat * (if (targetIsMatte) 0.86f else 1.02f)).coerceIn(0f, 1f)
                        val vMul = if (targetIsMatte) 0.82f else 1.0f
                        outV = (relLum * tV * vMul).coerceIn(0.14f, 0.98f)
                    }
                }

                val newRgb = android.graphics.Color.HSVToColor(a, floatArrayOf(outH, outS, outV))
                val nr = (newRgb ushr 16) and 0xFF
                val ng = (newRgb ushr 8) and 0xFF
                val nb = newRgb and 0xFF

                // Blend smoothly by mask weight for clean anti-aliased edges
                val br = (r + (nr - r) * weight).toInt().coerceIn(0, 255)
                val bg = (g + (ng - g) * weight).toInt().coerceIn(0, 255)
                val bb = (b + (nb - b) * weight).toInt().coerceIn(0, 255)
                pixels[idx] = (a shl 24) or (br shl 16) or (bg shl 8) or bb
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun hueDistance(h1: Float, h2: Float): Float {
        val diff = abs(h1 - h2)
        return min(diff, 360f - diff)
    }

    private fun rgbDistance(c1: Color, c2: Color): Float {
        val dr = c1.red - c2.red
        val dg = c1.green - c2.green
        val db = c1.blue - c2.blue
        return sqrt(dr * dr + dg * dg + db * db)
    }

    private fun hypotSq(dx: Float, dy: Float): Float = dx * dx + dy * dy
}
