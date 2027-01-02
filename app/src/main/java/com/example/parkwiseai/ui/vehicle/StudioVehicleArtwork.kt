package com.example.parkwiseai.ui.vehicle

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.parkwiseai.data.model.Vehicle
import com.example.parkwiseai.ui.motion.ParkWiseMotion
import com.example.parkwiseai.ui.motion.rememberReducedMotion
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Primary photorealistic vehicle studio artwork component for ParkWise AI.
 *
 * Resolution priority:
 * 1. Locally stored user vehicle photograph (when [preferCustomPhoto] is true and file exists)
 * 2. Model-specific or body-type transparent photorealistic studio render (with selective
 *    body-paint recolouring via [VehiclePaintRecolorEngine] off the main thread)
 * 3. Illustrative multi-angle vector diagram ONLY when the user explicitly selects Front, Side,
 *    Rear 3/4, or Rear diagram views inside the Interactive Vehicle Preview.
 */
@Composable
fun VehicleStudioVisual(
    vehicle: Vehicle,
    modifier: Modifier = Modifier,
    angle: VehicleAngle = VehicleAngle.FRONT_3Q,
    overridePaintColor: Color? = null,
    overrideIsMatte: Boolean? = null,
    preferCustomPhoto: Boolean = true,
    showStudioLighting: Boolean = true,
    wheelRotationDegrees: Float = 0f,
    useThumbnail: Boolean = false,
    useIllustrativeAngle: Boolean = false
) {
    val context = LocalContext.current
    val resolved = remember(vehicle, context) { VehicleAssetResolver.resolve(vehicle, context) }
    val targetPaint = overridePaintColor ?: resolved.paintColor
    val targetMatte = overrideIsMatte ?: resolved.isMatte

    if (preferCustomPhoto && !resolved.customPhotoPath.isNullOrBlank()) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E1729))
        ) {
            AsyncImage(
                model = File(resolved.customPhotoPath),
                contentDescription = "${vehicle.vehicleName} photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else if (!useIllustrativeAngle && angle == VehicleAngle.FRONT_3Q) {
        val resId = if (useThumbnail) resolved.thumbResId else resolved.renderResId
        val isTwoWheeler = resolved.designId.isTwoWheelerMotorDesign() ||
            resolved.designId == VehicleDesignId.BICYCLE ||
            resolved.designId == VehicleDesignId.ELECTRIC_BICYCLE

        PhotorealisticRenderView(
            resId = resId,
            targetColor = targetPaint,
            targetIsMatte = targetMatte,
            nativePaintHex = resolved.nativePaintHex,
            nativeHasChromaticPaint = resolved.nativeHasChromaticPaint,
            isTwoWheeler = isTwoWheeler,
            contentDescription = vehicle.vehicleName.ifBlank { resolved.designId.displayName },
            modifier = modifier
        )
    } else {
        StudioVehicleIllustration(
            designId = resolved.designId,
            paintColor = targetPaint,
            modifier = modifier,
            angle = angle,
            isElectric = resolved.isElectric,
            isMatte = targetMatte,
            showStudioLighting = showStudioLighting,
            wheelRotationDegrees = wheelRotationDegrees
        )
    }
}

/**
 * Displays the photorealistic studio render for any of the 41 [VehicleDesignId] categories
 * (used in Add Vehicle category tiles, live wizard preview, WelcomeScreen, HomeScreen, and Map sheet).
 */
@Composable
fun PhotorealisticDesignVisual(
    designId: VehicleDesignId,
    modifier: Modifier = Modifier,
    paintColor: Color? = null,
    isMatte: Boolean = false,
    useThumbnail: Boolean = false,
    contentDescription: String = designId.displayName
) {
    val descriptor = remember(designId) { VehicleAssetResolver.renderForDesign(designId) }
    val resId = if (useThumbnail) descriptor.thumbResId else descriptor.renderResId
    val resolvedColor = paintColor ?: parseHexColor(descriptor.nativePaintHex)
    val isTwoWheeler = designId.isTwoWheelerMotorDesign() ||
        designId == VehicleDesignId.BICYCLE ||
        designId == VehicleDesignId.ELECTRIC_BICYCLE

    PhotorealisticRenderView(
        resId = resId,
        targetColor = resolvedColor,
        targetIsMatte = isMatte,
        nativePaintHex = descriptor.nativePaintHex,
        nativeHasChromaticPaint = descriptor.nativeHasChromaticPaint,
        isTwoWheeler = isTwoWheeler,
        contentDescription = contentDescription,
        modifier = modifier
    )
}

@Composable
private fun PhotorealisticRenderView(
    resId: Int,
    targetColor: Color,
    targetIsMatte: Boolean,
    nativePaintHex: String,
    nativeHasChromaticPaint: Boolean,
    isTwoWheeler: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()
    val hexKey = VehiclePaintCatalog.colorToHex(targetColor)

    val bitmapState by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = resId,
        key2 = hexKey,
        key3 = targetIsMatte
    ) {
        value = VehiclePaintRecolorEngine.loadOrRecolor(
            context = context,
            resId = resId,
            targetColor = targetColor,
            targetIsMatte = targetIsMatte,
            nativePaintHex = nativePaintHex,
            nativeHasChromaticPaint = nativeHasChromaticPaint,
            isTwoWheeler = isTwoWheeler
        )
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Crossfade(
            targetState = bitmapState,
            animationSpec = tween(durationMillis = if (reducedMotion) 0 else ParkWiseMotion.VEHICLE_MS),
            label = "vehicle_render_crossfade"
        ) { bmp ->
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * Direct vector studio artwork renderer supporting all 35 [VehicleDesignId] designs
 * across all 5 [VehicleAngle] viewing perspectives.
 */
@Composable
fun StudioVehicleIllustration(
    designId: VehicleDesignId,
    paintColor: Color,
    modifier: Modifier = Modifier,
    angle: VehicleAngle = VehicleAngle.FRONT_3Q,
    isElectric: Boolean = designId.isEvNative,
    isMatte: Boolean = false,
    showStudioLighting: Boolean = true,
    wheelRotationDegrees: Float = 0f
) {
    val animatedPaint by animateColorAsState(
        targetValue = paintColor,
        animationSpec = tween(durationMillis = 320),
        label = "vehicle_body_paint"
    )

    val palette = remember(animatedPaint, isMatte, isElectric) {
        buildPaintPalette(animatedPaint, isMatte, isElectric)
    }

    Canvas(modifier = modifier) {
        if (showStudioLighting) {
            drawStudioStage(palette.base, isElectric)
        }
        when {
            designId.isFourWheelerDesign() -> {
                val spec = fourWheelerSpec(designId)
                when (angle) {
                    VehicleAngle.FRONT -> drawFourWheelerFront(spec, palette, isElectric)
                    VehicleAngle.REAR -> drawFourWheelerRear(spec, palette, isElectric)
                    VehicleAngle.REAR_3Q -> withTransform({
                        scale(scaleX = -1f, scaleY = 1f, pivot = Offset(size.width / 2f, size.height / 2f))
                    }) {
                        drawFourWheelerSideOr3Q(spec, palette, isElectric, is3Q = true, isRear3Q = true, wheelRotationDegrees = -wheelRotationDegrees)
                    }
                    VehicleAngle.FRONT_3Q -> drawFourWheelerSideOr3Q(spec, palette, isElectric, is3Q = true, isRear3Q = false, wheelRotationDegrees = wheelRotationDegrees)
                    VehicleAngle.SIDE -> drawFourWheelerSideOr3Q(spec, palette, isElectric, is3Q = false, isRear3Q = false, wheelRotationDegrees = wheelRotationDegrees)
                }
            }
            designId.isTwoWheelerMotorDesign() -> {
                val spec = twoWheelerSpec(designId)
                when (angle) {
                    VehicleAngle.FRONT -> drawTwoWheelerFrontOrRear(spec, palette, isElectric, isFront = true)
                    VehicleAngle.REAR -> drawTwoWheelerFrontOrRear(spec, palette, isElectric, isFront = false)
                    VehicleAngle.REAR_3Q -> withTransform({
                        scale(scaleX = -1f, scaleY = 1f, pivot = Offset(size.width / 2f, size.height / 2f))
                    }) {
                        drawTwoWheelerProfile(spec, palette, isElectric, is3Q = true, isRear3Q = true, wheelRotationDegrees = -wheelRotationDegrees)
                    }
                    VehicleAngle.FRONT_3Q -> drawTwoWheelerProfile(spec, palette, isElectric, is3Q = true, isRear3Q = false, wheelRotationDegrees = wheelRotationDegrees)
                    VehicleAngle.SIDE -> drawTwoWheelerProfile(spec, palette, isElectric, is3Q = false, isRear3Q = false, wheelRotationDegrees = wheelRotationDegrees)
                }
            }
            designId == VehicleDesignId.BICYCLE || designId == VehicleDesignId.ELECTRIC_BICYCLE -> {
                val eBike = designId == VehicleDesignId.ELECTRIC_BICYCLE || isElectric
                when (angle) {
                    VehicleAngle.FRONT -> drawBicycleFrontOrRear(palette, eBike, isFront = true)
                    VehicleAngle.REAR -> drawBicycleFrontOrRear(palette, eBike, isFront = false)
                    VehicleAngle.REAR_3Q -> withTransform({
                        scale(scaleX = -1f, scaleY = 1f, pivot = Offset(size.width / 2f, size.height / 2f))
                    }) {
                        drawBicycleProfile(palette, eBike, is3Q = true, wheelRotationDegrees = -wheelRotationDegrees)
                    }
                    VehicleAngle.FRONT_3Q -> drawBicycleProfile(palette, eBike, is3Q = true, wheelRotationDegrees = wheelRotationDegrees)
                    VehicleAngle.SIDE -> drawBicycleProfile(palette, eBike, is3Q = false, wheelRotationDegrees = wheelRotationDegrees)
                }
            }
            else -> {
                when (angle) {
                    VehicleAngle.FRONT -> drawCommercialFrontOrRear(designId, palette, isElectric, isFront = true)
                    VehicleAngle.REAR -> drawCommercialFrontOrRear(designId, palette, isElectric, isFront = false)
                    VehicleAngle.REAR_3Q -> withTransform({
                        scale(scaleX = -1f, scaleY = 1f, pivot = Offset(size.width / 2f, size.height / 2f))
                    }) {
                        drawCommercialProfile(designId, palette, isElectric, is3Q = true, isRear3Q = true, wheelRotationDegrees = -wheelRotationDegrees)
                    }
                    VehicleAngle.FRONT_3Q -> drawCommercialProfile(designId, palette, isElectric, is3Q = true, isRear3Q = false, wheelRotationDegrees = wheelRotationDegrees)
                    VehicleAngle.SIDE -> drawCommercialProfile(designId, palette, isElectric, is3Q = false, isRear3Q = false, wheelRotationDegrees = wheelRotationDegrees)
                }
            }
        }
    }
}

private data class PaintPalette(
    val base: Color,
    val highlight: Color,
    val midShadow: Color,
    val deepShadow: Color,
    val specularAlpha: Float,
    val accent: Color
)

private fun buildPaintPalette(base: Color, isMatte: Boolean, isElectric: Boolean): PaintPalette {
    val highlightBoost = if (isMatte) 0.14f else 0.34f
    val highlight = blendColor(base, Color.White, highlightBoost)
    val midShadow = blendColor(base, Color(0xFF0A111F), if (isMatte) 0.24f else 0.30f)
    val deepShadow = blendColor(base, Color(0xFF060A13), 0.56f)
    val accent = if (isElectric) Color(0xFFC1FF57) else Color(0xFF60A5FA)
    return PaintPalette(
        base = base,
        highlight = highlight,
        midShadow = midShadow,
        deepShadow = deepShadow,
        specularAlpha = if (isMatte) 0.12f else 0.36f,
        accent = accent
    )
}

private fun blendColor(from: Color, to: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return Color(
        red = from.red + (to.red - from.red) * f,
        green = from.green + (to.green - from.green) * f,
        blue = from.blue + (to.blue - from.blue) * f,
        alpha = from.alpha
    )
}

private fun DrawScope.drawStudioStage(paintColor: Color, isElectric: Boolean) {
    @Suppress("UNUSED_VARIABLE")
    val ignoredPaint = paintColor
    @Suppress("UNUSED_VARIABLE")
    val ignoredEv = isElectric
    val w = size.width
    val h = size.height
    // Realistic ground contact shadow beneath the tyres (no radial neon glow blob)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.52f), Color.Black.copy(alpha = 0.18f), Color.Transparent),
            center = Offset(w * 0.50f, h * 0.83f),
            radius = w * 0.44f
        ),
        topLeft = Offset(w * 0.07f, h * 0.74f),
        size = Size(w * 0.86f, h * 0.18f)
    )
    // Subtle floor horizon line
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = 0.08f), Color.Transparent)
        ),
        start = Offset(w * 0.08f, h * 0.855f),
        end = Offset(w * 0.92f, h * 0.855f),
        strokeWidth = 1.2f
    )
}

private fun VehicleDesignId.isFourWheelerDesign(): Boolean = when (this) {
    VehicleDesignId.HATCHBACK,
    VehicleDesignId.PREMIUM_HATCHBACK,
    VehicleDesignId.SEDAN,
    VehicleDesignId.LUXURY_SEDAN,
    VehicleDesignId.COMPACT_SUV,
    VehicleDesignId.FULL_SIZE_SUV,
    VehicleDesignId.CROSSOVER,
    VehicleDesignId.COUPE,
    VehicleDesignId.SPORTS_CAR,
    VehicleDesignId.SUPERCAR,
    VehicleDesignId.CONVERTIBLE,
    VehicleDesignId.MPV,
    VehicleDesignId.PICKUP_TRUCK,
    VehicleDesignId.OFF_ROAD_SUV,
    VehicleDesignId.ELECTRIC_HATCHBACK,
    VehicleDesignId.ELECTRIC_SEDAN,
    VehicleDesignId.ELECTRIC_SUV,
    VehicleDesignId.ELECTRIC_CROSSOVER,
    VehicleDesignId.ELECTRIC_SPORTS_CAR -> true
    else -> false
}

private fun VehicleDesignId.isTwoWheelerMotorDesign(): Boolean = when (this) {
    VehicleDesignId.COMMUTER_MOTORCYCLE,
    VehicleDesignId.SPORTS_MOTORCYCLE,
    VehicleDesignId.SUPERBIKE,
    VehicleDesignId.NAKED_MOTORCYCLE,
    VehicleDesignId.CRUISER_MOTORCYCLE,
    VehicleDesignId.ADVENTURE_MOTORCYCLE,
    VehicleDesignId.TOURING_MOTORCYCLE,
    VehicleDesignId.CLASSIC_MOTORCYCLE,
    VehicleDesignId.ELECTRIC_MOTORCYCLE,
    VehicleDesignId.PETROL_SCOOTER,
    VehicleDesignId.ELECTRIC_SCOOTER,
    VehicleDesignId.MAXI_SCOOTER -> true
    else -> false
}

// ==============================================================================================
// A. FOUR-WHEELER STUDIO ENGINE (18 DISTINCT DESIGNS: 01–18)
// ==============================================================================================

private data class FourWheelerSpec(
    val bodyLeft: Float,
    val bodyRight: Float,
    val bottomY: Float,       // Chassis sill height (smaller = higher ground clearance)
    val beltY: Float,         // Window sill height
    val hoodY: Float,         // Front hood height
    val roofY: Float,         // Peak roofline
    val rearRoofX: Float,     // Where roof meets rear pillar
    val frontRoofX: Float,    // Top of windshield
    val hoodStartX: Float,    // Base of windshield
    val trunkShelfX: Float,   // Rear trunk/hatch break
    val trunkY: Float,        // Rear deck height
    val wheelLeftX: Float,
    val wheelRightX: Float,
    val wheelRadius: Float,
    val hasCladding: Boolean = false,
    val hasRoofRails: Boolean = false,
    val hasSpoiler: Boolean = false,
    val hasGtWing: Boolean = false,
    val isConvertible: Boolean = false,
    val isPickup: Boolean = false,
    val hasSpareWheel: Boolean = false,
    val hasThirdWindow: Boolean = false,
    val isTwoDoor: Boolean = false,
    val isEvAero: Boolean = false,
    val isPixelEv: Boolean = false,
    val caliperColor: Color = Color(0xFF64748B),
    val alloySpokes: Int = 5,
    val frontWidthRatio: Float = 0.62f,
    val frontRoofWidthRatio: Float = 0.44f
)

private fun fourWheelerSpec(id: VehicleDesignId): FourWheelerSpec = when (id) {
    VehicleDesignId.HATCHBACK -> FourWheelerSpec(
        bodyLeft = 0.14f, bodyRight = 0.87f, bottomY = 0.72f, beltY = 0.49f, hoodY = 0.51f,
        roofY = 0.28f, rearRoofX = 0.25f, frontRoofX = 0.55f, hoodStartX = 0.69f,
        trunkShelfX = 0.17f, trunkY = 0.45f, wheelLeftX = 0.29f, wheelRightX = 0.73f, wheelRadius = 0.118f,
        alloySpokes = 5, frontWidthRatio = 0.56f, frontRoofWidthRatio = 0.40f
    )
    VehicleDesignId.PREMIUM_HATCHBACK -> FourWheelerSpec(
        bodyLeft = 0.12f, bodyRight = 0.89f, bottomY = 0.73f, beltY = 0.49f, hoodY = 0.52f,
        roofY = 0.29f, rearRoofX = 0.26f, frontRoofX = 0.56f, hoodStartX = 0.71f,
        trunkShelfX = 0.17f, trunkY = 0.45f, wheelLeftX = 0.28f, wheelRightX = 0.74f, wheelRadius = 0.122f,
        hasSpoiler = true, caliperColor = Color(0xFF3B82F6), alloySpokes = 6, frontWidthRatio = 0.59f, frontRoofWidthRatio = 0.41f
    )
    VehicleDesignId.SEDAN -> FourWheelerSpec(
        bodyLeft = 0.10f, bodyRight = 0.90f, bottomY = 0.73f, beltY = 0.50f, hoodY = 0.52f,
        roofY = 0.30f, rearRoofX = 0.33f, frontRoofX = 0.57f, hoodStartX = 0.70f,
        trunkShelfX = 0.20f, trunkY = 0.49f, wheelLeftX = 0.27f, wheelRightX = 0.74f, wheelRadius = 0.118f,
        alloySpokes = 5, frontWidthRatio = 0.60f, frontRoofWidthRatio = 0.42f
    )
    VehicleDesignId.LUXURY_SEDAN -> FourWheelerSpec(
        bodyLeft = 0.08f, bodyRight = 0.92f, bottomY = 0.74f, beltY = 0.50f, hoodY = 0.51f,
        roofY = 0.30f, rearRoofX = 0.32f, frontRoofX = 0.56f, hoodStartX = 0.70f,
        trunkShelfX = 0.17f, trunkY = 0.49f, wheelLeftX = 0.25f, wheelRightX = 0.76f, wheelRadius = 0.122f,
        caliperColor = Color(0xFF94A3B8), alloySpokes = 8, frontWidthRatio = 0.64f, frontRoofWidthRatio = 0.44f
    )
    VehicleDesignId.COMPACT_SUV -> FourWheelerSpec(
        bodyLeft = 0.12f, bodyRight = 0.89f, bottomY = 0.69f, beltY = 0.44f, hoodY = 0.46f,
        roofY = 0.22f, rearRoofX = 0.24f, frontRoofX = 0.58f, hoodStartX = 0.71f,
        trunkShelfX = 0.15f, trunkY = 0.42f, wheelLeftX = 0.28f, wheelRightX = 0.74f, wheelRadius = 0.132f,
        hasCladding = true, hasRoofRails = true, hasThirdWindow = true, alloySpokes = 5,
        frontWidthRatio = 0.64f, frontRoofWidthRatio = 0.48f
    )
    VehicleDesignId.FULL_SIZE_SUV -> FourWheelerSpec(
        bodyLeft = 0.09f, bodyRight = 0.91f, bottomY = 0.68f, beltY = 0.42f, hoodY = 0.43f,
        roofY = 0.19f, rearRoofX = 0.18f, frontRoofX = 0.58f, hoodStartX = 0.70f,
        trunkShelfX = 0.11f, trunkY = 0.40f, wheelLeftX = 0.26f, wheelRightX = 0.76f, wheelRadius = 0.138f,
        hasCladding = true, hasRoofRails = true, hasThirdWindow = true, alloySpokes = 6,
        frontWidthRatio = 0.68f, frontRoofWidthRatio = 0.52f
    )
    VehicleDesignId.CROSSOVER -> FourWheelerSpec(
        bodyLeft = 0.11f, bodyRight = 0.90f, bottomY = 0.70f, beltY = 0.46f, hoodY = 0.48f,
        roofY = 0.26f, rearRoofX = 0.30f, frontRoofX = 0.58f, hoodStartX = 0.72f,
        trunkShelfX = 0.16f, trunkY = 0.44f, wheelLeftX = 0.27f, wheelRightX = 0.74f, wheelRadius = 0.130f,
        hasCladding = true, hasSpoiler = true, hasThirdWindow = true, alloySpokes = 5,
        frontWidthRatio = 0.63f, frontRoofWidthRatio = 0.44f
    )
    VehicleDesignId.COUPE -> FourWheelerSpec(
        bodyLeft = 0.10f, bodyRight = 0.91f, bottomY = 0.74f, beltY = 0.51f, hoodY = 0.53f,
        roofY = 0.32f, rearRoofX = 0.35f, frontRoofX = 0.55f, hoodStartX = 0.68f,
        trunkShelfX = 0.16f, trunkY = 0.49f, wheelLeftX = 0.27f, wheelRightX = 0.74f, wheelRadius = 0.125f,
        hasSpoiler = true, isTwoDoor = true, caliperColor = Color(0xFFEF4444), alloySpokes = 6,
        frontWidthRatio = 0.64f, frontRoofWidthRatio = 0.40f
    )
    VehicleDesignId.SPORTS_CAR -> FourWheelerSpec(
        bodyLeft = 0.09f, bodyRight = 0.92f, bottomY = 0.75f, beltY = 0.53f, hoodY = 0.56f,
        roofY = 0.35f, rearRoofX = 0.37f, frontRoofX = 0.56f, hoodStartX = 0.70f,
        trunkShelfX = 0.15f, trunkY = 0.50f, wheelLeftX = 0.27f, wheelRightX = 0.74f, wheelRadius = 0.128f,
        hasSpoiler = true, isTwoDoor = true, caliperColor = Color(0xFFEF4444), alloySpokes = 7,
        frontWidthRatio = 0.68f, frontRoofWidthRatio = 0.40f
    )
    VehicleDesignId.SUPERCAR -> FourWheelerSpec(
        bodyLeft = 0.08f, bodyRight = 0.93f, bottomY = 0.76f, beltY = 0.55f, hoodY = 0.60f,
        roofY = 0.38f, rearRoofX = 0.42f, frontRoofX = 0.59f, hoodStartX = 0.73f,
        trunkShelfX = 0.14f, trunkY = 0.52f, wheelLeftX = 0.26f, wheelRightX = 0.75f, wheelRadius = 0.130f,
        hasGtWing = true, isTwoDoor = true, caliperColor = Color(0xFFF59E0B), alloySpokes = 10,
        frontWidthRatio = 0.72f, frontRoofWidthRatio = 0.38f
    )
    VehicleDesignId.CONVERTIBLE -> FourWheelerSpec(
        bodyLeft = 0.10f, bodyRight = 0.91f, bottomY = 0.75f, beltY = 0.52f, hoodY = 0.54f,
        roofY = 0.36f, rearRoofX = 0.36f, frontRoofX = 0.59f, hoodStartX = 0.69f,
        trunkShelfX = 0.14f, trunkY = 0.51f, wheelLeftX = 0.27f, wheelRightX = 0.74f, wheelRadius = 0.124f,
        isConvertible = true, isTwoDoor = true, caliperColor = Color(0xFFEF4444), alloySpokes = 6,
        frontWidthRatio = 0.65f, frontRoofWidthRatio = 0.41f
    )
    VehicleDesignId.MPV -> FourWheelerSpec(
        bodyLeft = 0.09f, bodyRight = 0.91f, bottomY = 0.71f, beltY = 0.45f, hoodY = 0.49f,
        roofY = 0.21f, rearRoofX = 0.16f, frontRoofX = 0.62f, hoodStartX = 0.76f,
        trunkShelfX = 0.11f, trunkY = 0.43f, wheelLeftX = 0.25f, wheelRightX = 0.76f, wheelRadius = 0.124f,
        hasRoofRails = true, hasThirdWindow = true, alloySpokes = 5,
        frontWidthRatio = 0.63f, frontRoofWidthRatio = 0.49f
    )
    VehicleDesignId.PICKUP_TRUCK -> FourWheelerSpec(
        bodyLeft = 0.08f, bodyRight = 0.92f, bottomY = 0.67f, beltY = 0.44f, hoodY = 0.45f,
        roofY = 0.21f, rearRoofX = 0.40f, frontRoofX = 0.62f, hoodStartX = 0.73f,
        trunkShelfX = 0.09f, trunkY = 0.44f, wheelLeftX = 0.24f, wheelRightX = 0.76f, wheelRadius = 0.140f,
        hasCladding = true, isPickup = true, alloySpokes = 6,
        frontWidthRatio = 0.68f, frontRoofWidthRatio = 0.50f
    )
    VehicleDesignId.OFF_ROAD_SUV -> FourWheelerSpec(
        bodyLeft = 0.14f, bodyRight = 0.89f, bottomY = 0.65f, beltY = 0.41f, hoodY = 0.41f,
        roofY = 0.18f, rearRoofX = 0.18f, frontRoofX = 0.59f, hoodStartX = 0.67f,
        trunkShelfX = 0.14f, trunkY = 0.39f, wheelLeftX = 0.28f, wheelRightX = 0.74f, wheelRadius = 0.144f,
        hasCladding = true, hasRoofRails = true, hasSpareWheel = true, hasThirdWindow = true, alloySpokes = 5,
        frontWidthRatio = 0.66f, frontRoofWidthRatio = 0.53f
    )
    VehicleDesignId.ELECTRIC_HATCHBACK -> FourWheelerSpec(
        bodyLeft = 0.14f, bodyRight = 0.87f, bottomY = 0.72f, beltY = 0.48f, hoodY = 0.51f,
        roofY = 0.27f, rearRoofX = 0.24f, frontRoofX = 0.57f, hoodStartX = 0.72f,
        trunkShelfX = 0.16f, trunkY = 0.44f, wheelLeftX = 0.28f, wheelRightX = 0.74f, wheelRadius = 0.120f,
        isEvAero = true, caliperColor = Color(0xFFC1FF57), alloySpokes = 5,
        frontWidthRatio = 0.58f, frontRoofWidthRatio = 0.42f
    )
    VehicleDesignId.ELECTRIC_SEDAN -> FourWheelerSpec(
        bodyLeft = 0.09f, bodyRight = 0.91f, bottomY = 0.74f, beltY = 0.50f, hoodY = 0.53f,
        roofY = 0.30f, rearRoofX = 0.30f, frontRoofX = 0.57f, hoodStartX = 0.72f,
        trunkShelfX = 0.15f, trunkY = 0.48f, wheelLeftX = 0.26f, wheelRightX = 0.75f, wheelRadius = 0.124f,
        isEvAero = true, caliperColor = Color(0xFFC1FF57), alloySpokes = 6,
        frontWidthRatio = 0.63f, frontRoofWidthRatio = 0.42f
    )
    VehicleDesignId.ELECTRIC_SUV -> FourWheelerSpec(
        bodyLeft = 0.11f, bodyRight = 0.90f, bottomY = 0.69f, beltY = 0.44f, hoodY = 0.46f,
        roofY = 0.22f, rearRoofX = 0.24f, frontRoofX = 0.58f, hoodStartX = 0.72f,
        trunkShelfX = 0.14f, trunkY = 0.42f, wheelLeftX = 0.27f, wheelRightX = 0.75f, wheelRadius = 0.134f,
        hasCladding = true, hasRoofRails = true, hasSpoiler = true, hasThirdWindow = true,
        isEvAero = true, caliperColor = Color(0xFFC1FF57), alloySpokes = 5,
        frontWidthRatio = 0.65f, frontRoofWidthRatio = 0.47f
    )
    VehicleDesignId.ELECTRIC_CROSSOVER -> FourWheelerSpec(
        // Distinct sculpted fastback-crossover silhouette (e.g. Ioniq 5 / EV6 / Curvv EV)
        bodyLeft = 0.10f, bodyRight = 0.91f, bottomY = 0.70f, beltY = 0.46f, hoodY = 0.49f,
        roofY = 0.25f, rearRoofX = 0.28f, frontRoofX = 0.58f, hoodStartX = 0.73f,
        trunkShelfX = 0.15f, trunkY = 0.43f, wheelLeftX = 0.26f, wheelRightX = 0.76f, wheelRadius = 0.132f,
        hasCladding = true, hasSpoiler = true, hasThirdWindow = true,
        isEvAero = true, isPixelEv = true, caliperColor = Color(0xFFC1FF57), alloySpokes = 5,
        frontWidthRatio = 0.65f, frontRoofWidthRatio = 0.45f
    )
    else -> fourWheelerSpec(VehicleDesignId.SEDAN)
}

private fun DrawScope.drawFourWheelerSideOr3Q(
    spec: FourWheelerSpec,
    palette: PaintPalette,
    isElectric: Boolean,
    is3Q: Boolean,
    isRear3Q: Boolean,
    wheelRotationDegrees: Float
) {
    val w = size.width
    val h = size.height
    val wheelR = h * spec.wheelRadius
    val wheelCenterY = h * 0.72f
    val rearWheelCx = w * spec.wheelLeftX
    val frontWheelCx = w * spec.wheelRightX

    // Perspective 3/4 subtle depth hint: far-side front wheel edge & deeper nose/rear fascia
    val perspectiveLead = if (is3Q) w * 0.035f else 0f
    if (is3Q) {
        drawCircle(
            color = Color(0xFF0A0F1A),
            radius = wheelR * 0.86f,
            center = Offset(frontWheelCx + w * 0.055f, wheelCenterY - h * 0.015f)
        )
        drawCircle(
            color = Color(0xFF0A0F1A),
            radius = wheelR * 0.80f,
            center = Offset(rearWheelCx + w * 0.045f, wheelCenterY - h * 0.02f)
        )
    }

    // Rear-mounted spare wheel for Off-Road SUV
    if (spec.hasSpareWheel) {
        drawRoundRect(
            color = Color(0xFF111827),
            topLeft = Offset(w * (spec.bodyLeft - 0.055f), h * 0.34f),
            size = Size(w * 0.068f, h * 0.28f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = palette.midShadow,
            topLeft = Offset(w * (spec.bodyLeft - 0.045f), h * 0.39f),
            size = Size(w * 0.032f, h * 0.18f),
            cornerRadius = CornerRadius(6f, 6f)
        )
    }

    // Roof rails (SUV / Crossover / MPV / Off-Road)
    if (spec.hasRoofRails) {
        drawLine(
            color = Color(0xFF94A3B8),
            start = Offset(w * (spec.rearRoofX + 0.02f), h * (spec.roofY - 0.018f)),
            end = Offset(w * (spec.frontRoofX - 0.02f), h * (spec.roofY - 0.018f)),
            strokeWidth = 3.2f,
            cap = StrokeCap.Round
        )
    }

    // GT Rear Wing (Supercar)
    if (spec.hasGtWing) {
        val wingPath = Path().apply {
            moveTo(w * (spec.bodyLeft + 0.04f), h * spec.trunkY)
            lineTo(w * (spec.bodyLeft + 0.02f), h * (spec.roofY + 0.04f))
            lineTo(w * (spec.bodyLeft + 0.11f), h * (spec.roofY + 0.055f))
            lineTo(w * (spec.bodyLeft + 0.08f), h * spec.trunkY)
            close()
        }
        drawPath(wingPath, color = Color(0xFF0F172A))
        drawLine(
            color = palette.base,
            start = Offset(w * (spec.bodyLeft - 0.01f), h * (spec.roofY + 0.04f)),
            end = Offset(w * (spec.bodyLeft + 0.13f), h * (spec.roofY + 0.058f)),
            strokeWidth = 5.5f,
            cap = StrokeCap.Round
        )
    }

    // Convertible open cockpit headrests & roll hoops
    if (spec.isConvertible) {
        drawRoundRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(w * 0.41f, h * 0.41f),
            size = Size(w * 0.06f, h * 0.11f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawArc(
            color = Color(0xFFCBD5E1),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.37f, h * 0.41f),
            size = Size(w * 0.055f, h * 0.10f),
            style = Stroke(width = 3.2f)
        )
    }

    // Sculpted primary vehicle body path with smooth cubic curves
    val bodyPath = Path().apply {
        val leftX = w * spec.bodyLeft
        val rightX = w * (spec.bodyRight + if (is3Q) 0.02f else 0f)
        val sillY = h * spec.bottomY
        val beltY = h * spec.beltY
        val hoodY = h * spec.hoodY
        val roofY = h * spec.roofY

        moveTo(leftX + w * 0.02f, sillY)
        // Rear bumper curve up to rear deck
        cubicTo(
            leftX - w * 0.01f, sillY - h * 0.04f,
            leftX - w * 0.005f, h * spec.trunkY + h * 0.06f,
            w * spec.trunkShelfX, h * spec.trunkY
        )

        if (spec.isPickup) {
            // Flat cargo bed top rail up to cab rear pillar
            lineTo(w * (spec.rearRoofX + 0.02f), h * spec.trunkY)
            lineTo(w * spec.rearRoofX, roofY + h * 0.02f)
            quadraticTo(w * spec.rearRoofX, roofY, w * (spec.rearRoofX + 0.05f), roofY)
            lineTo(w * spec.frontRoofX, roofY)
            // Windshield rake to hood
            cubicTo(
                w * (spec.frontRoofX + 0.05f), roofY + h * 0.01f,
                w * (spec.hoodStartX - 0.02f), hoodY - h * 0.04f,
                w * spec.hoodStartX, hoodY
            )
        } else if (spec.isConvertible) {
            // Sleek open rear tonneau deck + raked windscreen pillar
            lineTo(w * 0.48f, beltY)
            lineTo(w * spec.frontRoofX, roofY)
            lineTo(w * (spec.frontRoofX + 0.025f), roofY)
            lineTo(w * spec.hoodStartX, hoodY)
        } else {
            // Rear pillar (fastback / hatchback / sedan / SUV) up to roofline
            cubicTo(
                w * (spec.trunkShelfX + 0.04f), h * spec.trunkY - h * 0.04f,
                w * (spec.rearRoofX - 0.04f), roofY + h * 0.02f,
                w * spec.rearRoofX, roofY
            )
            // Sculpted roof arch
            cubicTo(
                w * ((spec.rearRoofX + spec.frontRoofX) * 0.5f), roofY - h * 0.022f,
                w * (spec.frontRoofX - 0.04f), roofY - h * 0.01f,
                w * spec.frontRoofX, roofY + h * 0.01f
            )
            // Sloped windshield to hood cowl
            cubicTo(
                w * (spec.frontRoofX + 0.05f), roofY + h * 0.03f,
                w * (spec.hoodStartX - 0.03f), hoodY - h * 0.05f,
                w * spec.hoodStartX, hoodY
            )
        }

        // Sculpted hood down to nose & front bumper
        cubicTo(
            w * (spec.hoodStartX + 0.10f), hoodY - h * 0.01f,
            rightX - w * 0.03f, hoodY + h * 0.035f,
            rightX, hoodY + h * 0.105f
        )
        // Front chin & lower splitter
        cubicTo(
            rightX + w * 0.008f, sillY - h * 0.04f,
            rightX - w * 0.015f, sillY,
            rightX - w * 0.045f, sillY
        )
        // Underbody sill line back to rear
        lineTo(leftX + w * 0.02f, sillY)
        close()
    }

    // Metallic / Satin Paint Fill (ONLY body paint!)
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to palette.highlight,
                0.32f to palette.base,
                0.68f to palette.midShadow,
                1.0f to palette.deepShadow
            ),
            startY = h * spec.roofY,
            endY = h * spec.bottomY
        )
    )

    // Subtle body panel rim outline
    drawPath(
        path = bodyPath,
        color = Color.White.copy(alpha = palette.specularAlpha * 0.55f),
        style = Stroke(width = 1.6f, join = StrokeJoin.Round)
    )

    // Roof lip spoiler
    if (spec.hasSpoiler) {
        drawLine(
            color = palette.deepShadow,
            start = Offset(w * (spec.rearRoofX - 0.045f), h * (spec.roofY + 0.005f)),
            end = Offset(w * (spec.rearRoofX + 0.02f), h * (spec.roofY + 0.008f)),
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )
    }

    // Sculpted side shoulder crease & paint reflection streak
    val shoulderPath = Path().apply {
        val startX = w * (spec.bodyLeft + 0.05f)
        val endX = w * (spec.bodyRight - 0.04f)
        moveTo(startX, h * (spec.beltY + 0.045f))
        cubicTo(
            w * 0.42f, h * (spec.beltY + 0.03f),
            w * 0.62f, h * (spec.beltY + 0.04f),
            endX, h * (spec.hoodY + 0.05f)
        )
    }
    drawPath(
        path = shoulderPath,
        brush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                Color.White.copy(alpha = palette.specularAlpha),
                Color.White.copy(alpha = palette.specularAlpha * 0.65f),
                Color.Transparent
            )
        ),
        style = Stroke(width = 2.6f, cap = StrokeCap.Round)
    )

    // Ioniq-5-style diagonal origami Z-crease on Electric Crossover
    if (spec.isPixelEv) {
        drawLine(
            color = palette.deepShadow.copy(alpha = 0.55f),
            start = Offset(w * 0.36f, h * (spec.beltY + 0.03f)),
            end = Offset(w * 0.63f, h * (spec.bottomY - 0.05f)),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.24f),
            start = Offset(w * 0.36f, h * (spec.beltY + 0.022f)),
            end = Offset(w * 0.63f, h * (spec.bottomY - 0.058f)),
            strokeWidth = 1.4f,
            cap = StrokeCap.Round
        )
    }

    // Lower rocker shadow / SUV dark cladding strip
    val rockerColor = if (spec.hasCladding) Color(0xFF151C28) else palette.deepShadow
    drawRoundRect(
        color = rockerColor,
        topLeft = Offset(w * (spec.bodyLeft + 0.02f), h * (spec.bottomY - 0.048f)),
        size = Size(w * (spec.bodyRight - spec.bodyLeft - 0.02f) + perspectiveLead * 0.4f, h * 0.048f),
        cornerRadius = CornerRadius(8f, 8f)
    )

    // EV luminous lower aero sill accent (subtle lime/cyan signature)
    if (isElectric || spec.isEvAero) {
        drawLine(
            color = Color(0xFFC1FF57).copy(alpha = 0.72f),
            start = Offset(w * (spec.wheelLeftX + 0.10f), h * (spec.bottomY - 0.025f)),
            end = Offset(w * (spec.wheelRightX - 0.10f), h * (spec.bottomY - 0.025f)),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
    }

    // Greenhouse (Tinted Windscreen + Side Windows + Specular Reflection + Pillars)
    if (!spec.isConvertible) {
        val glassLeft = if (spec.isPickup) w * (spec.rearRoofX + 0.02f) else w * (spec.rearRoofX - 0.02f)
        val glassRight = w * (spec.hoodStartX - 0.015f)
        val glassTop = h * (spec.roofY + 0.032f)
        val glassBottom = h * (spec.beltY + 0.008f)

        val greenhouse = Path().apply {
            moveTo(glassLeft, glassBottom)
            cubicTo(
                glassLeft + w * 0.02f, glassTop + h * 0.02f,
                w * (spec.rearRoofX + 0.02f), glassTop,
                w * (spec.rearRoofX + 0.05f), glassTop
            )
            lineTo(w * (spec.frontRoofX - 0.01f), glassTop)
            lineTo(glassRight, glassBottom)
            close()
        }
        drawPath(
            path = greenhouse,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF0A1221), Color(0xFF1A2942), Color(0xFF0C1526)),
                start = Offset(glassLeft, glassTop),
                end = Offset(glassRight, glassBottom)
            )
        )

        // Diagonal glossy glass highlight reflection
        val glare = Path().apply {
            val midX = (glassLeft + glassRight) * 0.52f
            moveTo(midX - w * 0.04f, glassBottom)
            lineTo(midX + w * 0.015f, glassTop + 2f)
            lineTo(midX + w * 0.055f, glassTop + 2f)
            lineTo(midX, glassBottom)
            close()
        }
        drawPath(glare, color = Color.White.copy(alpha = 0.14f))

        // Glossy black B-pillar (and C-pillar for 3-window SUVs/MPVs)
        if (!spec.isTwoDoor && !spec.isPickup) {
            val bPillarX = w * ((spec.rearRoofX + spec.frontRoofX) * 0.50f)
            drawLine(
                color = Color(0xFF090E18),
                start = Offset(bPillarX, glassTop),
                end = Offset(bPillarX - w * 0.012f, glassBottom),
                strokeWidth = 4.2f
            )
        }
        if (spec.hasThirdWindow) {
            val cPillarX = w * (spec.rearRoofX + 0.06f)
            drawLine(
                color = Color(0xFF090E18),
                start = Offset(cPillarX, glassTop),
                end = Offset(cPillarX - w * 0.018f, glassBottom),
                strokeWidth = 4.6f
            )
        }

        // Front 3/4 extra windscreen wrap depth
        if (is3Q) {
            val frontWindWrap = Path().apply {
                moveTo(w * (spec.frontRoofX - 0.01f), glassTop)
                lineTo(w * (spec.frontRoofX + 0.025f), glassTop + h * 0.008f)
                lineTo(w * (spec.hoodStartX + 0.015f), glassBottom + h * 0.006f)
                lineTo(glassRight, glassBottom)
                close()
            }
            drawPath(frontWindWrap, color = Color(0xFF233654).copy(alpha = 0.72f))
        }

        // Subtle chrome / dark window trim
        drawPath(
            path = greenhouse,
            color = Color(0xFF94A3B8).copy(alpha = 0.34f),
            style = Stroke(width = 1.4f, join = StrokeJoin.Round)
        )
    } else {
        // Convertible raked glass windscreen
        drawLine(
            color = Color(0xFF60A5FA).copy(alpha = 0.45f),
            start = Offset(w * (spec.frontRoofX + 0.008f), h * (spec.roofY + 0.005f)),
            end = Offset(w * (spec.hoodStartX - 0.008f), h * spec.hoodY),
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )
    }

    // Door panel cut lines & flush door handles
    val frontDoorBackX = w * ((spec.wheelLeftX + spec.wheelRightX) * 0.48f)
    val doorTopY = h * (spec.beltY + 0.015f)
    val doorBottomY = h * (spec.bottomY - 0.055f)
    drawLine(
        color = palette.deepShadow.copy(alpha = 0.50f),
        start = Offset(frontDoorBackX, doorTopY),
        end = Offset(frontDoorBackX - w * 0.008f, doorBottomY),
        strokeWidth = 1.3f
    )
    // Front handle
    drawRoundRect(
        color = Color(0xFFE2E8F0).copy(alpha = 0.75f),
        topLeft = Offset(frontDoorBackX + w * 0.025f, h * (spec.beltY + 0.036f)),
        size = Size(w * 0.036f, h * 0.016f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    if (!spec.isTwoDoor && !spec.isPickup) {
        drawRoundRect(
            color = Color(0xFFE2E8F0).copy(alpha = 0.75f),
            topLeft = Offset(frontDoorBackX - w * 0.085f, h * (spec.beltY + 0.036f)),
            size = Size(w * 0.036f, h * 0.016f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }

    // Wing mirror (preserved with dark stem + sculpted housing)
    val mirrorX = w * (spec.hoodStartX - 0.048f)
    val mirrorY = h * (spec.beltY - 0.015f)
    drawRoundRect(
        color = Color(0xFF0F172A),
        topLeft = Offset(mirrorX, mirrorY),
        size = Size(w * 0.042f, h * 0.036f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = palette.highlight,
        topLeft = Offset(mirrorX + 2f, mirrorY + 1.5f),
        size = Size(w * 0.035f, h * 0.016f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    // Front fascia grille & LED Headlight (or Rear fascia on REAR_3Q)
    val noseX = w * (spec.bodyRight + if (is3Q) 0.015f else 0f)
    val lampY = h * (spec.hoodY + 0.055f)
    if (!isRear3Q) {
        // Front LED headlamp + DRL blade
        drawRoundRect(
            color = Color(0xFFE0F2FE),
            topLeft = Offset(noseX - w * 0.082f, lampY),
            size = Size(w * 0.078f, h * 0.038f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawLine(
            color = Color.White,
            start = Offset(noseX - w * 0.076f, lampY + h * 0.012f),
            end = Offset(noseX - w * 0.012f, lampY + h * 0.018f),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )
        // Grille (EV aero closed panel vs ICE dark intake grille)
        drawRoundRect(
            color = if (spec.isEvAero) Color(0xFF1E293B) else Color(0xFF0B1120),
            topLeft = Offset(noseX - w * 0.045f, lampY + h * 0.052f),
            size = Size(w * 0.042f, h * 0.078f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        if (!spec.isEvAero) {
            for (s in 0..2) {
                val sy = lampY + h * (0.068f + s * 0.020f)
                drawLine(
                    color = Color(0xFF64748B),
                    start = Offset(noseX - w * 0.040f, sy),
                    end = Offset(noseX - w * 0.008f, sy),
                    strokeWidth = 1.6f
                )
            }
        }
        // Ruby rear taillight
        val tailX = w * spec.bodyLeft
        drawRoundRect(
            color = Color(0xFFEF4444),
            topLeft = Offset(tailX + w * 0.004f, h * (spec.trunkY + 0.035f)),
            size = Size(w * 0.052f, h * 0.036f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawLine(
            color = Color(0xFFFCA5A5),
            start = Offset(tailX + w * 0.008f, h * (spec.trunkY + 0.050f)),
            end = Offset(tailX + w * 0.048f, h * (spec.trunkY + 0.050f)),
            strokeWidth = 2f,
            cap = StrokeCap.Round
        )
    } else {
        // REAR_3Q emphasizes glowing ruby rear taillight & rear diffuser on the prominent side
        drawRoundRect(
            color = Color(0xFFEF4444),
            topLeft = Offset(noseX - w * 0.088f, lampY),
            size = Size(w * 0.084f, h * 0.042f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawLine(
            color = Color(0xFFFCA5A5),
            start = Offset(noseX - w * 0.082f, lampY + h * 0.020f),
            end = Offset(noseX - w * 0.010f, lampY + h * 0.020f),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
        // Rear diffuser & plate hint
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(noseX - w * 0.052f, h * (spec.bottomY - 0.055f)),
            size = Size(w * 0.048f, h * 0.048f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        // Subtle front headlight at far end
        drawRoundRect(
            color = Color(0xFFE0F2FE),
            topLeft = Offset(w * spec.bodyLeft + w * 0.006f, h * (spec.trunkY + 0.04f)),
            size = Size(w * 0.046f, h * 0.032f),
            cornerRadius = CornerRadius(6f, 6f)
        )
    }

    // Wheel Arch Wells & Optional SUV Cladding + Precision Multi-Spoke Alloy Wheels
    val wheelCenters = listOf(Offset(rearWheelCx, wheelCenterY), Offset(frontWheelCx, wheelCenterY))
    wheelCenters.forEach { center ->
        // Dark arch well
        drawArc(
            color = Color(0xFF070B14),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(center.x - wheelR * 1.18f, center.y - wheelR * 1.18f),
            size = Size(wheelR * 2.36f, wheelR * 2.36f)
        )
        if (spec.hasCladding) {
            drawArc(
                color = Color(0xFF1A2332),
                startAngle = 184f,
                sweepAngle = 172f,
                useCenter = false,
                topLeft = Offset(center.x - wheelR * 1.24f, center.y - wheelR * 1.24f),
                size = Size(wheelR * 2.48f, wheelR * 2.48f),
                style = Stroke(width = wheelR * 0.16f, cap = StrokeCap.Round)
            )
        }
        drawStudioAlloyWheel(
            center = center,
            radius = wheelR,
            spokes = spec.alloySpokes,
            caliperColor = spec.caliperColor,
            rotationDeg = wheelRotationDegrees,
            squashX = if (is3Q) 0.92f else 1f
        )
    }
}

/**
 * True Front-elevation perspective for all 18 Four-Wheelers (Symmetric headlights, grille, mirrors, windscreen, stance).
 */
private fun DrawScope.drawFourWheelerFront(
    spec: FourWheelerSpec,
    palette: PaintPalette,
    isElectric: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val bodyW = w * spec.frontWidthRatio
    val roofW = w * spec.frontRoofWidthRatio
    val leftX = cx - bodyW / 2f
    val rightX = cx + bodyW / 2f
    val roofY = h * spec.roofY
    val hoodY = h * spec.hoodY
    val bottomY = h * spec.bottomY
    val tyreW = bodyW * 0.165f
    val tyreBottom = h * 0.845f

    // Left & Right front tyres
    drawRoundRect(
        color = Color(0xFF0D131F),
        topLeft = Offset(leftX + bodyW * 0.03f, bottomY - h * 0.05f),
        size = Size(tyreW, tyreBottom - (bottomY - h * 0.05f)),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color(0xFF0D131F),
        topLeft = Offset(rightX - bodyW * 0.03f - tyreW, bottomY - h * 0.05f),
        size = Size(tyreW, tyreBottom - (bottomY - h * 0.05f)),
        cornerRadius = CornerRadius(10f, 10f)
    )

    // Left & Right wing mirrors
    val mirrorW = bodyW * 0.12f
    val mirrorH = h * 0.055f
    drawRoundRect(
        color = palette.midShadow,
        topLeft = Offset(cx - roofW / 2f - mirrorW * 0.92f, hoodY - h * 0.06f),
        size = Size(mirrorW, mirrorH),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = palette.midShadow,
        topLeft = Offset(cx + roofW / 2f - mirrorW * 0.08f, hoodY - h * 0.06f),
        size = Size(mirrorW, mirrorH),
        cornerRadius = CornerRadius(10f, 10f)
    )

    // Cabin & Lower Body Silhouette
    val frontBody = Path().apply {
        moveTo(leftX + bodyW * 0.05f, bottomY)
        cubicTo(leftX - bodyW * 0.02f, bottomY - h * 0.05f, leftX, hoodY + h * 0.02f, leftX + bodyW * 0.07f, hoodY)
        if (!spec.isConvertible) {
            lineTo(cx - roofW / 2f, roofY + h * 0.02f)
            quadraticTo(cx, roofY - h * 0.025f, cx + roofW / 2f, roofY + h * 0.02f)
        } else {
            lineTo(cx - roofW * 0.44f, roofY + h * 0.06f)
            lineTo(cx + roofW * 0.44f, roofY + h * 0.06f)
        }
        lineTo(rightX - bodyW * 0.07f, hoodY)
        cubicTo(rightX, hoodY + h * 0.02f, rightX + bodyW * 0.02f, bottomY - h * 0.05f, rightX - bodyW * 0.05f, bottomY)
        close()
    }
    drawPath(
        path = frontBody,
        brush = Brush.verticalGradient(
            listOf(palette.highlight, palette.base, palette.midShadow, palette.deepShadow),
            startY = roofY,
            endY = bottomY
        )
    )
    drawPath(frontBody, Color.White.copy(alpha = palette.specularAlpha * 0.55f), style = Stroke(1.6f))

    // Front Windscreen
    val windPath = Path().apply {
        val topY = if (spec.isConvertible) roofY + h * 0.075f else roofY + h * 0.032f
        moveTo(leftX + bodyW * 0.13f, hoodY - h * 0.01f)
        lineTo(cx - roofW * 0.44f, topY)
        quadraticTo(cx, topY - h * 0.015f, cx + roofW * 0.44f, topY)
        lineTo(rightX - bodyW * 0.13f, hoodY - h * 0.01f)
        close()
    }
    drawPath(
        windPath,
        brush = Brush.linearGradient(listOf(Color(0xFF0A1221), Color(0xFF1F3250), Color(0xFF0C1526)))
    )
    // Windscreen diagonal glare
    drawLine(
        color = Color.White.copy(alpha = 0.16f),
        start = Offset(cx - roofW * 0.18f, hoodY - h * 0.02f),
        end = Offset(cx + roofW * 0.05f, roofY + h * 0.05f),
        strokeWidth = 9f,
        cap = StrokeCap.Round
    )

    // Hood sculpting creases
    drawLine(
        color = Color.White.copy(alpha = palette.specularAlpha * 0.65f),
        start = Offset(cx - bodyW * 0.24f, hoodY + h * 0.01f),
        end = Offset(cx - bodyW * 0.18f, hoodY + h * 0.10f),
        strokeWidth = 1.6f
    )
    drawLine(
        color = Color.White.copy(alpha = palette.specularAlpha * 0.65f),
        start = Offset(cx + bodyW * 0.24f, hoodY + h * 0.01f),
        end = Offset(cx + bodyW * 0.18f, hoodY + h * 0.10f),
        strokeWidth = 1.6f
    )

    // Dual LED Headlamps + DRL signature
    val lampW = bodyW * 0.20f
    val lampH = h * 0.046f
    val lampY = hoodY + h * 0.065f
    listOf(leftX + bodyW * 0.07f, rightX - bodyW * 0.07f - lampW).forEach { lx ->
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(lx - 2f, lampY - 2f),
            size = Size(lampW + 4f, lampH + 4f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = Color(0xFFE0F2FE),
            topLeft = Offset(lx, lampY),
            size = Size(lampW, lampH),
            cornerRadius = CornerRadius(8f, 8f)
        )
    }

    // Center Grille / Sealed EV Aero Fascia + Lightbar
    val grilleW = bodyW * 0.42f
    val grilleH = h * 0.095f
    val grilleTop = lampY + h * 0.025f
    if (isElectric || spec.isEvAero) {
        drawLine(
            color = Color(0xFFE0F2FE).copy(alpha = 0.85f),
            start = Offset(leftX + bodyW * 0.12f, lampY + lampH * 0.45f),
            end = Offset(rightX - bodyW * 0.12f, lampY + lampH * 0.45f),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(cx - grilleW * 0.46f, grilleTop + h * 0.04f),
            size = Size(grilleW * 0.92f, grilleH * 0.56f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawLine(
            color = Color(0xFFC1FF57),
            start = Offset(cx - grilleW * 0.30f, bottomY - h * 0.024f),
            end = Offset(cx + grilleW * 0.30f, bottomY - h * 0.024f),
            strokeWidth = 2.8f,
            cap = StrokeCap.Round
        )
    } else {
        drawRoundRect(
            color = Color(0xFF0B1120),
            topLeft = Offset(cx - grilleW / 2f, grilleTop),
            size = Size(grilleW, grilleH),
            cornerRadius = CornerRadius(10f, 10f)
        )
        for (i in 1..3) {
            val gy = grilleTop + grilleH * (i / 4f)
            drawLine(
                color = Color(0xFF64748B),
                start = Offset(cx - grilleW * 0.42f, gy),
                end = Offset(cx + grilleW * 0.42f, gy),
                strokeWidth = 1.8f
            )
        }
    }

    // Center plate recess
    drawRoundRect(
        color = if (isElectric) Color(0xFF14532D) else Color(0xFFF1F5F9),
        topLeft = Offset(cx - bodyW * 0.13f, bottomY - h * 0.066f),
        size = Size(bodyW * 0.26f, h * 0.042f),
        cornerRadius = CornerRadius(4f, 4f)
    )
}

/**
 * True Rear-elevation perspective for all 18 Four-Wheelers (Symmetric ruby lightbar, rear glass, diffuser, tyres).
 */
private fun DrawScope.drawFourWheelerRear(
    spec: FourWheelerSpec,
    palette: PaintPalette,
    isElectric: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val bodyW = w * spec.frontWidthRatio
    val roofW = w * spec.frontRoofWidthRatio
    val leftX = cx - bodyW / 2f
    val rightX = cx + bodyW / 2f
    val roofY = h * spec.roofY
    val deckY = h * spec.trunkY
    val bottomY = h * spec.bottomY
    val tyreW = bodyW * 0.175f
    val tyreBottom = h * 0.845f

    // Wide stance rear tyres
    drawRoundRect(
        color = Color(0xFF0D131F),
        topLeft = Offset(leftX + bodyW * 0.03f, bottomY - h * 0.05f),
        size = Size(tyreW, tyreBottom - (bottomY - h * 0.05f)),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color(0xFF0D131F),
        topLeft = Offset(rightX - bodyW * 0.03f - tyreW, bottomY - h * 0.05f),
        size = Size(tyreW, tyreBottom - (bottomY - h * 0.05f)),
        cornerRadius = CornerRadius(10f, 10f)
    )

    // Rear body shell
    val rearBody = Path().apply {
        moveTo(leftX + bodyW * 0.05f, bottomY)
        cubicTo(leftX - bodyW * 0.015f, bottomY - h * 0.05f, leftX, deckY + h * 0.02f, leftX + bodyW * 0.07f, deckY)
        lineTo(cx - roofW / 2f, roofY + h * 0.02f)
        quadraticTo(cx, roofY - h * 0.02f, cx + roofW / 2f, roofY + h * 0.02f)
        lineTo(rightX - bodyW * 0.07f, deckY)
        cubicTo(rightX, deckY + h * 0.02f, rightX + bodyW * 0.015f, bottomY - h * 0.05f, rightX - bodyW * 0.05f, bottomY)
        close()
    }
    drawPath(
        rearBody,
        brush = Brush.verticalGradient(
            listOf(palette.highlight, palette.base, palette.midShadow, palette.deepShadow),
            startY = roofY,
            endY = bottomY
        )
    )
    drawPath(rearBody, Color.White.copy(alpha = palette.specularAlpha * 0.5f), style = Stroke(1.6f))

    // Rear Glass
    val rearGlass = Path().apply {
        moveTo(leftX + bodyW * 0.14f, deckY - h * 0.01f)
        lineTo(cx - roofW * 0.43f, roofY + h * 0.035f)
        lineTo(cx + roofW * 0.43f, roofY + h * 0.035f)
        lineTo(rightX - bodyW * 0.14f, deckY - h * 0.01f)
        close()
    }
    drawPath(rearGlass, color = Color(0xFF0C1526))

    // Full-width / twin ruby LED taillights
    val tailY = deckY + h * 0.045f
    val tailH = h * 0.042f
    if (isElectric || spec.isEvAero || spec.hasGtWing) {
        drawRoundRect(
            color = Color(0xFFDC2626),
            topLeft = Offset(leftX + bodyW * 0.07f, tailY),
            size = Size(bodyW * 0.86f, tailH),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawLine(
            color = Color(0xFFFCA5A5),
            start = Offset(leftX + bodyW * 0.10f, tailY + tailH * 0.5f),
            end = Offset(rightX - bodyW * 0.10f, tailY + tailH * 0.5f),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )
    } else {
        val tw = bodyW * 0.24f
        drawRoundRect(Color(0xFFEF4444), Offset(leftX + bodyW * 0.07f, tailY), Size(tw, tailH), CornerRadius(8f, 8f))
        drawRoundRect(Color(0xFFEF4444), Offset(rightX - bodyW * 0.07f - tw, tailY), Size(tw, tailH), CornerRadius(8f, 8f))
    }

    // Off-road SUV center-mounted spare tyre
    if (spec.hasSpareWheel) {
        val spR = h * 0.14f
        drawCircle(Color(0xFF111827), spR, Offset(cx, deckY + h * 0.13f))
        drawCircle(palette.base, spR * 0.62f, Offset(cx, deckY + h * 0.13f))
        drawCircle(Color.White.copy(alpha = 0.25f), spR * 0.62f, Offset(cx, deckY + h * 0.13f), style = Stroke(2f))
    }

    // Lower bumper diffuser & exhausts (ICE) or aero lip (EV)
    drawRoundRect(
        color = Color(0xFF0F172A),
        topLeft = Offset(leftX + bodyW * 0.08f, bottomY - h * 0.068f),
        size = Size(bodyW * 0.84f, h * 0.068f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    if (!isElectric) {
        drawCircle(Color(0xFF94A3B8), h * 0.022f, Offset(leftX + bodyW * 0.18f, bottomY - h * 0.032f), style = Stroke(2.4f))
        drawCircle(Color(0xFF94A3B8), h * 0.022f, Offset(rightX - bodyW * 0.18f, bottomY - h * 0.032f), style = Stroke(2.4f))
    } else {
        drawLine(
            color = Color(0xFFC1FF57),
            start = Offset(cx - bodyW * 0.22f, bottomY - h * 0.022f),
            end = Offset(cx + bodyW * 0.22f, bottomY - h * 0.022f),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
    }

    // Plate recess
    drawRoundRect(
        color = if (isElectric) Color(0xFF14532D) else Color(0xFFF1F5F9),
        topLeft = Offset(cx - bodyW * 0.13f, tailY + tailH + h * 0.03f),
        size = Size(bodyW * 0.26f, h * 0.044f),
        cornerRadius = CornerRadius(4f, 4f)
    )
}

/**
 * Reusable machined alloy wheel with dark tyre, sidewall groove, brake rotor, caliper, and rotated spokes.
 */
private fun DrawScope.drawStudioAlloyWheel(
    center: Offset,
    radius: Float,
    spokes: Int,
    caliperColor: Color,
    rotationDeg: Float,
    squashX: Float = 1f
) {
    withTransform({
        scale(scaleX = squashX, scaleY = 1f, pivot = center)
    }) {
        // Outer rubber tyre
        drawCircle(Color(0xFF111827), radius, center)
        // Sidewall contour highlight
        drawCircle(Color(0xFF334155).copy(alpha = 0.55f), radius * 0.86f, center, style = Stroke(1.8f))
        // Rim barrel
        drawCircle(Color(0xFF0A0F1A), radius * 0.68f, center)
        // Brake rotor disc
        drawCircle(Color(0xFF475569).copy(alpha = 0.55f), radius * 0.48f, center)
        // Brake caliper
        drawArc(
            color = caliperColor,
            startAngle = -35f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.48f, center.y - radius * 0.48f),
            size = Size(radius * 0.96f, radius * 0.96f),
            style = Stroke(width = radius * 0.14f, cap = StrokeCap.Round)
        )
        // Outer machined rim ring
        drawCircle(Color(0xFFCBD5E1), radius * 0.68f, center, style = Stroke(radius * 0.095f))
        // Rotating alloy spokes
        val count = spokes.coerceIn(5, 10)
        for (i in 0 until count) {
            val angleRad = ((i * (360f / count)) + rotationDeg) * PI / 180.0
            val sx = center.x + (cos(angleRad) * radius * 0.64f).toFloat()
            val sy = center.y + (sin(angleRad) * radius * 0.64f).toFloat()
            drawLine(
                color = Color(0xFFE2E8F0),
                start = center,
                end = Offset(sx, sy),
                strokeWidth = (radius * 0.11f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
        }
        // Center hub cap
        drawCircle(Color(0xFF1E293B), radius * 0.20f, center)
        drawCircle(Color(0xFFE2E8F0), radius * 0.09f, center)
    }
}

// ==============================================================================================
// B. TWO-WHEELER STUDIO ENGINE (9 DISTINCT MOTORCYCLE & SCOOTER DESIGNS: 19–27)
// ==============================================================================================

private enum class TwoWheelerStyle {
    COMMUTER,
    SPORT,
    SUPERBIKE,
    NAKED,
    CRUISER,
    ADVENTURE,
    PETROL_SCOOTER,
    ELECTRIC_SCOOTER,
    MAXI_SCOOTER
}

private data class TwoWheelerSpec(
    val style: TwoWheelerStyle,
    val rearWheelX: Float,
    val frontWheelX: Float,
    val wheelY: Float,
    val rearWheelR: Float,
    val frontWheelR: Float,
    val seatY: Float,
    val barX: Float,
    val barY: Float,
    val hasWindscreen: Boolean = false,
    val hasExhaust: Boolean = true,
    val isStepThrough: Boolean = false
)

private fun twoWheelerSpec(id: VehicleDesignId): TwoWheelerSpec = when (id) {
    VehicleDesignId.COMMUTER_MOTORCYCLE -> TwoWheelerSpec(
        style = TwoWheelerStyle.COMMUTER, rearWheelX = 0.27f, frontWheelX = 0.74f, wheelY = 0.70f,
        rearWheelR = 0.145f, frontWheelR = 0.145f, seatY = 0.45f, barX = 0.65f, barY = 0.30f
    )
    VehicleDesignId.SPORTS_MOTORCYCLE -> TwoWheelerSpec(
        style = TwoWheelerStyle.SPORT, rearWheelX = 0.26f, frontWheelX = 0.75f, wheelY = 0.70f,
        rearWheelR = 0.150f, frontWheelR = 0.148f, seatY = 0.43f, barX = 0.66f, barY = 0.33f,
        hasWindscreen = true
    )
    VehicleDesignId.SUPERBIKE -> TwoWheelerSpec(
        style = TwoWheelerStyle.SUPERBIKE, rearWheelX = 0.25f, frontWheelX = 0.76f, wheelY = 0.71f,
        rearWheelR = 0.158f, frontWheelR = 0.150f, seatY = 0.44f, barX = 0.67f, barY = 0.34f,
        hasWindscreen = true
    )
    VehicleDesignId.NAKED_MOTORCYCLE -> TwoWheelerSpec(
        style = TwoWheelerStyle.NAKED, rearWheelX = 0.27f, frontWheelX = 0.74f, wheelY = 0.70f,
        rearWheelR = 0.152f, frontWheelR = 0.148f, seatY = 0.44f, barX = 0.64f, barY = 0.31f
    )
    VehicleDesignId.CRUISER_MOTORCYCLE -> TwoWheelerSpec(
        style = TwoWheelerStyle.CRUISER, rearWheelX = 0.24f, frontWheelX = 0.78f, wheelY = 0.71f,
        rearWheelR = 0.150f, frontWheelR = 0.152f, seatY = 0.50f, barX = 0.60f, barY = 0.29f
    )
    VehicleDesignId.ADVENTURE_MOTORCYCLE -> TwoWheelerSpec(
        style = TwoWheelerStyle.ADVENTURE, rearWheelX = 0.26f, frontWheelX = 0.75f, wheelY = 0.70f,
        rearWheelR = 0.152f, frontWheelR = 0.165f, seatY = 0.41f, barX = 0.64f, barY = 0.23f,
        hasWindscreen = true
    )
    VehicleDesignId.PETROL_SCOOTER -> TwoWheelerSpec(
        style = TwoWheelerStyle.PETROL_SCOOTER, rearWheelX = 0.29f, frontWheelX = 0.72f, wheelY = 0.73f,
        rearWheelR = 0.118f, frontWheelR = 0.120f, seatY = 0.46f, barX = 0.67f, barY = 0.27f,
        isStepThrough = true
    )
    VehicleDesignId.ELECTRIC_SCOOTER -> TwoWheelerSpec(
        style = TwoWheelerStyle.ELECTRIC_SCOOTER, rearWheelX = 0.28f, frontWheelX = 0.73f, wheelY = 0.73f,
        rearWheelR = 0.120f, frontWheelR = 0.122f, seatY = 0.45f, barX = 0.66f, barY = 0.27f,
        hasExhaust = false, isStepThrough = true
    )
    VehicleDesignId.MAXI_SCOOTER -> TwoWheelerSpec(
        style = TwoWheelerStyle.MAXI_SCOOTER, rearWheelX = 0.25f, frontWheelX = 0.76f, wheelY = 0.72f,
        rearWheelR = 0.132f, frontWheelR = 0.138f, seatY = 0.47f, barX = 0.65f, barY = 0.26f,
        hasWindscreen = true, isStepThrough = true
    )
    else -> twoWheelerSpec(VehicleDesignId.COMMUTER_MOTORCYCLE)
}

private fun DrawScope.drawTwoWheelerProfile(
    spec: TwoWheelerSpec,
    palette: PaintPalette,
    isElectric: Boolean,
    is3Q: Boolean,
    isRear3Q: Boolean,
    wheelRotationDegrees: Float
) {
    val w = size.width
    val h = size.height
    val rearCenter = Offset(w * spec.rearWheelX, h * spec.wheelY)
    val frontCenter = Offset(w * spec.frontWheelX, h * spec.wheelY)
    val rearR = h * spec.rearWheelR
    val frontR = h * spec.frontWheelR

    // Wheels
    drawStudioAlloyWheel(
        center = rearCenter,
        radius = rearR,
        spokes = if (spec.isStepThrough) 5 else 6,
        caliperColor = if (spec.style == TwoWheelerStyle.SUPERBIKE) Color(0xFFF59E0B) else Color(0xFF94A3B8),
        rotationDeg = wheelRotationDegrees,
        squashX = if (is3Q) 0.94f else 1f
    )
    drawStudioAlloyWheel(
        center = frontCenter,
        radius = frontR,
        spokes = if (spec.isStepThrough) 5 else 6,
        caliperColor = if (spec.style == TwoWheelerStyle.SPORT || spec.style == TwoWheelerStyle.SUPERBIKE) Color(0xFFEF4444) else Color(0xFF94A3B8),
        rotationDeg = wheelRotationDegrees,
        squashX = if (is3Q) 0.94f else 1f
    )

    // Front telescopic / USD fork
    val forkTop = Offset(w * spec.barX, h * spec.barY)
    val forkColor = when (spec.style) {
        TwoWheelerStyle.SUPERBIKE, TwoWheelerStyle.ADVENTURE -> Color(0xFFD97706) // Gold USD forks
        TwoWheelerStyle.CRUISER -> Color(0xFFE2E8F0) // Chrome
        else -> Color(0xFF64748B)
    }
    drawLine(forkColor, forkTop, frontCenter, strokeWidth = 5.5f, cap = StrokeCap.Round)

    // Rear swingarm
    drawLine(
        Color(0xFF334155),
        Offset(w * 0.48f, h * 0.66f),
        rearCenter,
        strokeWidth = 6f,
        cap = StrokeCap.Round
    )

    if (spec.isStepThrough) {
        // ---- SCOOTER ARCHITECTURE (Petrol Scooter / Electric Scooter / Maxi Scooter) ----
        val bodyBrush = Brush.verticalGradient(listOf(palette.highlight, palette.base, palette.midShadow))

        // Floorboard / center tunnel
        if (spec.style == TwoWheelerStyle.MAXI_SCOOTER) {
            val maxiBody = Path().apply {
                moveTo(w * 0.21f, h * 0.51f)
                quadraticTo(w * 0.36f, h * 0.44f, w * 0.50f, h * 0.52f)
                lineTo(w * 0.62f, h * 0.55f)
                lineTo(w * 0.68f, h * 0.33f)
                lineTo(w * 0.78f, h * 0.44f)
                quadraticTo(w * 0.79f, h * 0.58f, w * 0.68f, h * 0.67f)
                lineTo(w * 0.42f, h * 0.68f)
                quadraticTo(w * 0.26f, h * 0.64f, w * 0.21f, h * 0.51f)
                close()
            }
            drawPath(maxiBody, brush = bodyBrush)
            drawPath(maxiBody, Color.White.copy(alpha = palette.specularAlpha * 0.5f), style = Stroke(1.6f))
        } else if (spec.style == TwoWheelerStyle.ELECTRIC_SCOOTER) {
            // Sharp faceted futuristic Ather/Ola EV scooter silhouette!
            val evRear = Path().apply {
                moveTo(w * 0.20f, h * 0.46f)
                lineTo(w * 0.46f, h * 0.46f)
                lineTo(w * 0.48f, h * 0.66f)
                lineTo(w * 0.34f, h * 0.62f)
                lineTo(w * 0.22f, h * 0.52f)
                close()
            }
            drawPath(evRear, brush = bodyBrush)
            drawPath(evRear, Color.White.copy(alpha = palette.specularAlpha * 0.6f), style = Stroke(1.6f))

            // Die-cast exposed rear subframe accent
            drawLine(Color(0xFF94A3B8), Offset(w * 0.34f, h * 0.62f), Offset(w * 0.47f, h * 0.55f), strokeWidth = 4f, cap = StrokeCap.Round)

            // Flat floorboard
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(w * 0.45f, h * 0.635f),
                size = Size(w * 0.19f, h * 0.048f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Lime EV pulse accent on floorboard side
            drawLine(
                color = Color(0xFFC1FF57),
                start = Offset(w * 0.47f, h * 0.658f),
                end = Offset(w * 0.62f, h * 0.658f),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )

            // Sharp angular front apron
            val evApron = Path().apply {
                moveTo(w * 0.60f, h * 0.65f)
                lineTo(w * 0.64f, h * 0.32f)
                lineTo(w * 0.72f, h * 0.35f)
                lineTo(w * 0.76f, h * 0.52f)
                lineTo(w * 0.68f, h * 0.66f)
                close()
            }
            drawPath(evApron, brush = bodyBrush)
            drawPath(evApron, Color.White.copy(alpha = palette.specularAlpha * 0.6f), style = Stroke(1.6f))
        } else {
            // Classic rounded Petrol Scooter silhouette (Activa / Jupiter / Vespa inspired)
            val rearCowl = Path().apply {
                moveTo(w * 0.21f, h * 0.56f)
                cubicTo(w * 0.22f, h * 0.45f, w * 0.38f, h * 0.44f, w * 0.48f, h * 0.48f)
                lineTo(w * 0.49f, h * 0.66f)
                quadraticTo(w * 0.32f, h * 0.67f, w * 0.21f, h * 0.56f)
                close()
            }
            drawPath(rearCowl, brush = bodyBrush)
            drawPath(rearCowl, Color.White.copy(alpha = palette.specularAlpha * 0.5f), style = Stroke(1.5f))

            // Floorboard
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(w * 0.46f, h * 0.64f),
                size = Size(w * 0.18f, h * 0.045f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Curved front apron
            val frontApron = Path().apply {
                moveTo(w * 0.61f, h * 0.65f)
                lineTo(w * 0.64f, h * 0.33f)
                quadraticTo(w * 0.74f, h * 0.38f, w * 0.75f, h * 0.56f)
                lineTo(w * 0.67f, h * 0.66f)
                close()
            }
            drawPath(frontApron, brush = bodyBrush)
            drawPath(frontApron, Color.White.copy(alpha = palette.specularAlpha * 0.5f), style = Stroke(1.5f))
        }

        // Front mudguard
        drawArc(
            color = palette.midShadow,
            startAngle = 200f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = Offset(frontCenter.x - frontR * 1.18f, frontCenter.y - frontR * 1.18f),
            size = Size(frontR * 2.36f, frontR * 2.36f),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )

        // Sculpted scooter seat
        drawRoundRect(
            color = Color(0xFF111827),
            topLeft = Offset(w * 0.25f, h * (spec.seatY - 0.035f)),
            size = Size(w * 0.26f, h * 0.068f),
            cornerRadius = CornerRadius(14f, 14f)
        )

        // Handlebar cowl & mirrors
        drawRoundRect(
            color = palette.highlight,
            topLeft = Offset(w * (spec.barX - 0.03f), h * (spec.barY - 0.03f)),
            size = Size(w * 0.09f, h * 0.065f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawLine(Color(0xFF94A3B8), Offset(w * spec.barX, h * (spec.barY - 0.03f)), Offset(w * (spec.barX - 0.03f), h * (spec.barY - 0.09f)), strokeWidth = 2.6f)
        drawOval(Color(0xFF1E293B), Offset(w * (spec.barX - 0.055f), h * (spec.barY - 0.11f)), Size(w * 0.045f, h * 0.032f))

        // Touring windscreen for Maxi Scooter
        if (spec.hasWindscreen) {
            drawLine(
                color = Color(0xFF93C5FD).copy(alpha = 0.55f),
                start = Offset(w * (spec.barX + 0.04f), h * (spec.barY - 0.01f)),
                end = Offset(w * (spec.barX - 0.02f), h * (spec.barY - 0.13f)),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }

        // LED Headlamp & Ruby Taillight
        drawRoundRect(
            color = if (isRear3Q) Color(0xFFEF4444) else Color(0xFFE0F2FE),
            topLeft = Offset(w * 0.71f, h * (if (spec.style == TwoWheelerStyle.ELECTRIC_SCOOTER) 0.40f else 0.27f)),
            size = Size(w * 0.046f, h * 0.038f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = if (isRear3Q) Color(0xFFE0F2FE) else Color(0xFFEF4444),
            topLeft = Offset(w * 0.20f, h * 0.465f),
            size = Size(w * 0.036f, h * 0.032f),
            cornerRadius = CornerRadius(6f, 6f)
        )

        // Petrol exhaust muffler (absent on Electric Scooter!)
        if (spec.hasExhaust && !isElectric) {
            drawLine(
                color = Color(0xFF94A3B8),
                start = Offset(w * 0.42f, h * 0.70f),
                end = Offset(w * 0.25f, h * 0.65f),
                strokeWidth = 7f,
                cap = StrokeCap.Round
            )
        }
    } else {
        // ---- MOTORCYCLE ARCHITECTURE (Commuter / Sport / Superbike / Naked / Cruiser / Adventure) ----
        // Engine block & crankcase
        drawRoundRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(w * 0.44f, h * 0.50f),
            size = Size(w * 0.16f, h * 0.18f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawCircle(Color(0xFF475569), h * 0.045f, Offset(w * 0.51f, h * 0.62f))

        // Exposed trellis frame accent (Naked / Adventure)
        if (spec.style == TwoWheelerStyle.NAKED || spec.style == TwoWheelerStyle.ADVENTURE) {
            drawLine(palette.accent, Offset(w * 0.43f, h * 0.48f), Offset(w * 0.61f, h * 0.40f), strokeWidth = 3.5f)
            drawLine(palette.accent, Offset(w * 0.45f, h * 0.56f), Offset(w * 0.59f, h * 0.44f), strokeWidth = 2.8f)
        }

        // Exhaust pipe styled per bike type
        if (!isElectric) {
            val exStart = Offset(w * 0.54f, h * 0.66f)
            val exEnd = when (spec.style) {
                TwoWheelerStyle.CRUISER -> Offset(w * 0.19f, h * 0.72f) // Long horizontal chrome pipe
                TwoWheelerStyle.ADVENTURE -> Offset(w * 0.23f, h * 0.49f) // High-mount upswept
                TwoWheelerStyle.SUPERBIKE -> Offset(w * 0.34f, h * 0.64f) // Compact titanium stubby
                else -> Offset(w * 0.24f, h * 0.58f)
            }
            val exColor = if (spec.style == TwoWheelerStyle.CRUISER) Color(0xFFE2E8F0) else Color(0xFF64748B)
            drawLine(exColor, exStart, exEnd, strokeWidth = if (spec.style == TwoWheelerStyle.CRUISER) 8f else 6.5f, cap = StrokeCap.Round)
        }

        // Sculpted Fuel Tank + Fairing / Tail (Painted in user's body color!)
        val bodyBrush = Brush.verticalGradient(listOf(palette.highlight, palette.base, palette.midShadow))
        val tankAndBody = Path().apply {
            when (spec.style) {
                TwoWheelerStyle.SPORT, TwoWheelerStyle.SUPERBIKE -> {
                    // Full aerodynamic fairing + sculpted tank + sharp raised tail
                    moveTo(w * 0.21f, h * 0.37f)
                    lineTo(w * 0.38f, h * 0.44f)
                    cubicTo(w * 0.46f, h * 0.35f, w * 0.58f, h * 0.32f, w * 0.68f, h * 0.36f)
                    lineTo(w * 0.76f, h * 0.42f)
                    cubicTo(w * 0.72f, h * 0.58f, w * 0.62f, h * 0.66f, w * 0.48f, h * 0.66f)
                    lineTo(w * 0.43f, h * 0.51f)
                    lineTo(w * 0.23f, h * 0.42f)
                    close()
                }
                TwoWheelerStyle.CRUISER -> {
                    // Teardrop tank + deep rear fender
                    moveTo(w * 0.45f, h * 0.49f)
                    cubicTo(w * 0.48f, h * 0.34f, w * 0.62f, h * 0.33f, w * 0.66f, h * 0.44f)
                    lineTo(w * 0.52f, h * 0.51f)
                    close()
                }
                TwoWheelerStyle.ADVENTURE -> {
                    // Muscular tall tank + front rally beak + side panels
                    moveTo(w * 0.22f, h * 0.39f)
                    lineTo(w * 0.43f, h * 0.43f)
                    cubicTo(w * 0.49f, h * 0.30f, w * 0.60f, h * 0.28f, w * 0.69f, h * 0.33f)
                    lineTo(w * 0.78f, h * 0.43f) // Rally beak
                    lineTo(w * 0.65f, h * 0.46f)
                    lineTo(w * 0.56f, h * 0.52f)
                    lineTo(w * 0.26f, h * 0.45f)
                    close()
                }
                else -> {
                    // Commuter / Naked sculpted tank + side cowl + tail
                    moveTo(w * 0.22f, h * 0.42f)
                    lineTo(w * 0.44f, h * 0.45f)
                    cubicTo(w * 0.48f, h * 0.34f, w * 0.60f, h * 0.34f, w * 0.65f, h * 0.44f)
                    lineTo(w * 0.58f, h * 0.51f)
                    lineTo(w * 0.26f, h * 0.48f)
                    close()
                }
            }
        }
        drawPath(tankAndBody, brush = bodyBrush)
        drawPath(tankAndBody, Color.White.copy(alpha = palette.specularAlpha * 0.55f), style = Stroke(1.6f))

        // Cruiser deep painted rear & front fenders
        if (spec.style == TwoWheelerStyle.CRUISER) {
            drawArc(
                color = palette.base,
                startAngle = 195f,
                sweepAngle = 135f,
                useCenter = false,
                topLeft = Offset(rearCenter.x - rearR * 1.15f, rearCenter.y - rearR * 1.15f),
                size = Size(rearR * 2.30f, rearR * 2.30f),
                style = Stroke(width = 8f, cap = StrokeCap.Round)
            )
            drawArc(
                color = palette.base,
                startAngle = 215f,
                sweepAngle = 95f,
                useCenter = false,
                topLeft = Offset(frontCenter.x - frontR * 1.14f, frontCenter.y - frontR * 1.14f),
                size = Size(frontR * 2.28f, frontR * 2.28f),
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
        }

        // Superbike aero winglet accent
        if (spec.style == TwoWheelerStyle.SUPERBIKE) {
            drawLine(
                color = Color(0xFF0F172A),
                start = Offset(w * 0.68f, h * 0.44f),
                end = Offset(w * 0.75f, h * 0.41f),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }

        // Rider & pillion seat
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(w * 0.28f, h * spec.seatY),
            size = Size(w * 0.22f, h * 0.055f),
            cornerRadius = CornerRadius(10f, 10f)
        )

        // Windscreen (Sport / Superbike / Adventure)
        if (spec.hasWindscreen) {
            val wsTopY = if (spec.style == TwoWheelerStyle.ADVENTURE) h * 0.16f else h * 0.25f
            drawLine(
                color = Color(0xFF93C5FD).copy(alpha = 0.55f),
                start = Offset(w * (spec.barX + 0.06f), h * (spec.barY + 0.04f)),
                end = Offset(w * (spec.barX - 0.01f), wsTopY),
                strokeWidth = 4.6f,
                cap = StrokeCap.Round
            )
        }

        // Headlamp & Taillight
        val headCenter = Offset(w * (spec.barX + 0.065f), h * (spec.barY + 0.075f))
        drawCircle(if (isRear3Q) Color(0xFFEF4444) else Color(0xFFE0F2FE), h * 0.036f, headCenter)
        drawCircle(if (isRear3Q) Color(0xFFE0F2FE) else Color(0xFFEF4444), h * 0.022f, Offset(w * 0.22f, h * 0.41f))
    }
}

private fun DrawScope.drawTwoWheelerFrontOrRear(
    spec: TwoWheelerSpec,
    palette: PaintPalette,
    isElectric: Boolean,
    isFront: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    // Centre tyre
    drawRoundRect(
        color = Color(0xFF0D131F),
        topLeft = Offset(cx - w * 0.055f, h * 0.48f),
        size = Size(w * 0.11f, h * 0.36f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    // Handlebars + mirrors
    val barSpan = if (spec.style == TwoWheelerStyle.CRUISER || spec.style == TwoWheelerStyle.ADVENTURE) w * 0.24f else w * 0.18f
    drawLine(Color(0xFF94A3B8), Offset(cx - barSpan, h * 0.30f), Offset(cx + barSpan, h * 0.30f), strokeWidth = 5f, cap = StrokeCap.Round)
    drawOval(Color(0xFF1E293B), Offset(cx - barSpan - w * 0.03f, h * 0.21f), Size(w * 0.055f, h * 0.036f))
    drawOval(Color(0xFF1E293B), Offset(cx + barSpan - w * 0.025f, h * 0.21f), Size(w * 0.055f, h * 0.036f))

    // Fairing / Apron body shell
    val cowlW = if (spec.isStepThrough) w * 0.24f else w * 0.21f
    val cowlPath = Path().apply {
        moveTo(cx - cowlW * 0.42f, h * 0.30f)
        lineTo(cx + cowlW * 0.42f, h * 0.30f)
        lineTo(cx + cowlW * 0.52f, h * 0.58f)
        quadraticTo(cx, h * 0.64f, cx - cowlW * 0.52f, h * 0.58f)
        close()
    }
    drawPath(cowlPath, brush = Brush.verticalGradient(listOf(palette.highlight, palette.base, palette.midShadow)))
    drawPath(cowlPath, Color.White.copy(alpha = palette.specularAlpha * 0.5f), style = Stroke(1.6f))

    if (spec.hasWindscreen) {
        drawRoundRect(
            color = Color(0xFF1E3A5F).copy(alpha = 0.72f),
            topLeft = Offset(cx - cowlW * 0.34f, h * 0.18f),
            size = Size(cowlW * 0.68f, h * 0.14f),
            cornerRadius = CornerRadius(14f, 14f)
        )
    }

    if (isFront) {
        // LED Headlamp
        drawRoundRect(
            color = Color(0xFFE0F2FE),
            topLeft = Offset(cx - cowlW * 0.24f, h * 0.37f),
            size = Size(cowlW * 0.48f, h * 0.068f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        if (isElectric) {
            drawLine(Color(0xFFC1FF57), Offset(cx - cowlW * 0.28f, h * 0.47f), Offset(cx + cowlW * 0.28f, h * 0.47f), strokeWidth = 3f, cap = StrokeCap.Round)
        }
    } else {
        // Rear ruby taillight & number plate
        drawRoundRect(
            color = Color(0xFFEF4444),
            topLeft = Offset(cx - cowlW * 0.26f, h * 0.40f),
            size = Size(cowlW * 0.52f, h * 0.052f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = if (isElectric) Color(0xFF14532D) else Color(0xFFF1F5F9),
            topLeft = Offset(cx - cowlW * 0.22f, h * 0.50f),
            size = Size(cowlW * 0.44f, h * 0.065f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}

// ==============================================================================================
// C. COMMERCIAL & THREE-WHEELER ENGINE (6 DISTINCT DESIGNS: 28–33)
// ==============================================================================================

private fun DrawScope.drawCommercialProfile(
    designId: VehicleDesignId,
    palette: PaintPalette,
    isElectric: Boolean,
    is3Q: Boolean,
    isRear3Q: Boolean,
    wheelRotationDegrees: Float
) {
    val w = size.width
    val h = size.height
    val bodyBrush = Brush.verticalGradient(listOf(palette.highlight, palette.base, palette.midShadow, palette.deepShadow))

    when (designId) {
        VehicleDesignId.AUTO_RICKSHAW, VehicleDesignId.ELECTRIC_RICKSHAW -> {
            val isERick = designId == VehicleDesignId.ELECTRIC_RICKSHAW || isElectric
            val rearCenter = Offset(w * 0.30f, h * 0.72f)
            val frontCenter = Offset(w * 0.73f, h * 0.73f)
            val wheelR = h * 0.115f

            // Canopy roof (classic black/striped canvas for Auto, structured EV roof for E-Rickshaw)
            val canopyPath = Path().apply {
                moveTo(w * 0.20f, h * 0.24f)
                quadraticTo(w * 0.48f, h * 0.19f, w * 0.72f, h * 0.25f)
                lineTo(w * 0.70f, h * 0.31f)
                lineTo(w * 0.20f, h * 0.31f)
                close()
            }
            drawPath(canopyPath, color = if (isERick) palette.midShadow else Color(0xFF1E293B))
            if (isERick) {
                drawLine(Color(0xFFC1FF57), Offset(w * 0.22f, h * 0.28f), Offset(w * 0.68f, h * 0.28f), strokeWidth = 3f)
            }

            // Canopy support pillars & windscreen frame
            drawLine(Color(0xFF64748B), Offset(w * 0.24f, h * 0.30f), Offset(w * 0.24f, h * 0.56f), strokeWidth = 3.5f)
            drawLine(Color(0xFF64748B), Offset(w * 0.47f, h * 0.30f), Offset(w * 0.47f, h * 0.56f), strokeWidth = 3.5f)
            drawLine(Color(0xFF94A3B8), Offset(w * 0.68f, h * 0.28f), Offset(w * 0.75f, h * 0.49f), strokeWidth = 4.5f)

            // Interior seats
            drawRoundRect(Color(0xFF1E293B), Offset(w * 0.26f, h * 0.47f), Size(w * 0.15f, h * 0.11f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFF1E293B), Offset(w * 0.53f, h * 0.49f), Size(w * 0.09f, h * 0.10f), CornerRadius(6f, 6f))

            // Painted lower rickshaw body + front nose cowl
            val rickBody = Path().apply {
                moveTo(w * 0.18f, h * 0.68f)
                lineTo(w * 0.19f, h * 0.44f)
                lineTo(w * 0.34f, h * 0.44f)
                lineTo(w * 0.42f, h * 0.58f)
                lineTo(w * 0.62f, h * 0.58f)
                lineTo(w * 0.67f, h * 0.45f)
                lineTo(w * 0.76f, h * 0.48f)
                lineTo(w * 0.79f, h * 0.68f)
                close()
            }
            drawPath(rickBody, brush = bodyBrush)
            drawPath(rickBody, Color.White.copy(alpha = palette.specularAlpha * 0.5f), style = Stroke(1.6f))

            // Front round headlamp & rear taillight
            drawCircle(if (isRear3Q) Color(0xFFEF4444) else Color(0xFFE0F2FE), h * 0.032f, Offset(w * 0.78f, h * 0.56f))
            drawRoundRect(if (isRear3Q) Color(0xFFE0F2FE) else Color(0xFFEF4444), Offset(w * 0.18f, h * 0.54f), Size(w * 0.03f, h * 0.05f), CornerRadius(4f, 4f))

            // Wheels
            drawStudioAlloyWheel(rearCenter, wheelR, 5, Color(0xFF64748B), wheelRotationDegrees, if (is3Q) 0.93f else 1f)
            drawStudioAlloyWheel(frontCenter, wheelR * 0.92f, 5, Color(0xFF64748B), wheelRotationDegrees, if (is3Q) 0.93f else 1f)
        }

        VehicleDesignId.MINI_TRUCK -> {
            val rearCenter = Offset(w * 0.25f, h * 0.72f)
            val frontCenter = Offset(w * 0.77f, h * 0.72f)
            val wheelR = h * 0.118f

            // Chassis rail
            drawRoundRect(Color(0xFF1E293B), Offset(w * 0.10f, h * 0.64f), Size(w * 0.78f, h * 0.06f), CornerRadius(6f, 6f))
            // Open cargo deck with side ribs
            drawRoundRect(
                color = blendColor(palette.midShadow, Color(0xFF334155), 0.35f),
                topLeft = Offset(w * 0.10f, h * 0.45f),
                size = Size(w * 0.47f, h * 0.19f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            for (r in 1..4) {
                val rx = w * (0.10f + r * 0.095f)
                drawLine(Color.White.copy(alpha = 0.16f), Offset(rx, h * 0.46f), Offset(rx, h * 0.63f), strokeWidth = 2f)
            }
            // Forward-control cab (painted)
            val cab = Path().apply {
                moveTo(w * 0.59f, h * 0.68f)
                lineTo(w * 0.59f, h * 0.26f)
                lineTo(w * 0.77f, h * 0.26f)
                lineTo(w * 0.87f, h * 0.48f)
                lineTo(w * 0.88f, h * 0.68f)
                close()
            }
            drawPath(cab, brush = bodyBrush)
            drawPath(cab, Color.White.copy(alpha = palette.specularAlpha * 0.5f), style = Stroke(1.6f))
            // Cab side glass
            val cabGlass = Path().apply {
                moveTo(w * 0.62f, h * 0.47f)
                lineTo(w * 0.62f, h * 0.30f)
                lineTo(w * 0.76f, h * 0.30f)
                lineTo(w * 0.83f, h * 0.47f)
                close()
            }
            drawPath(cabGlass, Color(0xFF0C1526))
            drawRoundRect(Color(0xFFE0F2FE), Offset(w * 0.84f, h * 0.54f), Size(w * 0.04f, h * 0.045f), CornerRadius(6f, 6f))
            drawStudioAlloyWheel(rearCenter, wheelR, 5, Color(0xFF64748B), wheelRotationDegrees, if (is3Q) 0.92f else 1f)
            drawStudioAlloyWheel(frontCenter, wheelR, 5, Color(0xFF64748B), wheelRotationDegrees, if (is3Q) 0.92f else 1f)
        }

        VehicleDesignId.DELIVERY_TRUCK -> {
            val rearCenter = Offset(w * 0.26f, h * 0.72f)
            val frontCenter = Offset(w * 0.77f, h * 0.72f)
            val wheelR = h * 0.125f

            // Tall commercial insulated cargo box
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFFCBD5E1), Color(0xFF94A3B8))),
                topLeft = Offset(w * 0.09f, h * 0.18f),
                size = Size(w * 0.52f, h * 0.48f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Cargo stripe in vehicle paint color
            drawRect(palette.base, Offset(w * 0.09f, h * 0.48f), Size(w * 0.52f, h * 0.06f))
            // Cab-over front cabin
            val cab = Path().apply {
                moveTo(w * 0.63f, h * 0.68f)
                lineTo(w * 0.63f, h * 0.28f)
                lineTo(w * 0.82f, h * 0.28f)
                lineTo(w * 0.89f, h * 0.48f)
                lineTo(w * 0.90f, h * 0.68f)
                close()
            }
            drawPath(cab, brush = bodyBrush)
            val cabWindow = Path().apply {
                moveTo(w * 0.67f, h * 0.47f)
                lineTo(w * 0.67f, h * 0.32f)
                lineTo(w * 0.81f, h * 0.32f)
                lineTo(w * 0.86f, h * 0.47f)
                close()
            }
            drawPath(cabWindow, Color(0xFF0C1526))
            drawRoundRect(Color(0xFFE0F2FE), Offset(w * 0.85f, h * 0.55f), Size(w * 0.045f, h * 0.042f), CornerRadius(6f, 6f))
            drawStudioAlloyWheel(rearCenter, wheelR, 6, Color(0xFF64748B), wheelRotationDegrees, if (is3Q) 0.92f else 1f)
            drawStudioAlloyWheel(frontCenter, wheelR, 6, Color(0xFF64748B), wheelRotationDegrees, if (is3Q) 0.92f else 1f)
        }

        VehicleDesignId.MINIBUS -> {
            val rearCenter = Offset(w * 0.25f, h * 0.72f)
            val frontCenter = Offset(w * 0.77f, h * 0.72f)
            val wheelR = h * 0.120f

            // Roof AC pod
            drawRoundRect(Color(0xFFCBD5E1), Offset(w * 0.36f, h * 0.16f), Size(w * 0.28f, h * 0.055f), CornerRadius(10f, 10f))
            // Tall elongated bus body
            val busBody = Path().apply {
                moveTo(w * 0.08f, h * 0.69f)
                lineTo(w * 0.08f, h * 0.23f)
                quadraticTo(w * 0.08f, h * 0.20f, w * 0.13f, h * 0.20f)
                lineTo(w * 0.82f, h * 0.20f)
                lineTo(w * 0.90f, h * 0.44f)
                lineTo(w * 0.91f, h * 0.69f)
                close()
            }
            drawPath(busBody, brush = bodyBrush)
            drawPath(busBody, Color.White.copy(alpha = palette.specularAlpha * 0.45f), style = Stroke(1.6f))
            // Row of 5 tinted passenger windows
            for (i in 0..4) {
                val wx = w * (0.12f + i * 0.145f)
                drawRoundRect(
                    color = Color(0xFF0C1526),
                    topLeft = Offset(wx, h * 0.26f),
                    size = Size(w * 0.125f, h * 0.18f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            drawRoundRect(Color(0xFFE0F2FE), Offset(w * 0.86f, h * 0.54f), Size(w * 0.045f, h * 0.042f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFFEF4444), Offset(w * 0.08f, h * 0.52f), Size(w * 0.032f, h * 0.07f), CornerRadius(4f, 4f))
            drawStudioAlloyWheel(rearCenter, wheelR, 6, Color(0xFF64748B), wheelRotationDegrees, if (is3Q) 0.92f else 1f)
            drawStudioAlloyWheel(frontCenter, wheelR, 6, Color(0xFF64748B), wheelRotationDegrees, if (is3Q) 0.92f else 1f)
        }

        else -> {
            // PASSENGER_VAN — tall one-box multi-window van with sliding door seam
            val rearCenter = Offset(w * 0.26f, h * 0.72f)
            val frontCenter = Offset(w * 0.76f, h * 0.72f)
            val wheelR = h * 0.122f

            val vanBody = Path().apply {
                moveTo(w * 0.10f, h * 0.70f)
                lineTo(w * 0.11f, h * 0.24f)
                quadraticTo(w * 0.11f, h * 0.21f, w * 0.16f, h * 0.21f)
                lineTo(w * 0.67f, h * 0.21f)
                lineTo(w * 0.82f, h * 0.44f)
                lineTo(w * 0.90f, h * 0.52f)
                lineTo(w * 0.90f, h * 0.70f)
                close()
            }
            drawPath(vanBody, brush = bodyBrush)
            drawPath(vanBody, Color.White.copy(alpha = palette.specularAlpha * 0.5f), style = Stroke(1.6f))
            // 3 wide van windows
            drawRoundRect(Color(0xFF0C1526), Offset(w * 0.15f, h * 0.26f), Size(w * 0.19f, h * 0.19f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFF0C1526), Offset(w * 0.37f, h * 0.26f), Size(w * 0.21f, h * 0.19f), CornerRadius(6f, 6f))
            val frontWin = Path().apply {
                moveTo(w * 0.61f, h * 0.45f)
                lineTo(w * 0.61f, h * 0.26f)
                lineTo(w * 0.68f, h * 0.26f)
                lineTo(w * 0.79f, h * 0.45f)
                close()
            }
            drawPath(frontWin, Color(0xFF0C1526))
            // Sliding door track
            drawLine(palette.deepShadow, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.55f, h * 0.50f), strokeWidth = 2f)
            drawRoundRect(Color(0xFFE0F2FE), Offset(w * 0.84f, h * 0.55f), Size(w * 0.055f, h * 0.042f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFFEF4444), Offset(w * 0.10f, h * 0.50f), Size(w * 0.036f, h * 0.075f), CornerRadius(5f, 5f))
            drawStudioAlloyWheel(rearCenter, wheelR, 5, Color(0xFF64748B), wheelRotationDegrees, if (is3Q) 0.92f else 1f)
            drawStudioAlloyWheel(frontCenter, wheelR, 5, Color(0xFF64748B), wheelRotationDegrees, if (is3Q) 0.92f else 1f)
        }
    }
}

private fun DrawScope.drawCommercialFrontOrRear(
    designId: VehicleDesignId,
    palette: PaintPalette,
    isElectric: Boolean,
    isFront: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val isRick = designId == VehicleDesignId.AUTO_RICKSHAW || designId == VehicleDesignId.ELECTRIC_RICKSHAW
    val boxW = if (isRick) w * 0.42f else w * 0.56f
    val leftX = cx - boxW / 2f
    val topY = h * 0.18f
    val bottomY = h * 0.72f

    // Tyres
    if (isRick && isFront) {
        drawRoundRect(Color(0xFF0D131F), Offset(cx - w * 0.045f, bottomY - h * 0.04f), Size(w * 0.09f, h * 0.16f), CornerRadius(8f, 8f))
    } else {
        drawRoundRect(Color(0xFF0D131F), Offset(leftX + boxW * 0.04f, bottomY - h * 0.04f), Size(boxW * 0.16f, h * 0.16f), CornerRadius(8f, 8f))
        drawRoundRect(Color(0xFF0D131F), Offset(leftX + boxW * 0.80f, bottomY - h * 0.04f), Size(boxW * 0.16f, h * 0.16f), CornerRadius(8f, 8f))
    }

    // Main commercial upright face
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(palette.highlight, palette.base, palette.midShadow)),
        topLeft = Offset(leftX, topY),
        size = Size(boxW, bottomY - topY),
        cornerRadius = CornerRadius(18f, 18f)
    )
    // Windshield / rear window
    drawRoundRect(
        color = Color(0xFF0C1526),
        topLeft = Offset(leftX + boxW * 0.10f, topY + h * 0.06f),
        size = Size(boxW * 0.80f, h * 0.22f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    val lightColor = if (isFront) Color(0xFFE0F2FE) else Color(0xFFEF4444)
    if (isRick && isFront) {
        drawCircle(lightColor, h * 0.042f, Offset(cx, bottomY - h * 0.12f))
    } else {
        drawRoundRect(lightColor, Offset(leftX + boxW * 0.08f, bottomY - h * 0.14f), Size(boxW * 0.18f, h * 0.055f), CornerRadius(6f, 6f))
        drawRoundRect(lightColor, Offset(leftX + boxW * 0.74f, bottomY - h * 0.14f), Size(boxW * 0.18f, h * 0.055f), CornerRadius(6f, 6f))
    }
    drawRoundRect(
        color = if (isElectric) Color(0xFF14532D) else Color(0xFFF1F5F9),
        topLeft = Offset(cx - boxW * 0.18f, bottomY - h * 0.07f),
        size = Size(boxW * 0.36f, h * 0.045f),
        cornerRadius = CornerRadius(4f, 4f)
    )
}

// ==============================================================================================
// D. BICYCLE & ELECTRIC BICYCLE ENGINE (2 DISTINCT DESIGNS: 34–35)
// ==============================================================================================

private fun DrawScope.drawBicycleProfile(
    palette: PaintPalette,
    isElectric: Boolean,
    is3Q: Boolean,
    wheelRotationDegrees: Float
) {
    val w = size.width
    val h = size.height
    val rearCenter = Offset(w * 0.26f, h * 0.67f)
    val frontCenter = Offset(w * 0.74f, h * 0.67f)
    val wheelR = h * 0.175f

    // Spoked bicycle wheels
    listOf(rearCenter, frontCenter).forEach { center ->
        withTransform({ scale(if (is3Q) 0.94f else 1f, 1f, pivot = center) }) {
            drawCircle(Color(0xFF111827), wheelR, center, style = Stroke(width = if (isElectric) 9f else 6.5f))
            drawCircle(Color(0xFF94A3B8), wheelR * 0.89f, center, style = Stroke(width = 2.2f))
            for (i in 0 until 8) {
                val rad = (i * 45f + wheelRotationDegrees) * PI / 180.0
                drawLine(
                    color = Color(0xFFCBD5E1).copy(alpha = 0.45f),
                    start = center,
                    end = Offset(center.x + (cos(rad) * wheelR * 0.86f).toFloat(), center.y + (sin(rad) * wheelR * 0.86f).toFloat()),
                    strokeWidth = 1.4f
                )
            }
            // Rear hub motor on electric bicycle
            val hubR = if (isElectric && center == rearCenter) wheelR * 0.24f else wheelR * 0.10f
            drawCircle(Color(0xFF1E293B), hubR, center)
            drawCircle(if (isElectric) Color(0xFFC1FF57) else Color(0xFFE2E8F0), hubR * 0.35f, center)
        }
    }

    val bb = Offset(w * 0.47f, h * 0.67f)
    val seatCluster = Offset(w * 0.39f, h * 0.39f)
    val headTop = Offset(w * 0.64f, h * 0.36f)
    val headBottom = Offset(w * 0.66f, h * 0.43f)

    // Chainstays & seatstays
    drawLine(palette.midShadow, rearCenter, bb, strokeWidth = 5f, cap = StrokeCap.Round)
    drawLine(palette.base, rearCenter, seatCluster, strokeWidth = 4.5f, cap = StrokeCap.Round)
    // Seat tube & top tube
    drawLine(palette.base, bb, seatCluster, strokeWidth = 6f, cap = StrokeCap.Round)
    drawLine(palette.highlight, seatCluster, headTop, strokeWidth = 6.5f, cap = StrokeCap.Round)
    // Downtube (chunky integrated battery tube for Electric Bicycle!)
    drawLine(
        color = if (isElectric) Color(0xFF0F172A) else palette.base,
        start = bb,
        end = headBottom,
        strokeWidth = if (isElectric) 15f else 6.5f,
        cap = StrokeCap.Round
    )
    if (isElectric) {
        drawLine(Color(0xFFC1FF57), Offset(w * 0.54f, h * 0.58f), Offset(w * 0.62f, h * 0.48f), strokeWidth = 3f, cap = StrokeCap.Round)
    }
    // Head tube & front fork
    drawLine(palette.highlight, headTop, headBottom, strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(Color(0xFF475569), headBottom, frontCenter, strokeWidth = 5.5f, cap = StrokeCap.Round)

    // Saddle & seatpost
    drawLine(Color(0xFF94A3B8), seatCluster, Offset(w * 0.37f, h * 0.31f), strokeWidth = 4f)
    drawRoundRect(Color(0xFF0F172A), Offset(w * 0.32f, h * 0.28f), Size(w * 0.11f, h * 0.04f), CornerRadius(8f, 8f))

    // Stem & handlebars
    drawLine(Color(0xFF94A3B8), headTop, Offset(w * 0.62f, h * 0.28f), strokeWidth = 4.5f, cap = StrokeCap.Round)
    drawLine(Color(0xFF0F172A), Offset(w * 0.58f, h * 0.28f), Offset(w * 0.68f, h * 0.27f), strokeWidth = 5.5f, cap = StrokeCap.Round)

    // Crankset
    drawCircle(Color(0xFF334155), h * 0.055f, bb)
    drawCircle(Color(0xFF94A3B8), h * 0.025f, bb)

    // Front LED lamp for Electric Bicycle
    if (isElectric) {
        drawCircle(Color(0xFFE0F2FE), h * 0.025f, Offset(w * 0.68f, h * 0.36f))
    }
}

private fun DrawScope.drawBicycleFrontOrRear(
    palette: PaintPalette,
    isElectric: Boolean,
    isFront: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    drawRoundRect(Color(0xFF111827), Offset(cx - w * 0.028f, h * 0.44f), Size(w * 0.056f, h * 0.40f), CornerRadius(10f, 10f))
    drawLine(palette.base, Offset(cx, h * 0.30f), Offset(cx, h * 0.56f), strokeWidth = if (isElectric) 10f else 6f, cap = StrokeCap.Round)
    drawLine(Color(0xFF0F172A), Offset(cx - w * 0.20f, h * 0.28f), Offset(cx + w * 0.20f, h * 0.28f), strokeWidth = 6f, cap = StrokeCap.Round)
    if (isFront) {
        drawCircle(Color(0xFFE0F2FE), h * 0.028f, Offset(cx, h * 0.35f))
    } else {
        drawCircle(Color(0xFFEF4444), h * 0.026f, Offset(cx, h * 0.38f))
    }
}
