package com.example.parkwiseai.data.maps

import com.example.parkwiseai.data.model.ParkingLocation
import kotlin.math.*

/**
 * Pure geospatial math & transparent weighted AI parking scoring engine.
 * Weights:
 *   Distance: 30%
 *   Price: 25%
 *   Availability: 25%
 *   Predicted demand: 10%
 *   User preferences: 10%
 */
object GeoMath {

    fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return ((earthRadiusKm * c) * 100.0).roundToInt() / 100.0
    }

    fun rankLocationsWithAI(
        locations: List<ParkingLocation>,
        originLat: Double,
        originLng: Double,
        vehicleType: String = "Car",
        preference: String = "BALANCED"
    ): List<ParkingLocation> {
        val withDistances = locations.map { loc ->
            val d = haversineKm(originLat, originLng, loc.latitude, loc.longitude)
            loc.copy(distanceKm = d, straightLineDistanceKm = d, isAiRecommended = false, aiReason = "")
        }

        val isTwoWheeler = vehicleType.contains("Two", ignoreCase = true)
        val isEv = vehicleType.equals("EV", ignoreCase = true)

        val eligible = withDistances.filter { loc ->
            !loc.status.equals("CLOSED", ignoreCase = true) &&
                loc.availableSpaces > 0 &&
                (!isTwoWheeler || loc.supportsTwoWheeler) &&
                (!isEv || loc.supportsEv)
        }
        if (eligible.isEmpty()) return withDistances

        val minD = eligible.minOf { it.distanceKm }
        val maxD = eligible.maxOf { it.distanceKm }
        val minP = eligible.minOf { it.hourlyRate }
        val maxP = eligible.maxOf { it.hourlyRate }
        val minA = eligible.minOf { it.availableSpaces }.toDouble()
        val maxA = eligible.maxOf { it.availableSpaces }.toDouble()

        val scored = eligible.map { loc ->
            val normDist = if (maxD == minD) 1.0 else 1.0 - (loc.distanceKm - minD) / (maxD - minD)
            val normPrice = if (maxP == minP) 1.0 else 1.0 - (loc.hourlyRate - minP) / (maxP - minP)
            val normAvail = if (maxA == minA) 1.0 else (loc.availableSpaces - minA) / (maxA - minA)
            val occRatio = loc.occupancyPct / 100.0
            val normDemand = (1.0 - occRatio).coerceIn(0.0, 1.0)
            val prefScore = when {
                isEv && loc.supportsEv -> 1.0
                preference == "LOWER_PRICE" && normPrice >= 0.7 -> 1.0
                preference == "SHORTER_WALK" && normDist >= 0.7 -> 1.0
                loc.isCovered -> 0.85
                else -> 0.60
            }

            val totalScore = (0.30 * normDist) +
                (0.25 * normPrice) +
                (0.25 * normAvail) +
                (0.10 * normDemand) +
                (0.10 * prefScore)

            val reasons = mutableListOf<String>()
            if (normDist >= 0.75) reasons.add("Closest available parking")
            if (normPrice >= 0.75) reasons.add("Lowest parking price")
            if (normAvail >= 0.70) reasons.add("Best availability")
            if (isEv && loc.supportsEv) reasons.add("Suitable for your EV")
            if (reasons.isEmpty()) reasons.add("Balanced distance, price and live availability")

            Triple(loc.id, totalScore, reasons.joinToString(", "))
        }.sortedByDescending { it.second }

        val best = scored.firstOrNull()
        val reasonMap = scored.associate { it.first to it.third }

        return withDistances.map { loc ->
            loc.copy(
                isAiRecommended = best != null && loc.id == best.first,
                aiReason = reasonMap[loc.id].orEmpty()
            )
        }
    }
}
