package com.example.parkwiseai.data.maps

import android.util.Log
import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.data.model.MapStation
import com.example.parkwiseai.data.model.NearbyStationsResponse
import com.example.parkwiseai.data.remote.ApiService
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Module 11 & 12: OpenStreetMap Overpass Station Client for EV Charging, Fuel (Petrol/Diesel/CNG),
 * and Vehicle Service Centres.
 *
 * - Prefers ParkWise Python backend `/api/map/nearby` when live backend is connected.
 * - Falls back cleanly to configurable Overpass API POST endpoint so real OSM stations
 *   render even when backend is offline or parking demo mode is toggled on.
 * - Implements 20-minute spatial caching, rate throttling, safe backoff retry, deduplication by
 *   `osm_type:osm_id`, Haversine distance, and stale-cache fallback on provider failure.
 * - Never fabricates missing tags, charger availability, power output, or fuel prices.
 */
class OverpassStationService(
    private val api: ApiService,
    private val overpassUrl: String = DEFAULT_OVERPASS_URL
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val requestMutex = Mutex()
    private var lastCallMs: Long = 0L

    private data class CachedSpatialBatch(
        val fetchedAtMs: Long,
        val stations: List<MapStation>,
        val lastUpdatedIso: String
    )

    private val spatialCache = ConcurrentHashMap<String, CachedSpatialBatch>()

    suspend fun fetchNearbyStations(
        lat: Double,
        lng: Double,
        radiusMetres: Int = 5000,
        forceRefresh: Boolean = false
    ): NearbyStationsResponse = withContext(Dispatchers.IO) {
        val clampedRadius = radiusMetres.coerceIn(500, 15_000)
        val gridKey = "${"%.2f".format(lat)},${"%.2f".format(lng)},${(clampedRadius / 1000.0).roundToInt()}"
        val existingCache = spatialCache[gridKey]

        if (!forceRefresh && existingCache != null && (System.currentTimeMillis() - existingCache.fetchedAtMs) < CACHE_TTL_MS) {
            val rebased = existingCache.stations.map {
                it.copy(distanceKm = GeoMath.haversineKm(lat, lng, it.latitude, it.longitude), isCached = true)
            }.sortedBy { it.distanceKm }
            return@withContext NearbyStationsResponse(
                stations = rebased,
                count = rebased.size,
                source = "OpenStreetMap / Overpass (Cached)",
                cached = true,
                lastUpdated = existingCache.lastUpdatedIso
            )
        }

        // 1. Prefer existing ParkWise Python backend endpoint when not in local Demo Mode
        if (!DemoParkingDataSource.isEnabled) {
            try {
                val resp = api.getMapNearbyStations(lat = lat, lng = lng, radiusMetres = clampedRadius)
                val body = resp.body()
                if (resp.isSuccessful && body?.success == true && body.data != null && body.data.stations.isNotEmpty()) {
                    val sorted = body.data.stations.sortedBy { it.distanceKm }
                    spatialCache[gridKey] = CachedSpatialBatch(System.currentTimeMillis(), sorted, body.data.lastUpdated)
                    return@withContext body.data.copy(stations = sorted, count = sorted.size)
                }
            } catch (e: Exception) {
                Log.d(TAG, "Backend /api/map/nearby unavailable, using Overpass directly: ${e.message}")
            }
        }

        // 2. Direct configurable Overpass POST query with throttle + 1 retry backoff
        val ql = buildOverpassQuery(lat, lng, clampedRadius)
        var lastError: String? = null

        for (attempt in 0..1) {
            try {
                requestMutex.withLock {
                    val elapsed = System.currentTimeMillis() - lastCallMs
                    if (elapsed < MIN_INTERVAL_MS) delay(MIN_INTERVAL_MS - elapsed)
                    lastCallMs = System.currentTimeMillis()
                }

                val formBody = FormBody.Builder().add("data", ql).build()
                val req = Request.Builder()
                    .url(overpassUrl)
                    .post(formBody)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .build()

                httpClient.newCall(req).execute().use { response ->
                    if (response.isSuccessful) {
                        val raw = response.body?.string().orEmpty()
                        val stations = parseOverpassJson(raw, lat, lng)
                        val updatedIso = Instant.now().toString()
                        spatialCache[gridKey] = CachedSpatialBatch(System.currentTimeMillis(), stations, updatedIso)
                        Log.d(TAG, "Overpass loaded ${stations.size} real OSM stations (radius=${clampedRadius}m)")
                        return@withContext NearbyStationsResponse(
                            stations = stations,
                            count = stations.size,
                            source = "OpenStreetMap / Overpass",
                            cached = false,
                            lastUpdated = updatedIso
                        )
                    } else {
                        lastError = "Overpass HTTP ${response.code}"
                        if (response.code in listOf(429, 502, 503, 504) && attempt == 0) {
                            delay(1500L)
                        } else {
                            break
                        }
                    }
                }
            } catch (e: Exception) {
                lastError = e.message ?: "Network timeout"
                if (attempt == 0) delay(1000L)
            }
        }

        // 3. Stale cached fallback if available — NEVER fabricate fake stations
        if (existingCache != null) {
            val rebased = existingCache.stations.map {
                it.copy(distanceKm = GeoMath.haversineKm(lat, lng, it.latitude, it.longitude), isCached = true)
            }.sortedBy { it.distanceKm }
            return@withContext NearbyStationsResponse(
                stations = rebased,
                count = rebased.size,
                source = "OpenStreetMap / Overpass (Cached)",
                cached = true,
                lastUpdated = existingCache.lastUpdatedIso,
                notice = "Showing cached stations ($lastError)"
            )
        }

        NearbyStationsResponse(
            stations = emptyList(),
            count = 0,
            source = "OpenStreetMap / Overpass",
            cached = false,
            lastUpdated = Instant.now().toString(),
            notice = "Station data temporarily unavailable ($lastError). Pull to refresh or tap Search this area."
        )
    }

    private fun buildOverpassQuery(lat: Double, lng: Double, radiusMetres: Int): String = """
        [out:json][timeout:25];
        (
          nwr["amenity"="charging_station"](around:$radiusMetres,$lat,$lng);
          nwr["amenity"="fuel"](around:$radiusMetres,$lat,$lng);
          nwr["shop"="car_repair"](around:$radiusMetres,$lat,$lng);
        );
        out center;
    """.trimIndent()

    internal fun parseOverpassJson(raw: String, originLat: Double, originLng: Double): List<MapStation> {
        if (raw.isBlank()) return emptyList()
        val root = JsonParser.parseString(raw).asJsonObject
        val elements = root.getAsJsonArray("elements") ?: return emptyList()
        val seen = HashSet<String>()
        val nowIso = Instant.now().toString()
        val results = mutableListOf<MapStation>()

        for (el in elements) {
            val obj = el.asJsonObject
            val osmType = obj.get("type")?.asString ?: "node"
            val osmId = obj.get("id")?.asLong ?: continue
            val stationId = "$osmType:$osmId"
            if (!seen.add(stationId)) continue

            val centerObj = obj.getAsJsonObject("center")
            val lat = obj.get("lat")?.asDouble ?: centerObj?.get("lat")?.asDouble ?: continue
            val lng = obj.get("lon")?.asDouble ?: centerObj?.get("lon")?.asDouble ?: continue
            val tags = obj.getAsJsonObject("tags") ?: continue

            val amenity = tags.str("amenity")?.lowercase().orEmpty()
            val shop = tags.str("shop")?.lowercase().orEmpty()
            val category = when {
                amenity == "charging_station" -> "ev_charging"
                amenity == "fuel" -> "fuel"
                shop == "car_repair" -> "service"
                else -> continue
            }

            val connectors = mutableListOf<String>()
            val powerOutputs = mutableListOf<String>()
            var hasAc = false
            var hasDc = false

            if (category == "ev_charging") {
                fun checkSocket(key: String, label: String, dc: Boolean) {
                    val v = tags.str(key)?.lowercase()
                    if (!v.isNullOrBlank() && v !in listOf("0", "no", "false")) {
                        connectors.add(label)
                        if (dc) hasDc = true else hasAc = true
                        tags.str("$key:output")?.let { powerOutputs.add(it) }
                    }
                }
                checkSocket("socket:type2", "Type 2", dc = false)
                checkSocket("socket:type2_combo", "CCS2", dc = true)
                checkSocket("socket:chademo", "CHAdeMO", dc = true)
                checkSocket("socket:type2_cable", "Type 2 Cable", dc = false)
                checkSocket("socket:gb_dc", "GB/T DC", dc = true)
            }

            val chargingType = when {
                hasAc && hasDc -> "AC/DC"
                hasDc -> "DC"
                hasAc -> "AC"
                else -> null
            }
            val powerKw = powerOutputs.firstOrNull()
                ?: tags.str("charging_station:output")
                ?: tags.str("output")

            val addressParts = listOfNotNull(
                tags.str("addr:housenumber"),
                tags.str("addr:street"),
                tags.str("addr:suburb"),
                tags.str("addr:city")
            )
            val address = if (addressParts.isNotEmpty()) addressParts.joinToString(", ") else tags.str("addr:full")

            val oct91 = tags.boolTag("fuel:octane_91")
            val oct95 = tags.boolTag("fuel:octane_95")
            val fuelPetrol = tags.boolTag("fuel:petrol") ?: if (oct91 == true || oct95 == true) true else null

            val amenities = buildList {
                if (tags.boolTag("toilets") == true) add("Restroom")
                if (tags.boolTag("compressed_air") == true) add("Air Pump")
                if (tags.boolTag("car_wash") == true) add("Car Wash")
                if (category == "fuel" && !tags.str("shop").isNullOrBlank()) add("Convenience Store")
                if (tags.boolTag("atm") == true) add("ATM")
            }

            results.add(
                MapStation(
                    id = stationId,
                    osmType = osmType,
                    osmId = osmId,
                    name = tags.str("name").orEmpty(),
                    category = category,
                    latitude = lat,
                    longitude = lng,
                    distanceKm = GeoMath.haversineKm(originLat, originLng, lat, lng),
                    brand = tags.str("brand"),
                    operatorName = tags.str("operator"),
                    address = address,
                    openingHours = tags.str("opening_hours"),
                    phone = tags.str("phone") ?: tags.str("contact:phone"),
                    website = tags.str("website") ?: tags.str("contact:website"),
                    capacity = tags.str("capacity"),
                    fee = tags.str("fee"),
                    access = tags.str("access"),
                    connectors = connectors,
                    powerKw = powerKw,
                    chargingType = chargingType,
                    fuelPetrol = fuelPetrol,
                    fuelDiesel = tags.boolTag("fuel:diesel"),
                    fuelCng = tags.boolTag("fuel:cng"),
                    fuelOctane91 = oct91,
                    fuelOctane95 = oct95,
                    amenities = amenities,
                    source = "OpenStreetMap / Overpass",
                    lastUpdated = nowIso,
                    isCached = false
                )
            )
        }
        return results.sortedBy { it.distanceKm }
    }

    private fun JsonObject.str(key: String): String? =
        get(key)?.takeIf { !it.isJsonNull }?.asString?.trim()?.takeIf { it.isNotEmpty() }

    private fun JsonObject.boolTag(key: String): Boolean? = when (str(key)?.lowercase()) {
        "yes", "true", "1", "designated", "official" -> true
        "no", "false", "0" -> false
        else -> null
    }

    companion object {
        private const val TAG = "ParkWiseMap"
        const val DEFAULT_OVERPASS_URL = "https://overpass-api.de/api/interpreter"
        const val USER_AGENT = "ParkWiseAI-Android/3.0 (Smart Mobility & EV Map)"
        private const val CACHE_TTL_MS = 20 * 60 * 1000L
        private const val MIN_INTERVAL_MS = 1800L
    }
}
