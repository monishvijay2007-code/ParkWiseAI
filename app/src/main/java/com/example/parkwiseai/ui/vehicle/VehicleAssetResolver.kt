package com.example.parkwiseai.ui.vehicle

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.parkwiseai.R
import com.example.parkwiseai.data.model.Vehicle
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import java.io.File

data class VehicleCatalogRoot(
    @SerializedName("version") val version: Int = 1,
    @SerializedName("manufacturers") val manufacturers: List<VehicleManufacturerEntry> = emptyList()
)

data class VehicleManufacturerEntry(
    @SerializedName("name") val name: String = "",
    @SerializedName("category") val category: String = "CAR",
    @SerializedName("models") val models: List<VehicleModelEntry> = emptyList()
)

data class VehicleModelEntry(
    @SerializedName("name") val name: String = "",
    @SerializedName("designId") val designId: String = "HATCHBACK",
    @SerializedName("fuels") val fuels: List<String> = listOf("PETROL"),
    @SerializedName("variants") val variants: List<String> = emptyList()
)

enum class AssetResolutionTier {
    USER_PHOTO,
    EXACT_MODEL_MAPPED,
    MATCHING_BODY_TYPE,
    GENERIC_FALLBACK
}

data class VehicleRenderDescriptor(
    @param:DrawableRes val renderResId: Int,
    @param:DrawableRes val thumbResId: Int,
    val nativePaintHex: String,
    val nativeHasChromaticPaint: Boolean,
    val isTwoWheeler: Boolean,
    val isModelSpecific: Boolean
)

data class ResolvedVehicleVisual(
    val designId: VehicleDesignId,
    val paintColor: Color,
    val isMatte: Boolean,
    val isElectric: Boolean,
    val customPhotoPath: String?,
    val tier: AssetResolutionTier,
    val representationNote: String,
    @param:DrawableRes val renderResId: Int,
    @param:DrawableRes val thumbResId: Int,
    val nativePaintHex: String,
    val nativeHasChromaticPaint: Boolean,
    val isModelSpecificRender: Boolean
)

/**
 * Reusable VehicleAssetResolver with photorealistic transparent studio renders (26 distinct assets,
 * 52 total drawable files: full-res + optimised thumbnails) mapped across 41 vehicle designs.
 *
 * Resolution priority:
 * 1. User-uploaded vehicle photograph (if file exists locally)
 * 2. Model-specific photorealistic render (strictly Hyundai Ioniq 5, Tata Nexon EV Max, Ather 450X)
 * 3. Matching body-type photorealistic render (honestly labelled "Illustrative <Body Type> render")
 * 4. Suitable category generic photorealistic render
 */
object VehicleAssetResolver {
    private val gson = Gson()

    @Volatile
    private var cachedCatalog: VehicleCatalogRoot? = null

    // Model-specific studio renders (ONLY true for these 3 registered models!)
    private val RENDER_IONIQ5 = VehicleRenderDescriptor(
        renderResId = R.drawable.veh_render_ioniq5_silver,
        thumbResId = R.drawable.veh_thumb_ioniq5_silver,
        nativePaintHex = "#B8C4D4",
        nativeHasChromaticPaint = false,
        isTwoWheeler = false,
        isModelSpecific = true
    )
    private val RENDER_NEXON_EV = VehicleRenderDescriptor(
        renderResId = R.drawable.veh_render_nexon_ev_teal,
        thumbResId = R.drawable.veh_thumb_nexon_ev_teal,
        nativePaintHex = "#1A8698",
        nativeHasChromaticPaint = true,
        isTwoWheeler = false,
        isModelSpecific = true
    )
    private val RENDER_ATHER_450X = VehicleRenderDescriptor(
        renderResId = R.drawable.veh_render_ather_450x_grey,
        thumbResId = R.drawable.veh_thumb_ather_450x_grey,
        nativePaintHex = "#68707D",
        nativeHasChromaticPaint = false,
        isTwoWheeler = true,
        isModelSpecific = true
    )

    // Generic body-type studio renders (23 distinct assets)
    private val RENDER_HATCHBACK = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_hatchback, R.drawable.veh_thumb_gen_hatchback, "#B8C4D4", false, false, false
    )
    private val RENDER_SEDAN = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_sedan, R.drawable.veh_thumb_gen_sedan, "#9FAAB8", false, false, false
    )
    private val RENDER_COMPACT_SUV = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_compact_suv, R.drawable.veh_thumb_gen_compact_suv, "#767E8A", false, false, false
    )
    private val RENDER_FULLSIZE_SUV = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_fullsize_suv, R.drawable.veh_thumb_gen_fullsize_suv, "#8D96A4", false, false, false
    )
    private val RENDER_OFFROAD_SUV = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_offroad_suv, R.drawable.veh_thumb_gen_offroad_suv, "#707884", false, false, false
    )
    private val RENDER_PICKUP_TRUCK = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_pickup_truck, R.drawable.veh_thumb_gen_pickup_truck, "#8D96A4", false, false, false
    )
    private val RENDER_CONVERTIBLE = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_convertible, R.drawable.veh_thumb_gen_convertible, "#A4AEBC", false, false, false
    )
    private val RENDER_ELECTRIC_SPORTS = VehicleRenderDescriptor(
        R.drawable.veh_render_electric_sports_car, R.drawable.veh_thumb_electric_sports_car, "#B8C4D4", false, false, false
    )
    private val RENDER_SUPERCAR = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_supercar, R.drawable.veh_thumb_gen_supercar, "#626B78", false, false, false
    )
    private val RENDER_MPV = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_mpv, R.drawable.veh_thumb_gen_mpv, "#B8C4D4", false, false, false
    )
    private val RENDER_COMMUTER_BIKE = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_commuter_bike, R.drawable.veh_thumb_gen_commuter_bike, "#6D7684", false, true, false
    )
    private val RENDER_NAKED_BIKE = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_naked_bike, R.drawable.veh_thumb_gen_naked_bike, "#6D7684", false, true, false
    )
    private val RENDER_SPORTS_BIKE = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_sports_bike, R.drawable.veh_thumb_gen_sports_bike, "#A8B2C0", false, true, false
    )
    private val RENDER_CRUISER_BIKE = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_cruiser_bike, R.drawable.veh_thumb_gen_cruiser_bike, "#5E6673", false, true, false
    )
    private val RENDER_ADVENTURE_BIKE = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_adventure_bike, R.drawable.veh_thumb_gen_adventure_bike, "#707884", false, true, false
    )
    private val RENDER_TOURING_BIKE = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_touring_bike, R.drawable.veh_thumb_gen_touring_bike, "#B0BAC8", false, true, false
    )
    private val RENDER_CLASSIC_BIKE = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_classic_bike, R.drawable.veh_thumb_gen_classic_bike, "#6A7380", false, true, false
    )
    private val RENDER_PETROL_SCOOTER = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_petrol_scooter, R.drawable.veh_thumb_gen_petrol_scooter, "#E5EAF0", false, true, false
    )
    private val RENDER_MAXI_SCOOTER = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_maxi_scooter, R.drawable.veh_thumb_gen_maxi_scooter, "#626B78", false, true, false
    )
    private val RENDER_AUTO_RICKSHAW = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_auto_rickshaw, R.drawable.veh_thumb_gen_auto_rickshaw, "#147A42", true, false, false
    )
    private val RENDER_E_RICKSHAW = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_electric_rickshaw, R.drawable.veh_thumb_gen_electric_rickshaw, "#148894", true, false, false
    )
    private val RENDER_VAN = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_van, R.drawable.veh_thumb_gen_van, "#B8C4D4", false, false, false
    )
    private val RENDER_TRUCK = VehicleRenderDescriptor(
        R.drawable.veh_render_gen_truck, R.drawable.veh_thumb_gen_truck, "#E8EDF3", false, false, false
    )

    fun loadCatalog(context: Context): VehicleCatalogRoot {
        cachedCatalog?.let { return it }
        return synchronized(this) {
            cachedCatalog?.let { return it }
            val loaded = try {
                val json = context.assets.open("vehicles/indian_vehicle_catalog.json")
                    .bufferedReader()
                    .use { it.readText() }
                gson.fromJson(json, VehicleCatalogRoot::class.java) ?: VehicleCatalogRoot()
            } catch (_: Exception) {
                VehicleCatalogRoot()
            }
            cachedCatalog = loaded
            loaded
        }
    }

    fun manufacturersForCategory(context: Context, group: VehicleCategoryGroup): List<VehicleManufacturerEntry> =
        loadCatalog(context).manufacturers.filter { it.category.equals(group.key, ignoreCase = true) }

    /**
     * Resolves the photorealistic studio render descriptor for any of the 41 [VehicleDesignId] designs.
     * Note: Always returns `isModelSpecific = false` unless explicitly matched by a registered model.
     */
    fun renderForDesign(designId: VehicleDesignId): VehicleRenderDescriptor {
        val base = when (designId) {
            VehicleDesignId.HATCHBACK,
            VehicleDesignId.PREMIUM_HATCHBACK,
            VehicleDesignId.ELECTRIC_HATCHBACK -> RENDER_HATCHBACK
            VehicleDesignId.SEDAN,
            VehicleDesignId.LUXURY_SEDAN,
            VehicleDesignId.ELECTRIC_SEDAN -> RENDER_SEDAN
            VehicleDesignId.COMPACT_SUV -> RENDER_COMPACT_SUV
            VehicleDesignId.ELECTRIC_SUV -> RENDER_NEXON_EV
            VehicleDesignId.FULL_SIZE_SUV -> RENDER_FULLSIZE_SUV
            VehicleDesignId.OFF_ROAD_SUV -> RENDER_OFFROAD_SUV
            VehicleDesignId.CROSSOVER -> RENDER_COMPACT_SUV
            VehicleDesignId.ELECTRIC_CROSSOVER -> RENDER_IONIQ5
            VehicleDesignId.MPV -> RENDER_MPV
            VehicleDesignId.PICKUP_TRUCK -> RENDER_PICKUP_TRUCK
            VehicleDesignId.CONVERTIBLE -> RENDER_CONVERTIBLE
            VehicleDesignId.COUPE,
            VehicleDesignId.SPORTS_CAR,
            VehicleDesignId.ELECTRIC_SPORTS_CAR -> RENDER_ELECTRIC_SPORTS
            VehicleDesignId.SUPERCAR -> RENDER_SUPERCAR
            VehicleDesignId.COMMUTER_MOTORCYCLE -> RENDER_COMMUTER_BIKE
            VehicleDesignId.NAKED_MOTORCYCLE -> RENDER_NAKED_BIKE
            VehicleDesignId.SPORTS_MOTORCYCLE,
            VehicleDesignId.SUPERBIKE,
            VehicleDesignId.ELECTRIC_MOTORCYCLE -> RENDER_SPORTS_BIKE
            VehicleDesignId.CRUISER_MOTORCYCLE -> RENDER_CRUISER_BIKE
            VehicleDesignId.ADVENTURE_MOTORCYCLE -> RENDER_ADVENTURE_BIKE
            VehicleDesignId.TOURING_MOTORCYCLE -> RENDER_TOURING_BIKE
            VehicleDesignId.CLASSIC_MOTORCYCLE -> RENDER_CLASSIC_BIKE
            VehicleDesignId.PETROL_SCOOTER -> RENDER_PETROL_SCOOTER
            VehicleDesignId.ELECTRIC_SCOOTER -> RENDER_ATHER_450X
            VehicleDesignId.MAXI_SCOOTER -> RENDER_MAXI_SCOOTER
            VehicleDesignId.AUTO_RICKSHAW -> RENDER_AUTO_RICKSHAW
            VehicleDesignId.ELECTRIC_RICKSHAW -> RENDER_E_RICKSHAW
            VehicleDesignId.PASSENGER_VAN,
            VehicleDesignId.DELIVERY_VAN,
            VehicleDesignId.MINIBUS -> RENDER_VAN
            VehicleDesignId.MINI_TRUCK,
            VehicleDesignId.DELIVERY_TRUCK,
            VehicleDesignId.COMMERCIAL_TRUCK -> RENDER_TRUCK
            VehicleDesignId.BICYCLE,
            VehicleDesignId.ELECTRIC_BICYCLE -> RENDER_COMMUTER_BIKE
        }
        return base.copy(isModelSpecific = false)
    }

    fun resolve(vehicle: Vehicle, context: Context? = null): ResolvedVehicleVisual {
        val isEv = isVehicleElectric(vehicle)
        val paint = VehiclePaintCatalog.resolveColor(vehicle.color, vehicle.customColorHex)
        val isMatte = VehiclePaintCatalog.isMatteFinish(vehicle.color)
        val validPhoto = vehicle.customPhotoPath?.takeIf { path ->
            path.isNotBlank() && runCatching { File(path).exists() }.getOrDefault(false)
        }

        val (designId, baseTier) = resolveDesignId(
            manufacturer = vehicle.brand,
            model = vehicle.model.ifBlank { vehicle.vehicleName },
            bodyType = vehicle.bodyType,
            vehicleType = vehicle.vehicleType,
            isElectric = isEv,
            context = context
        )

        val identity = "${vehicle.brand} ${vehicle.model} ${vehicle.vehicleName}".lowercase()
        val render = when {
            identity.contains("ioniq 5") || identity.contains("ioniq5") -> RENDER_IONIQ5
            identity.contains("nexon ev") || identity.contains("nexon.ev") -> RENDER_NEXON_EV
            identity.contains("ather 450") || identity.contains("ather450") -> RENDER_ATHER_450X
            else -> renderForDesign(designId)
        }

        if (validPhoto != null) {
            return ResolvedVehicleVisual(
                designId = designId,
                paintColor = paint,
                isMatte = isMatte,
                isElectric = isEv,
                customPhotoPath = validPhoto,
                tier = AssetResolutionTier.USER_PHOTO,
                representationNote = "Personal garage photo",
                renderResId = render.renderResId,
                thumbResId = render.thumbResId,
                nativePaintHex = render.nativePaintHex,
                nativeHasChromaticPaint = render.nativeHasChromaticPaint,
                isModelSpecificRender = false
            )
        }

        val note = when {
            render.isModelSpecific -> "Model-specific studio render"
            else -> "Illustrative ${designId.displayName} render"
        }

        return ResolvedVehicleVisual(
            designId = designId,
            paintColor = paint,
            isMatte = isMatte,
            isElectric = isEv,
            customPhotoPath = null,
            tier = if (render.isModelSpecific) AssetResolutionTier.EXACT_MODEL_MAPPED else baseTier,
            representationNote = note,
            renderResId = render.renderResId,
            thumbResId = render.thumbResId,
            nativePaintHex = render.nativePaintHex,
            nativeHasChromaticPaint = render.nativeHasChromaticPaint,
            isModelSpecificRender = render.isModelSpecific
        )
    }

    fun isVehicleElectric(vehicle: Vehicle): Boolean {
        val ft = vehicle.fuelType.uppercase()
        if (ft == "ELECTRIC" || ft == "EV") return true
        val combined = "${vehicle.vehicleType} ${vehicle.bodyType} ${vehicle.vehicleName} ${vehicle.brand} ${vehicle.model}".lowercase()
        return vehicle.vehicleType.equals("EV", ignoreCase = true) ||
            combined.contains("ioniq") ||
            combined.contains("nexon ev") ||
            combined.contains("ather") ||
            combined.contains("ola s1") ||
            combined.contains("iqube") ||
            combined.contains("chetak") ||
            combined.contains("vida") ||
            combined.contains("ultraviolette") ||
            combined.contains("comet ev") ||
            combined.contains("windsor ev") ||
            combined.contains("zs ev") ||
            combined.contains("tiago.ev") ||
            combined.contains("punch.ev") ||
            combined.contains("taycan") ||
            combined.contains("e-tron") ||
            combined.contains("byd") ||
            combined.contains("electric")
    }

    fun resolveDesignId(
        manufacturer: String,
        model: String,
        bodyType: String,
        vehicleType: String,
        isElectric: Boolean,
        context: Context? = null
    ): Pair<VehicleDesignId, AssetResolutionTier> {
        VehicleDesignId.fromKey(bodyType)?.let { explicit ->
            return explicit to AssetResolutionTier.MATCHING_BODY_TYPE
        }

        val combined = "$manufacturer $model".trim().lowercase()

        if (context != null && combined.isNotBlank()) {
            val catalog = loadCatalog(context)
            for (mfr in catalog.manufacturers) {
                val mfrMatch = manufacturer.isBlank() || mfr.name.equals(manufacturer.trim(), ignoreCase = true) ||
                    combined.contains(mfr.name.lowercase())
                if (!mfrMatch) continue
                for (entry in mfr.models) {
                    if (model.equals(entry.name, ignoreCase = true) || combined.contains(entry.name.lowercase())) {
                        VehicleDesignId.fromKey(entry.designId)?.let { matched ->
                            return matched to AssetResolutionTier.EXACT_MODEL_MAPPED
                        }
                    }
                }
            }
        }

        return inferDesignFromKeywords(combined, vehicleType, isElectric)
    }

    private fun inferDesignFromKeywords(
        text: String,
        vehicleType: String,
        isElectric: Boolean
    ): Pair<VehicleDesignId, AssetResolutionTier> {
        return when {
            text.contains("ioniq") || text.contains("ev6") || text.contains("atto 3") || text.contains("windsor") || text.contains("curvv") || text.contains("c40") ->
                VehicleDesignId.ELECTRIC_CROSSOVER to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("nexon ev") || text.contains("punch.ev") || text.contains("zs ev") || text.contains("xuv400") || text.contains("ex40") || text.contains("ix1") || text.contains("creta electric") ->
                VehicleDesignId.ELECTRIC_SUV to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("taycan") || text.contains("cyberster") || text.contains("electric sports") ->
                VehicleDesignId.ELECTRIC_SPORTS_CAR to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("ather") || text.contains("ola s1") || text.contains("iqube") || text.contains("chetak") || text.contains("vida") || text.contains("activa e") ->
                VehicleDesignId.ELECTRIC_SCOOTER to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("tiago.ev") || text.contains("comet ev") || text.contains("ec3") ->
                VehicleDesignId.ELECTRIC_HATCHBACK to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("seal") || text.contains("i4") || text.contains("tigor.ev") || text.contains("e-tron") ->
                VehicleDesignId.ELECTRIC_SEDAN to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("burgman") || text.contains("aerox") || text.contains("sxr") || text.contains("maxi") ->
                VehicleDesignId.MAXI_SCOOTER to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("activa") || text.contains("jupiter") || text.contains("access") || text.contains("ntorq") || text.contains("dio") || text.contains("scooter") ->
                (if (isElectric) VehicleDesignId.ELECTRIC_SCOOTER else VehicleDesignId.PETROL_SCOOTER) to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("f77") || text.contains("revolt") || text.contains("electric motorcycle") ->
                VehicleDesignId.ELECTRIC_MOTORCYCLE to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("versys") || text.contains("touring") ->
                VehicleDesignId.TOURING_MOTORCYCLE to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("classic 350") || text.contains("classic motorcycle") || text.contains("bullet") || text.contains("interceptor") ->
                VehicleDesignId.CLASSIC_MOTORCYCLE to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("hayabusa") || text.contains("zx-10r") || text.contains("panigale") || text.contains("s 1000 rr") || text.contains("rsv4") || text.contains("superbike") ->
                VehicleDesignId.SUPERBIKE to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("r15") || text.contains("rc 390") || text.contains("rr 310") || text.contains("rs200") || text.contains("rs 457") || text.contains("ninja") || text.contains("gixxer sf") ->
                VehicleDesignId.SPORTS_MOTORCYCLE to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("duke") || text.contains("mt-15") || text.contains("ns200") || text.contains("rtr") || text.contains("speed 400") || text.contains("street triple") || text.contains("monster") || text.contains("naked") ->
                VehicleDesignId.NAKED_MOTORCYCLE to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("meteor") || text.contains("avenger") || text.contains("harley") || text.contains("x440") || text.contains("cb350") || text.contains("cruiser") ->
                VehicleDesignId.CRUISER_MOTORCYCLE to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("himalayan") || text.contains("xpulse") || text.contains("adventure") || text.contains("v-strom") || text.contains("multistrada") || text.contains("gs") ->
                VehicleDesignId.ADVENTURE_MOTORCYCLE to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("thar") || text.contains("jimny") || text.contains("defender") || text.contains("off-road") ->
                VehicleDesignId.OFF_ROAD_SUV to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("hilux") || text.contains("pik-up") || text.contains("pickup") ->
                VehicleDesignId.PICKUP_TRUCK to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("innova") || text.contains("ertiga") || text.contains("carens") || text.contains("triber") || text.contains("mpv") ->
                VehicleDesignId.MPV to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("boxster") || text.contains("z4") || text.contains("convertible") ->
                VehicleDesignId.CONVERTIBLE to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("gt2") || text.contains("supercar") || text.contains("ferrari") || text.contains("lamborghini") ->
                VehicleDesignId.SUPERCAR to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("911") || text.contains("amg gt") || text.contains("sports car") ->
                VehicleDesignId.SPORTS_CAR to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("m4") || text.contains("coupe") ->
                VehicleDesignId.COUPE to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("fortuner") || text.contains("xuv700") || text.contains("scorpio") || text.contains("safari") || text.contains("harrier") || text.contains("hector") || text.contains("kodiaq") ->
                VehicleDesignId.FULL_SIZE_SUV to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("creta") || text.contains("seltos") || text.contains("brezza") || text.contains("venue") || text.contains("sonet") || text.contains("nexon") || text.contains("punch") || text.contains("taigun") || text.contains("kushaq") || text.contains("elevate") || text.contains("suv") ->
                (if (isElectric) VehicleDesignId.ELECTRIC_SUV else VehicleDesignId.COMPACT_SUV) to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("fronx") || text.contains("kiger") || text.contains("basalt") || text.contains("crossover") ->
                (if (isElectric) VehicleDesignId.ELECTRIC_CROSSOVER else VehicleDesignId.CROSSOVER) to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("3 series") || text.contains("c-class") || text.contains("e-class") || text.contains("a4") || text.contains("camry") || text.contains("luxury") ->
                VehicleDesignId.LUXURY_SEDAN to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("city") || text.contains("verna") || text.contains("virtus") || text.contains("slavia") || text.contains("dzire") || text.contains("amaze") || text.contains("sedan") ->
                (if (isElectric) VehicleDesignId.ELECTRIC_SEDAN else VehicleDesignId.SEDAN) to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("baleno") || text.contains("i20") || text.contains("altroz") || text.contains("glanza") ->
                VehicleDesignId.PREMIUM_HATCHBACK to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("swift") || text.contains("tiago") || text.contains("kwid") || text.contains("hatch") ->
                (if (isElectric) VehicleDesignId.ELECTRIC_HATCHBACK else VehicleDesignId.HATCHBACK) to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("treo") || text.contains("e-city") || text.contains("e-tec") || text.contains("electric rickshaw") ->
                VehicleDesignId.ELECTRIC_RICKSHAW to AssetResolutionTier.EXACT_MODEL_MAPPED
            text.contains("rickshaw") || text.contains("auto") || text.contains("ape") ->
                (if (isElectric) VehicleDesignId.ELECTRIC_RICKSHAW else VehicleDesignId.AUTO_RICKSHAW) to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("traveller") || text.contains("minibus") || text.contains("bus") ->
                VehicleDesignId.MINIBUS to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("delivery van") ->
                VehicleDesignId.DELIVERY_VAN to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("commercial truck") ->
                VehicleDesignId.COMMERCIAL_TRUCK to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("407") || text.contains("ecomet") || text.contains("delivery") ->
                VehicleDesignId.DELIVERY_TRUCK to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("ace") || text.contains("dost") || text.contains("intra") || text.contains("mini truck") ->
                VehicleDesignId.MINI_TRUCK to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("winger") || text.contains("eeco") || text.contains("van") ->
                VehicleDesignId.PASSENGER_VAN to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("lectro") || text.contains("emotorad") || text.contains("e-bike") || text.contains("electric bicycle") ->
                VehicleDesignId.ELECTRIC_BICYCLE to AssetResolutionTier.MATCHING_BODY_TYPE
            text.contains("cycle") || text.contains("bicycle") || text.contains("sprint") ->
                (if (isElectric) VehicleDesignId.ELECTRIC_BICYCLE else VehicleDesignId.BICYCLE) to AssetResolutionTier.MATCHING_BODY_TYPE
            vehicleType.contains("Three", true) || vehicleType.contains("Auto", true) ->
                (if (isElectric) VehicleDesignId.ELECTRIC_RICKSHAW else VehicleDesignId.AUTO_RICKSHAW) to AssetResolutionTier.GENERIC_FALLBACK
            vehicleType.contains("Commercial", true) || vehicleType.contains("Truck", true) ->
                VehicleDesignId.MINI_TRUCK to AssetResolutionTier.GENERIC_FALLBACK
            vehicleType.contains("Two", true) || vehicleType.contains("Bike", true) || vehicleType.contains("Motor", true) ->
                (if (isElectric) VehicleDesignId.ELECTRIC_SCOOTER else VehicleDesignId.COMMUTER_MOTORCYCLE) to AssetResolutionTier.GENERIC_FALLBACK
            isElectric ->
                VehicleDesignId.ELECTRIC_CROSSOVER to AssetResolutionTier.GENERIC_FALLBACK
            else ->
                VehicleDesignId.SEDAN to AssetResolutionTier.GENERIC_FALLBACK
        }
    }
}
