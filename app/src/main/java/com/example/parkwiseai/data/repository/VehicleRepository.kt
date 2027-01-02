package com.example.parkwiseai.data.repository

import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.data.local.AppDatabase
import com.example.parkwiseai.data.local.UserPreferences
import com.example.parkwiseai.data.model.ApiResponse
import com.example.parkwiseai.data.model.Vehicle
import com.example.parkwiseai.data.model.VehicleRequest
import com.example.parkwiseai.data.remote.ApiService
import com.example.parkwiseai.utils.ErrorContext
import com.example.parkwiseai.utils.ErrorMessageFormatter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.firstOrNull

/**
 * Local-only per-vehicle metadata persisted in DataStore keyed by normalized registration plate.
 * Keeps private custom vehicle photos and rich Digital Garage customisations intact across restarts.
 */
data class LocalVehicleExtras(
    val bodyType: String = "",
    val variant: String = "",
    val customColorHex: String? = null,
    val fuelType: String = "",
    val connectorType: String = "",
    val batteryCapacityKwh: Double? = null,
    val preferredChargingSpeed: String = "",
    val preferredChargingNetwork: String = "",
    val customPhotoPath: String? = null
)

class VehicleRepository(
    private val api: ApiService,
    private val database: AppDatabase,
    private val userPreferences: UserPreferences? = null
) {
    private val gson = Gson()
    private val extrasMapType = object : TypeToken<MutableMap<String, LocalVehicleExtras>>() {}.type

    private fun extractError(raw: String?, fallback: String): String {
        if (raw.isNullOrBlank()) return fallback
        return try {
            val parsed = gson.fromJson(raw, ApiResponse::class.java)
            parsed.error ?: parsed.message.ifBlank { fallback }
        } catch (_: Exception) {
            fallback
        }
    }

    private suspend fun loadExtrasMap(): MutableMap<String, LocalVehicleExtras> {
        val raw = userPreferences?.vehicleExtrasJson?.firstOrNull().orEmpty()
        if (raw.isBlank() || raw == "{}") return mutableMapOf()
        return runCatching {
            gson.fromJson<MutableMap<String, LocalVehicleExtras>>(raw, extrasMapType) ?: mutableMapOf()
        }.getOrDefault(mutableMapOf())
    }

    private suspend fun persistExtras(plate: String, extras: LocalVehicleExtras) {
        val prefs = userPreferences ?: return
        val key = plate.uppercase().trim()
        if (key.isBlank()) return
        val map = loadExtrasMap()
        map[key] = extras
        prefs.saveVehicleExtrasJson(gson.toJson(map))
    }

    private suspend fun mergeWithLocalExtras(list: List<Vehicle>): List<Vehicle> {
        val map = loadExtrasMap()
        if (map.isEmpty()) return list
        return list.map { v ->
            val ext = map[v.registrationNumber.uppercase().trim()] ?: return@map v
            v.copy(
                bodyType = v.bodyType.ifBlank { ext.bodyType },
                variant = v.variant.ifBlank { ext.variant },
                customColorHex = v.customColorHex ?: ext.customColorHex,
                fuelType = if (ext.fuelType.isNotBlank() && v.fuelType.equals("PETROL", true)) ext.fuelType else v.fuelType,
                connectorType = if (ext.connectorType.isNotBlank() && v.connectorType.equals("ANY", true)) ext.connectorType else v.connectorType,
                batteryCapacityKwh = v.batteryCapacityKwh ?: ext.batteryCapacityKwh,
                preferredChargingSpeed = v.preferredChargingSpeed.ifBlank { ext.preferredChargingSpeed },
                preferredChargingNetwork = v.preferredChargingNetwork.ifBlank { ext.preferredChargingNetwork },
                customPhotoPath = ext.customPhotoPath ?: v.customPhotoPath
            )
        }
    }

    suspend fun saveCustomPhotoPath(plate: String, localPhotoPath: String?) {
        val prefs = userPreferences ?: return
        val key = plate.uppercase().trim()
        val map = loadExtrasMap()
        val existing = map[key] ?: LocalVehicleExtras()
        map[key] = existing.copy(customPhotoPath = localPhotoPath)
        prefs.saveVehicleExtrasJson(gson.toJson(map))
    }

    suspend fun getVehicles(): Result<List<Vehicle>> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(mergeWithLocalExtras(DemoParkingDataSource.getVehicles()))
        }
        return try {
            val response = api.getVehicles()
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                val merged = mergeWithLocalExtras(body.data ?: emptyList())
                database.cacheVehicles(merged)
                Result.success(merged)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Unable to fetch vehicles")))
            }
        } catch (e: Exception) {
            val cached = database.getCachedVehicles()
            if (cached.isNotEmpty()) Result.success(mergeWithLocalExtras(cached))
            else Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.VEHICLE)))
        }
    }

    suspend fun addVehicle(request: VehicleRequest): Result<Vehicle> {
        val extras = LocalVehicleExtras(
            bodyType = request.bodyType.orEmpty(),
            variant = request.variant.orEmpty(),
            customColorHex = request.customColorHex,
            fuelType = request.fuelType.orEmpty(),
            connectorType = request.connectorType.orEmpty(),
            batteryCapacityKwh = request.batteryCapacityKwh,
            preferredChargingSpeed = request.preferredChargingSpeed.orEmpty(),
            preferredChargingNetwork = request.preferredChargingNetwork.orEmpty(),
            customPhotoPath = request.customPhotoPath
        )
        if (DemoParkingDataSource.isEnabled) {
            return runCatching {
                val created = DemoParkingDataSource.addVehicle(request)
                persistExtras(created.registrationNumber, extras)
                created
            }
        }
        return try {
            // Privacy guarantee: never upload local customPhotoPath to remote backend
            val remoteRequest = request.copy(customPhotoPath = null)
            val response = api.addVehicle(remoteRequest)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                persistExtras(body.data.registrationNumber, extras)
                val merged = mergeWithLocalExtras(listOf(body.data)).first()
                Result.success(merged)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), body?.message ?: "Failed to add vehicle")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.VEHICLE)))
        }
    }

    suspend fun updateVehicle(id: Int, request: VehicleRequest): Result<Vehicle> {
        val existingExtras = loadExtrasMap()[request.registrationNumber.uppercase().trim()]
        val extras = LocalVehicleExtras(
            bodyType = request.bodyType ?: existingExtras?.bodyType.orEmpty(),
            variant = request.variant ?: existingExtras?.variant.orEmpty(),
            customColorHex = request.customColorHex ?: existingExtras?.customColorHex,
            fuelType = request.fuelType ?: existingExtras?.fuelType.orEmpty(),
            connectorType = request.connectorType ?: existingExtras?.connectorType.orEmpty(),
            batteryCapacityKwh = request.batteryCapacityKwh ?: existingExtras?.batteryCapacityKwh,
            preferredChargingSpeed = request.preferredChargingSpeed ?: existingExtras?.preferredChargingSpeed.orEmpty(),
            preferredChargingNetwork = request.preferredChargingNetwork ?: existingExtras?.preferredChargingNetwork.orEmpty(),
            customPhotoPath = request.customPhotoPath ?: existingExtras?.customPhotoPath
        )
        if (DemoParkingDataSource.isEnabled) {
            return runCatching {
                val updated = DemoParkingDataSource.updateVehicle(id, request)
                persistExtras(updated.registrationNumber, extras)
                updated
            }
        }
        return try {
            val remoteRequest = request.copy(customPhotoPath = null)
            val response = api.updateVehicle(id, remoteRequest)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                persistExtras(body.data.registrationNumber, extras)
                val merged = mergeWithLocalExtras(listOf(body.data)).first()
                Result.success(merged)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to update vehicle")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.VEHICLE)))
        }
    }

    suspend fun deleteVehicle(id: Int): Result<Unit> {
        if (DemoParkingDataSource.isEnabled) {
            DemoParkingDataSource.deleteVehicle(id)
            return Result.success(Unit)
        }
        return try {
            val response = api.deleteVehicle(id)
            if (response.isSuccessful && response.body()?.success == true) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to delete vehicle")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.VEHICLE)))
        }
    }

    suspend fun restoreVehicle(vehicle: Vehicle): Result<Vehicle> {
        if (DemoParkingDataSource.isEnabled) {
            DemoParkingDataSource.restoreVehicle(vehicle)
            return Result.success(vehicle)
        }
        return addVehicle(
            VehicleRequest(
                vehicleType = vehicle.vehicleType,
                registrationNumber = vehicle.registrationNumber,
                vehicleName = vehicle.vehicleName,
                isDefault = vehicle.isDefault,
                brand = vehicle.brand.ifBlank { null },
                model = vehicle.model.ifBlank { null },
                variant = vehicle.variant.ifBlank { null },
                bodyType = vehicle.bodyType.ifBlank { null },
                color = vehicle.color.ifBlank { null },
                customColorHex = vehicle.customColorHex,
                nickname = vehicle.nickname.ifBlank { null },
                fuelType = vehicle.fuelType.ifBlank { null },
                connectorType = vehicle.connectorType.ifBlank { null },
                batteryCapacityKwh = vehicle.batteryCapacityKwh,
                preferredChargingSpeed = vehicle.preferredChargingSpeed.ifBlank { null },
                preferredChargingNetwork = vehicle.preferredChargingNetwork.ifBlank { null },
                customPhotoPath = vehicle.customPhotoPath
            )
        )
    }
}
