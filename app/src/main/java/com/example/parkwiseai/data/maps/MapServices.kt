package com.example.parkwiseai.data.maps

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.data.model.GeoPoint
import com.example.parkwiseai.data.model.GeocodingResult
import com.example.parkwiseai.data.model.RoutePreview
import com.example.parkwiseai.data.remote.ApiService
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Configurable OpenStreetMap Nominatim Geocoding & OSRM Routing Service.
 * - Uses ParkWise backend `/api/maps/` proxy endpoints first when live backend is connected.
 * - Falls back cleanly to configurable Nominatim / OSRM endpoints with strict usage-policy compliance:
 *   - Explicit submitted searches only (never per-keystroke autocomplete)
 *   - Identifying User-Agent header
 *   - >= 1.1s throttle across the entire app
 *   - In-memory TTL caching
 */
class MapServices(
    private val api: ApiService,
    private val nominatimBaseUrl: String = DEFAULT_NOMINATIM_URL,
    private val osrmBaseUrl: String = DEFAULT_OSRM_URL
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val nominatimMutex = Mutex()
    private var lastNominatimCallMs: Long = 0L

    private val forwardCache = ConcurrentHashMap<String, Pair<Long, List<GeocodingResult>>>()
    private val reverseCache = ConcurrentHashMap<String, Pair<Long, GeocodingResult>>()

    private val chennaiLandmarks = listOf(
        GeocodingResult("Phoenix Marketcity, Velachery, Chennai", "Phoenix Marketcity", 12.9915, 80.2167, "mall", "Chennai Landmark Index"),
        GeocodingResult("VR Chennai, Anna Nagar West, Chennai", "VR Chennai", 13.0802, 80.1972, "mall", "Chennai Landmark Index"),
        GeocodingResult("Marina Beach, Kamarajar Salai, Chennai", "Marina Beach", 13.0500, 80.2824, "attraction", "Chennai Landmark Index"),
        GeocodingResult("Puratchi Thalaivar Dr. MGR Chennai Central", "Chennai Central", 13.0827, 80.2750, "station", "Chennai Landmark Index"),
        GeocodingResult("Saveetha University, Thandalam, Chennai", "Saveetha University", 13.0273, 80.0165, "university", "Chennai Landmark Index"),
        GeocodingResult("Anna Nagar Tower Park, Chennai", "Anna Nagar", 13.0850, 80.2101, "neighbourhood", "Chennai Landmark Index"),
        GeocodingResult("Velachery Main Road, Chennai", "Velachery", 12.9815, 80.2180, "neighbourhood", "Chennai Landmark Index"),
        GeocodingResult("T Nagar Pondy Bazaar, Chennai", "T Nagar", 13.0418, 80.2341, "commercial", "Chennai Landmark Index"),
        GeocodingResult("Chennai International Airport, Meenambakkam", "Chennai Airport", 12.9941, 80.1709, "airport", "Chennai Landmark Index"),
        GeocodingResult("Koyambedu CMBT Bus Terminus, Chennai", "Koyambedu", 13.0694, 80.1948, "transit", "Chennai Landmark Index")
    )

    /**
     * Local instant prefix suggestions (strictly offline/local index — NEVER hits Nominatim on keystrokes).
     */
    fun localInstantSuggestions(query: String): List<GeocodingResult> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return chennaiLandmarks.take(6)
        return chennaiLandmarks.filter {
            it.shortName.lowercase().contains(q) || it.displayName.lowercase().contains(q)
        }
    }

    /**
     * Explicit submitted geocoding search (Nominatim policy compliant).
     */
    suspend fun searchLocation(query: String): Result<List<GeocodingResult>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext Result.success(emptyList())

        val cacheKey = clean.lowercase()
        forwardCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) {
                return@withContext Result.success(cached)
            }
        }

        // 1. Try ParkWise backend geocoding proxy if Demo Mode is off
        if (!DemoParkingDataSource.isEnabled) {
            try {
                val resp = api.geocodeLocation(clean)
                val body = resp.body()
                if (resp.isSuccessful && body?.success == true && !body.data.isNullOrEmpty()) {
                    forwardCache[cacheKey] = System.currentTimeMillis() to body.data
                    return@withContext Result.success(body.data)
                }
            } catch (_: Exception) {
            }
        }

        // 2. Direct Nominatim search with identifying User-Agent and >=1.1s throttle
        try {
            nominatimMutex.withLock {
                val elapsed = System.currentTimeMillis() - lastNominatimCallMs
                if (elapsed < 1100L) delay(1100L - elapsed)
                lastNominatimCallMs = System.currentTimeMillis()
            }
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = "$nominatimBaseUrl/search?q=$encoded&format=json&limit=6&addressdetails=1"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { response ->
                if (response.isSuccessful) {
                    val raw = response.body?.string().orEmpty()
                    val arr = JsonParser.parseString(raw).asJsonArray
                    val parsed = arr.mapNotNull { el ->
                        val obj = el.asJsonObject
                        val lat = obj.get("lat")?.asString?.toDoubleOrNull() ?: return@mapNotNull null
                        val lon = obj.get("lon")?.asString?.toDoubleOrNull() ?: return@mapNotNull null
                        val display = obj.get("display_name")?.asString ?: ""
                        val name = obj.get("name")?.asString?.ifBlank { null }
                            ?: display.substringBefore(",").trim()
                        val type = obj.get("type")?.asString ?: "place"
                        GeocodingResult(display, name, lat, lon, type, "Nominatim / OpenStreetMap")
                    }
                    if (parsed.isNotEmpty()) {
                        forwardCache[cacheKey] = System.currentTimeMillis() to parsed
                        return@withContext Result.success(parsed)
                    }
                }
            }
        } catch (_: Exception) {
        }

        // 3. Local landmark fallback if offline
        val local = localInstantSuggestions(clean)
        Result.success(local)
    }

    suspend fun reverseGeocode(lat: Double, lng: Double): GeocodingResult = withContext(Dispatchers.IO) {
        val key = "${"%.4f".format(lat)},${"%.4f".format(lng)}"
        reverseCache[key]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        if (!DemoParkingDataSource.isEnabled) {
            try {
                val resp = api.reverseGeocode(lat, lng)
                val body = resp.body()
                if (resp.isSuccessful && body?.success == true && body.data != null) {
                    reverseCache[key] = System.currentTimeMillis() to body.data
                    return@withContext body.data
                }
            } catch (_: Exception) {
            }
        }

        try {
            nominatimMutex.withLock {
                val elapsed = System.currentTimeMillis() - lastNominatimCallMs
                if (elapsed < 1100L) delay(1100L - elapsed)
                lastNominatimCallMs = System.currentTimeMillis()
            }
            val url = "$nominatimBaseUrl/reverse?lat=$lat&lon=$lng&format=json&zoom=16"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { response ->
                if (response.isSuccessful) {
                    val obj = JsonParser.parseString(response.body?.string().orEmpty()).asJsonObject
                    val display = obj.get("display_name")?.asString ?: "Chennai, Tamil Nadu"
                    val addr = obj.getAsJsonObject("address")
                    val suburb = addr?.get("suburb")?.asString
                        ?: addr?.get("neighbourhood")?.asString
                        ?: addr?.get("road")?.asString
                    val city = addr?.get("city")?.asString
                        ?: addr?.get("state_district")?.asString
                        ?: "Chennai"
                    val shortName = listOfNotNull(suburb, city).joinToString(", ").ifBlank { display.take(42) }
                    val res = GeocodingResult(display, shortName, lat, lng, "address", "Nominatim / OpenStreetMap")
                    reverseCache[key] = System.currentTimeMillis() to res
                    return@withContext res
                }
            }
        } catch (_: Exception) {
        }

        val nearestLandmark = chennaiLandmarks.minByOrNull { GeoMath.haversineKm(lat, lng, it.latitude, it.longitude) }
        val fallbackName = if (nearestLandmark != null && GeoMath.haversineKm(lat, lng, nearestLandmark.latitude, nearestLandmark.longitude) < 5.0) {
            "Near ${nearestLandmark.shortName}, Chennai"
        } else {
            "Chennai (${"%.4f".format(lat)}, ${"%.4f".format(lng)})"
        }
        GeocodingResult(fallbackName, fallbackName, lat, lng, "fallback", "Local Coordinate Fallback")
    }

    /**
     * Configurable OSRM-compatible driving/walking route preview.
     * Clearly reports unavailable state instead of fabricating road routes when offline.
     */
    suspend fun fetchRoute(
        fromLat: Double,
        fromLng: Double,
        toLat: Double,
        toLng: Double,
        profile: String = "driving"
    ): RoutePreview = withContext(Dispatchers.IO) {
        val osrmProfile = if (profile == "foot" || profile == "walking") "foot" else "driving"

        // 1. Try ParkWise backend routing endpoint first when live
        if (!DemoParkingDataSource.isEnabled) {
            try {
                val resp = api.getMapRoute(fromLat, fromLng, toLat, toLng, osrmProfile)
                val body = resp.body()
                if (resp.isSuccessful && body?.success == true && body.data != null && body.data.isAvailable) {
                    val d = body.data
                    return@withContext d.copy(etaLabel = computeEtaLabel(d.durationMinutes))
                }
            } catch (_: Exception) {
            }
        }

        // 2. Direct configurable OSRM-compatible endpoint
        try {
            val url = "$osrmBaseUrl/route/v1/$osrmProfile/$fromLng,$fromLat;$toLng,$toLat?overview=full&geometries=geojson"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { response ->
                if (response.isSuccessful) {
                    val root = JsonParser.parseString(response.body?.string().orEmpty()).asJsonObject
                    val routes = root.getAsJsonArray("routes")
                    if (routes != null && routes.size() > 0) {
                        val best = routes[0].asJsonObject
                        val distKm = ((best.get("distance")?.asDouble ?: 0.0) / 1000.0 * 100.0).toInt() / 100.0
                        val durMins = ((best.get("duration")?.asDouble ?: 60.0) / 60.0).toInt().coerceAtLeast(1)
                        val coordsArr = best.getAsJsonObject("geometry").getAsJsonArray("coordinates")
                        val points = coordsArr.map { pt ->
                            val pair = pt.asJsonArray
                            GeoPoint(latitude = pair[1].asDouble, longitude = pair[0].asDouble)
                        }
                        return@withContext RoutePreview(
                            coordinates = points,
                            distanceKm = distKm,
                            durationMinutes = durMins,
                            profile = osrmProfile,
                            isAvailable = true,
                            providerLabel = "OSRM / OpenStreetMap",
                            etaLabel = computeEtaLabel(durMins)
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }

        // 3. Honest fallback when routing server is unreachable
        val straightLineKm = GeoMath.haversineKm(fromLat, fromLng, toLat, toLng)
        RoutePreview(
            coordinates = emptyList(),
            distanceKm = straightLineKm,
            durationMinutes = 0,
            profile = osrmProfile,
            isAvailable = false,
            unavailableReason = "Live road routing is currently unavailable offline. Straight-line distance is $straightLineKm km — launch Google Maps for turn-by-turn navigation.",
            providerLabel = "Routing unavailable",
            etaLabel = "--"
        )
    }

    private fun computeEtaLabel(durationMinutes: Int): String {
        return try {
            val eta = LocalTime.now().plusMinutes(durationMinutes.toLong())
            eta.format(DateTimeFormatter.ofPattern("hh:mm a"))
        } catch (_: Exception) {
            ""
        }
    }

    companion object {
        const val DEFAULT_NOMINATIM_URL = "https://nominatim.openstreetmap.org"
        const val DEFAULT_OSRM_URL = "https://router.project-osrm.org"
        const val USER_AGENT = "ParkWiseAI-Android/2.1 (Smart Parking Navigation)"
        private const val CACHE_TTL_MS = 30 * 60 * 1000L

        /**
         * Launches Google Maps turn-by-turn navigation to the exact parking ENTRANCE coordinates.
         * Falls back to universal Google Maps web directions URL if Google Maps app is not installed.
         */
        fun launchExternalNavigation(
            context: Context,
            latitude: Double,
            longitude: Double,
            walking: Boolean = false
        ) {
            val mode = if (walking) "w" else "d"
            val navUri = Uri.parse("google.navigation:q=$latitude,$longitude&mode=$mode")
            val mapsIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
                setPackage("com.google.android.apps.maps")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(mapsIntent)
            } catch (_: Exception) {
                val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude")
                val fallbackIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(fallbackIntent)
                } catch (_: Exception) {
                }
            }
        }

        fun openLocationSettings(context: Context) {
            try {
                val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
            }
        }
    }
}
