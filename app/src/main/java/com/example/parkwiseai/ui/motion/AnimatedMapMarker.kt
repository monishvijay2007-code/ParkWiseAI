package com.example.parkwiseai.ui.motion

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.example.parkwiseai.data.model.MapStation
import com.example.parkwiseai.data.model.ParkingLocation
import kotlin.math.cos
import kotlin.math.sin

/**
 * Redesigned minimal circular vector map markers for ParkWise AI.
 *
 * Palette:
 * - Parking:          #C1FF57 (Lime green, dark P icon)
 * - AI Recommended:   #C1FF57 (Slightly larger lime circle + crisp star badge)
 * - EV Charging:      #A78BFA (Purple, white lightning bolt icon)
 * - Petrol & Diesel:  #FB923C (Orange, white fuel pump icon)
 * - CNG:              #22D3EE (Cyan, dark/crisp gas pump icon)
 * - Service Centre:   #64748B (Slate blue, white wrench icon)
 * - Current Location: #3B82F6 (Electric blue dot + white outline)
 *
 * Replaces bulky rectangular `FUEL` / `EV` / `DSL` / `SVC` pills with clean
 * high-DPI circular icons (`26–30dp` normal, `38–42dp` selected).
 */
object AnimatedMapMarkerFactory {

    const val COLOR_PARKING = "#C1FF57"
    const val COLOR_PARKING_FULL = "#EF4444"
    const val COLOR_PARKING_LIMITED = "#F59E0B"
    const val COLOR_PARKING_SELECTED = "#C1FF57"
    const val COLOR_ACTIVE_BOOKING = "#5064FF"
    const val COLOR_EV_CHARGING = "#A78BFA"
    const val COLOR_FUEL_PETROL_DIESEL = "#FB923C"
    const val COLOR_FUEL_CNG = "#22D3EE"
    const val COLOR_VEHICLE_SERVICE = "#64748B"
    const val COLOR_CURRENT_LOCATION = "#3B82F6"
    const val COLOR_AI_RECOMMENDED = "#C1FF57"
    const val COLOR_DARK_INK = "#0B1120"

    enum class VectorIconKind {
        PARKING,
        PARKING_FULL,
        EV_BOLT,
        FUEL_PUMP,
        CNG_PUMP,
        WRENCH,
        MY_CAR
    }

    data class RenderedMarkerSpec(
        val iconId: String,
        val bgHex: String,
        val fgHex: String,
        val borderHex: String,
        val glyph: String,
        val label: String,
        val iconKind: VectorIconKind = VectorIconKind.PARKING,
        val showStarBadge: Boolean = false,
        val statusRingHex: String? = null,
        val isSelected: Boolean = false,
        val priority: Int = 5,
        val scaleFactor: Float = 1f
    )

    fun parkingSpec(
        loc: ParkingLocation,
        isSelected: Boolean,
        isActiveBooked: Boolean
    ): RenderedMarkerSpec {
        val ratio = if (loc.totalCapacity > 0) loc.availableSpaces.toFloat() / loc.totalCapacity else -1f
        val isFull = loc.totalCapacity > 0 && loc.availableSpaces <= 0
        val isLimited = ratio in 0f..0.24f && !isFull
        val isAi = loc.isAiRecommended && !isFull

        val bgHex = when {
            isActiveBooked -> COLOR_ACTIVE_BOOKING
            isFull -> COLOR_PARKING_FULL
            else -> COLOR_PARKING
        }
        val fgHex = if (isActiveBooked || isFull) "#FFFFFF" else COLOR_DARK_INK
        val borderHex = when {
            isSelected -> "#FFFFFF"
            isActiveBooked -> COLOR_PARKING
            isLimited -> COLOR_PARKING_LIMITED
            else -> COLOR_DARK_INK
        }
        val statusRing = when {
            isSelected -> COLOR_PARKING
            isLimited -> COLOR_PARKING_LIMITED
            else -> null
        }
        val priority = when {
            isSelected -> 0
            isActiveBooked -> 1
            isAi -> 2
            !isFull -> 3
            else -> 4
        }
        val stateKey = when {
            isSelected -> "sel"
            isActiveBooked -> "bk"
            isAi -> "ai"
            isFull -> "full"
            isLimited -> "lim"
            else -> "ok"
        }
        val priceLabel = if (isFull) "FULL" else "₹${loc.hourlyRate.toInt()}"

        return RenderedMarkerSpec(
            iconId = "pw_v2_pk_${stateKey}_${bgHex.removePrefix("#")}",
            bgHex = bgHex,
            fgHex = fgHex,
            borderHex = borderHex,
            glyph = if (isFull) "X" else "P",
            label = priceLabel,
            iconKind = if (isFull) VectorIconKind.PARKING_FULL else VectorIconKind.PARKING,
            showStarBadge = isAi || isActiveBooked,
            statusRingHex = statusRing,
            isSelected = isSelected,
            priority = priority,
            scaleFactor = when {
                isSelected -> 1.35f
                isAi || isActiveBooked -> 1.12f
                else -> 1.0f
            }
        )
    }

    fun stationSpec(station: MapStation, isSelected: Boolean): RenderedMarkerSpec {
        val (bgHex, fgHex, iconKind, priority, shortType) = when {
            station.category == "ev_charging" -> Tuple5(
                COLOR_EV_CHARGING, "#FFFFFF", VectorIconKind.EV_BOLT, if (isSelected) 0 else 5, "ev"
            )
            station.category == "service" -> Tuple5(
                COLOR_VEHICLE_SERVICE, "#FFFFFF", VectorIconKind.WRENCH, if (isSelected) 0 else 7, "svc"
            )
            station.isCngOnlyOrPrimary -> Tuple5(
                COLOR_FUEL_CNG, COLOR_DARK_INK, VectorIconKind.CNG_PUMP, if (isSelected) 0 else 6, "cng"
            )
            else -> Tuple5(
                COLOR_FUEL_PETROL_DIESEL, "#FFFFFF", VectorIconKind.FUEL_PUMP, if (isSelected) 0 else 6, "fuel"
            )
        }
        return RenderedMarkerSpec(
            iconId = "pw_v2_st_${shortType}_${if (isSelected) "sel" else "n"}",
            bgHex = bgHex,
            fgHex = fgHex,
            borderHex = if (isSelected) "#FFFFFF" else COLOR_DARK_INK,
            glyph = when (iconKind) {
                VectorIconKind.EV_BOLT -> "EV"
                VectorIconKind.WRENCH -> "S"
                VectorIconKind.CNG_PUMP -> "C"
                else -> "F"
            },
            label = station.displayTitle.take(18),
            iconKind = iconKind,
            showStarBadge = false,
            statusRingHex = if (isSelected) bgHex else null,
            isSelected = isSelected,
            priority = priority,
            scaleFactor = if (isSelected) 1.35f else 0.94f
        )
    }

    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

    /**
     * Renders a crisp minimal circular vector marker bitmap (shared across all hubs of the same style
     * so GPU sprite atlas stays ultra-tiny even with 500+ markers!).
     */
    fun renderCircularMarkerBitmap(spec: RenderedMarkerSpec): Bitmap {
        val baseDiameterPx = 76f
        val d = baseDiameterPx * spec.scaleFactor
        val pad = if (spec.isSelected) 18f else 14f
        val size = (d + pad * 2f).toInt()
        val cx = size / 2f
        val cy = size / 2f
        val r = d / 2f

        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Subtle outer highlight ring for selected / limited markers
        spec.statusRingHex?.let { ringHex ->
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(ringHex)
                alpha = if (spec.isSelected) 72 else 110
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, r + (if (spec.isSelected) 13f else 6f), haloPaint)
        }

        // Soft drop shadow
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(if (spec.isSelected) 110 else 80, 0, 0, 0)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy + 3f, r + 1f, shadowPaint)

        // Solid circle body
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(spec.bgHex)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, r, fillPaint)

        // Crisp ring border
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(spec.borderHex)
            style = Paint.Style.STROKE
            strokeWidth = if (spec.isSelected) 5.5f else 4f
        }
        canvas.drawCircle(cx, cy, r - strokePaint.strokeWidth / 2f, strokePaint)

        // Vector glyph inside circle
        val fgColor = Color.parseColor(spec.fgHex)
        val iconScale = r / 38f
        when (spec.iconKind) {
            VectorIconKind.PARKING, VectorIconKind.MY_CAR -> drawParkingGlyph(canvas, cx, cy, iconScale, fgColor)
            VectorIconKind.PARKING_FULL -> drawParkingFullGlyph(canvas, cx, cy, iconScale, fgColor)
            VectorIconKind.EV_BOLT -> drawBoltGlyph(canvas, cx, cy, iconScale, fgColor)
            VectorIconKind.FUEL_PUMP -> drawFuelPumpGlyph(canvas, cx, cy, iconScale, fgColor, isCng = false)
            VectorIconKind.CNG_PUMP -> drawFuelPumpGlyph(canvas, cx, cy, iconScale, fgColor, isCng = true)
            VectorIconKind.WRENCH -> drawWrenchGlyph(canvas, cx, cy, iconScale, fgColor)
        }

        // Tiny crisp star badge on AI-recommended or active booked parking markers
        if (spec.showStarBadge) {
            val badgeCx = cx + r * 0.72f
            val badgeCy = cy - r * 0.70f
            val badgeR = 14f * (spec.scaleFactor.coerceAtMost(1.2f))
            val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(COLOR_DARK_INK)
                style = Paint.Style.FILL
            }
            val badgeRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(COLOR_PARKING)
                style = Paint.Style.STROKE
                strokeWidth = 2.8f
            }
            canvas.drawCircle(badgeCx, badgeCy, badgeR, badgeBg)
            canvas.drawCircle(badgeCx, badgeCy, badgeR, badgeRing)
            drawStarPath(canvas, badgeCx, badgeCy, badgeR * 0.58f, badgeR * 0.28f, Color.parseColor(COLOR_PARKING))
        }

        return bitmap
    }

    /**
     * Compact price badge helper (rendered selectively at zoom >= 13.5 via separate collision-aware layer).
     */
    fun renderPriceCapsuleBitmap(priceText: String, isFull: Boolean): Bitmap {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isFull) Color.WHITE else Color.parseColor(COLOR_PARKING)
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tw = textPaint.measureText(priceText)
        val w = (tw + 24f).toInt().coerceAtLeast(62)
        val h = 38
        val bm = Bitmap.createBitmap(w + 6, h + 6, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bm)
        val rect = RectF(3f, 3f, (w + 3).toFloat(), (h + 3).toFloat())
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isFull) Color.parseColor(COLOR_PARKING_FULL) else Color.parseColor("#111C2E")
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isFull) Color.WHITE else Color.parseColor("#2E405B")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(rect, 19f, 19f, bgPaint)
        canvas.drawRoundRect(rect, 19f, 19f, strokePaint)
        val fm = textPaint.fontMetrics
        canvas.drawText(
            priceText,
            rect.centerX() - tw / 2f,
            rect.centerY() - (fm.ascent + fm.descent) / 2f,
            textPaint
        )
        return bm
    }

    private fun drawParkingGlyph(canvas: Canvas, cx: Float, cy: Float, s: Float, color: Int) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = 44f * s
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val fm = textPaint.fontMetrics
        canvas.drawText("P", cx, cy - (fm.ascent + fm.descent) / 2f, textPaint)
    }

    private fun drawParkingFullGlyph(canvas: Canvas, cx: Float, cy: Float, s: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = 6f * s
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        val d = 12f * s
        canvas.drawLine(cx - d, cy - d, cx + d, cy + d, p)
        canvas.drawLine(cx + d, cy - d, cx - d, cy + d, p)
    }

    private fun drawBoltGlyph(canvas: Canvas, cx: Float, cy: Float, s: Float, color: Int) {
        val path = Path().apply {
            moveTo(cx + 3f * s, cy - 20f * s)
            lineTo(cx - 12f * s, cy + 2f * s)
            lineTo(cx - 1f * s, cy + 2f * s)
            lineTo(cx - 4f * s, cy + 20f * s)
            lineTo(cx + 12f * s, cy - 3f * s)
            lineTo(cx + 1f * s, cy - 3f * s)
            close()
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun drawFuelPumpGlyph(canvas: Canvas, cx: Float, cy: Float, s: Float, color: Int, isCng: Boolean) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 3.5f * s
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        // Pump body
        val body = RectF(cx - 13f * s, cy - 15f * s, cx + 5f * s, cy + 16f * s)
        canvas.drawRoundRect(body, 3.5f * s, 3.5f * s, paint)
        // Base plate
        canvas.drawRect(cx - 16f * s, cy + 14f * s, cx + 8f * s, cy + 18f * s, paint)
        // Screen cutout
        val screenColor = if (isCng) Color.parseColor(COLOR_FUEL_CNG) else Color.parseColor(COLOR_FUEL_PETROL_DIESEL)
        canvas.drawRoundRect(
            RectF(cx - 9.5f * s, cy - 11f * s, cx + 1.5f * s, cy - 2f * s),
            1.8f * s,
            1.8f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = screenColor }
        )
        // Nozzle hose
        val hose = Path().apply {
            moveTo(cx + 5f * s, cy - 6f * s)
            lineTo(cx + 12f * s, cy - 1f * s)
            lineTo(cx + 12f * s, cy + 10f * s)
            quadTo(cx + 12f * s, cy + 13f * s, cx + 9f * s, cy + 13f * s)
            lineTo(cx + 5f * s, cy + 13f * s)
        }
        canvas.drawPath(hose, stroke)
        if (isCng) {
            // Subtle CNG drop indicator inside lower body
            canvas.drawCircle(cx - 4f * s, cy + 6f * s, 3.6f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = screenColor })
        }
    }

    private fun drawWrenchGlyph(canvas: Canvas, cx: Float, cy: Float, s: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 6f * s
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx - 11f * s, cy + 11f * s, cx + 6f * s, cy - 6f * s, paint)
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx + 8f * s, cy - 8f * s, 8.5f * s, headPaint)
        // Wrench jaw notch
        val notch = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.parseColor(COLOR_VEHICLE_SERVICE)
            style = Paint.Style.FILL
        }
        canvas.save()
        canvas.rotate(-45f, cx + 8f * s, cy - 8f * s)
        canvas.drawRect(cx + 6f * s, cy - 12f * s, cx + 18f * s, cy - 4f * s, notch)
        canvas.restore()
    }

    private fun drawStarPath(canvas: Canvas, cx: Float, cy: Float, outerR: Float, innerR: Float, color: Int) {
        val path = Path()
        for (i in 0 until 10) {
            val angle = Math.toRadians((i * 36 - 90).toDouble())
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }
}
