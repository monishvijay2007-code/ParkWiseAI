package com.example.parkwiseai.ui.vehicle

import androidx.compose.ui.graphics.Color

/**
 * Top-level garage category groups used across Step 1 of Add Vehicle and Garage filters.
 */
enum class VehicleCategoryGroup(val key: String, val label: String, val backendType: String) {
    CAR("CAR", "Car", "Car"),
    MOTORCYCLE("MOTORCYCLE", "Motorcycle", "Two-Wheeler"),
    SCOOTER("SCOOTER", "Scooter", "Two-Wheeler"),
    AUTO_RICKSHAW("AUTO_RICKSHAW", "Auto Rickshaw", "Three-Wheeler"),
    COMMERCIAL("COMMERCIAL", "Commercial", "Commercial"),
    BICYCLE("BICYCLE", "Bicycle", "Two-Wheeler")
}

/**
 * Viewing perspectives supported by the Interactive Vehicle Preview and Studio cards.
 */
enum class VehicleAngle(val label: String) {
    FRONT("Front"),
    FRONT_3Q("Front 3/4"),
    SIDE("Side"),
    REAR_3Q("Rear 3/4"),
    REAR("Rear")
}

/**
 * All 35 genuinely distinct automotive silhouette designs organized by category folder.
 */
enum class VehicleDesignId(
    val displayName: String,
    val categoryGroup: VehicleCategoryGroup,
    val assetFolder: String,
    val isEvNative: Boolean = false
) {
    // 01–14 Four-Wheelers
    HATCHBACK("Hatchback", VehicleCategoryGroup.CAR, "vehicles/cars"),
    PREMIUM_HATCHBACK("Premium Hatchback", VehicleCategoryGroup.CAR, "vehicles/cars"),
    SEDAN("Sedan", VehicleCategoryGroup.CAR, "vehicles/cars"),
    LUXURY_SEDAN("Luxury Sedan", VehicleCategoryGroup.CAR, "vehicles/cars"),
    COMPACT_SUV("Compact SUV", VehicleCategoryGroup.CAR, "vehicles/suv"),
    FULL_SIZE_SUV("Full-Size SUV", VehicleCategoryGroup.CAR, "vehicles/suv"),
    CROSSOVER("Crossover", VehicleCategoryGroup.CAR, "vehicles/suv"),
    COUPE("Coupe", VehicleCategoryGroup.CAR, "vehicles/cars"),
    SPORTS_CAR("Sports Car", VehicleCategoryGroup.CAR, "vehicles/cars"),
    SUPERCAR("Supercar", VehicleCategoryGroup.CAR, "vehicles/cars"),
    CONVERTIBLE("Convertible", VehicleCategoryGroup.CAR, "vehicles/cars"),
    MPV("MPV", VehicleCategoryGroup.CAR, "vehicles/suv"),
    PICKUP_TRUCK("Pickup Truck", VehicleCategoryGroup.CAR, "vehicles/suv"),
    OFF_ROAD_SUV("Off-Road SUV", VehicleCategoryGroup.CAR, "vehicles/suv"),

    // 15–19 Electric Vehicles
    ELECTRIC_HATCHBACK("Electric Hatchback", VehicleCategoryGroup.CAR, "vehicles/electric", isEvNative = true),
    ELECTRIC_SEDAN("Electric Sedan", VehicleCategoryGroup.CAR, "vehicles/electric", isEvNative = true),
    ELECTRIC_SUV("Electric SUV", VehicleCategoryGroup.CAR, "vehicles/electric", isEvNative = true),
    ELECTRIC_CROSSOVER("Electric Crossover", VehicleCategoryGroup.CAR, "vehicles/electric", isEvNative = true),
    ELECTRIC_SPORTS_CAR("Electric Sports Car", VehicleCategoryGroup.CAR, "vehicles/electric", isEvNative = true),

    // 20–31 Two-Wheelers
    COMMUTER_MOTORCYCLE("Commuter Motorcycle", VehicleCategoryGroup.MOTORCYCLE, "vehicles/motorcycles"),
    SPORTS_MOTORCYCLE("Sports Motorcycle", VehicleCategoryGroup.MOTORCYCLE, "vehicles/motorcycles"),
    SUPERBIKE("Superbike", VehicleCategoryGroup.MOTORCYCLE, "vehicles/motorcycles"),
    NAKED_MOTORCYCLE("Naked Motorcycle", VehicleCategoryGroup.MOTORCYCLE, "vehicles/motorcycles"),
    CRUISER_MOTORCYCLE("Cruiser Motorcycle", VehicleCategoryGroup.MOTORCYCLE, "vehicles/motorcycles"),
    ADVENTURE_MOTORCYCLE("Adventure Motorcycle", VehicleCategoryGroup.MOTORCYCLE, "vehicles/motorcycles"),
    TOURING_MOTORCYCLE("Touring Motorcycle", VehicleCategoryGroup.MOTORCYCLE, "vehicles/motorcycles"),
    CLASSIC_MOTORCYCLE("Classic Motorcycle", VehicleCategoryGroup.MOTORCYCLE, "vehicles/motorcycles"),
    ELECTRIC_MOTORCYCLE("Electric Motorcycle", VehicleCategoryGroup.MOTORCYCLE, "vehicles/motorcycles", isEvNative = true),
    PETROL_SCOOTER("Petrol Scooter", VehicleCategoryGroup.SCOOTER, "vehicles/scooters"),
    ELECTRIC_SCOOTER("Electric Scooter", VehicleCategoryGroup.SCOOTER, "vehicles/scooters", isEvNative = true),
    MAXI_SCOOTER("Maxi Scooter", VehicleCategoryGroup.SCOOTER, "vehicles/scooters"),

    // 32–41 Commercial and Other Vehicles
    PASSENGER_VAN("Passenger Van", VehicleCategoryGroup.COMMERCIAL, "vehicles/commercial"),
    DELIVERY_VAN("Delivery Van", VehicleCategoryGroup.COMMERCIAL, "vehicles/commercial"),
    MINI_TRUCK("Mini Truck", VehicleCategoryGroup.COMMERCIAL, "vehicles/commercial"),
    DELIVERY_TRUCK("Delivery Truck", VehicleCategoryGroup.COMMERCIAL, "vehicles/commercial"),
    COMMERCIAL_TRUCK("Commercial Truck", VehicleCategoryGroup.COMMERCIAL, "vehicles/commercial"),
    AUTO_RICKSHAW("Auto Rickshaw", VehicleCategoryGroup.AUTO_RICKSHAW, "vehicles/commercial"),
    ELECTRIC_RICKSHAW("Electric Rickshaw", VehicleCategoryGroup.AUTO_RICKSHAW, "vehicles/commercial", isEvNative = true),
    MINIBUS("Minibus", VehicleCategoryGroup.COMMERCIAL, "vehicles/commercial"),
    BICYCLE("Bicycle", VehicleCategoryGroup.BICYCLE, "vehicles/other"),
    ELECTRIC_BICYCLE("Electric Bicycle", VehicleCategoryGroup.BICYCLE, "vehicles/other", isEvNative = true);

    val assetKey: String get() = "$assetFolder/${name.lowercase()}"

    companion object {
        fun fromKey(key: String?): VehicleDesignId? {
            if (key.isNullOrBlank()) return null
            val norm = key.trim().uppercase().replace(" ", "_").replace("-", "_")
            return entries.firstOrNull {
                it.name == norm || it.displayName.equals(key.trim(), ignoreCase = true)
            }
        }

        fun designsForCategory(group: VehicleCategoryGroup): List<VehicleDesignId> =
            entries.filter { it.categoryGroup == group }
    }
}

/**
 * Complete 20-colour automotive paint palette (19 realistic named automotive finishes + Custom).
 */
data class VehiclePaintSwatch(
    val name: String,
    val hex: String,
    val isMatte: Boolean = false,
    val aliases: List<String> = emptyList()
) {
    val color: Color
        get() = parseHexColor(hex)
}

object VehiclePaintCatalog {
    val swatches: List<VehiclePaintSwatch> = listOf(
        VehiclePaintSwatch("Pearl White", "#F1F5F9", aliases = listOf("White")),
        VehiclePaintSwatch("Midnight Black", "#1C2430", aliases = listOf("Obsidian Black", "Black")),
        VehiclePaintSwatch("Metallic Silver", "#B8C4D4", aliases = listOf("Midnight Silver", "Silver")),
        VehiclePaintSwatch("Graphite Grey", "#525E70", aliases = listOf("Grey", "Gray")),
        VehiclePaintSwatch("Space Grey", "#6F7B8C", aliases = listOf("Space Gray")),
        VehiclePaintSwatch("Racing Red", "#DC2626", aliases = listOf("Crimson Red", "Red")),
        VehiclePaintSwatch("Electric Blue", "#3B6BFF", aliases = listOf("Blue")),
        VehiclePaintSwatch("Navy Blue", "#1E3A8A"),
        VehiclePaintSwatch("Sky Blue", "#38BDF8"),
        VehiclePaintSwatch("British Racing Green", "#14532D", aliases = listOf("Emerald EV", "Green")),
        VehiclePaintSwatch("Lime Green", "#9AE630", aliases = listOf("Acid Lime")),
        VehiclePaintSwatch("Electric Teal", "#0D9488", aliases = listOf("Teal", "Aqua Teal")),
        VehiclePaintSwatch("Sunset Orange", "#F97316", aliases = listOf("Orange")),
        VehiclePaintSwatch("Yellow", "#EAB308", aliases = listOf("Racing Yellow")),
        VehiclePaintSwatch("Champagne Gold", "#C9A86A", aliases = listOf("Gold")),
        VehiclePaintSwatch("Bronze", "#9A673A", aliases = listOf("Brown")),
        VehiclePaintSwatch("Burgundy", "#7F1D3A", aliases = listOf("Maroon")),
        VehiclePaintSwatch("Purple", "#7C3AED", aliases = listOf("Violet")),
        VehiclePaintSwatch("Matte Black", "#232933", isMatte = true)
    )

    fun resolveColor(colorName: String?, customHex: String? = null): Color {
        if (!customHex.isNullOrBlank()) {
            parseHexOrNull(customHex)?.let { return it }
        }
        val q = colorName?.trim().orEmpty()
        if (q.startsWith("#")) {
            parseHexOrNull(q)?.let { return it }
        }
        val match = swatches.firstOrNull { sw ->
            sw.name.equals(q, ignoreCase = true) || sw.aliases.any { it.equals(q, ignoreCase = true) }
        } ?: swatches.firstOrNull { sw ->
            q.isNotBlank() && (sw.name.contains(q, ignoreCase = true) || sw.aliases.any { q.contains(it, ignoreCase = true) })
        }
        return match?.color ?: Color(0xFFB8C4D4)
    }

    fun isMatteFinish(colorName: String?): Boolean =
        colorName?.contains("matte", ignoreCase = true) == true

    fun colorToHex(color: Color): String {
        val r = (color.red * 255f).toInt().coerceIn(0, 255)
        val g = (color.green * 255f).toInt().coerceIn(0, 255)
        val b = (color.blue * 255f).toInt().coerceIn(0, 255)
        return String.format("#%02X%02X%02X", r, g, b)
    }
}

fun parseHexOrNull(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    val parsed = clean.toLongOrNull(16) ?: return null
    return when (clean.length) {
        6 -> Color(0xFF000000L or parsed)
        8 -> Color(parsed)
        else -> null
    }
}

fun parseHexColor(hex: String): Color = parseHexOrNull(hex) ?: Color(0xFFB8C4D4)

/**
 * Formats normalized Indian plates for clear visual readability while keeping normalized DB string intact.
 * Example: "TN01AB1234" -> "TN 01 AB 1234", "22BH1234AA" -> "22 BH 1234 AA".
 */
object IndianPlateFormatter {
    private val stdRegex = Regex("^([A-Z]{2})([0-9]{1,2})([A-Z]{1,3})([0-9]{4})$")
    private val bhRegex = Regex("^([0-9]{2})(BH)([0-9]{4})([A-Z]{1,2})$")

    fun formatForDisplay(raw: String): String {
        val norm = raw.uppercase().replace(Regex("[^A-Z0-9]"), "")
        stdRegex.matchEntire(norm)?.let { m ->
            return "${m.groupValues[1]} ${m.groupValues[2]} ${m.groupValues[3]} ${m.groupValues[4]}"
        }
        bhRegex.matchEntire(norm)?.let { m ->
            return "${m.groupValues[1]} ${m.groupValues[2]} ${m.groupValues[3]} ${m.groupValues[4]}"
        }
        return raw.uppercase().trim()
    }
}
