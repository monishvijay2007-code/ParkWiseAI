package com.example.parkwiseai.data.model

import com.google.gson.annotations.SerializedName

data class Vehicle(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("user_id") val userId: Int = 0,
    @SerializedName("vehicle_type") val vehicleType: String = "Car",
    @SerializedName("body_type") val bodyType: String = "",
    @SerializedName("registration_number") val registrationNumber: String = "",
    @SerializedName("vehicle_name") val vehicleName: String = "",
    @SerializedName("is_default") val isDefault: Boolean = false,
    @SerializedName("brand") val brand: String = "",
    @SerializedName("model") val model: String = "",
    @SerializedName("variant") val variant: String = "",
    @SerializedName("color") val color: String = "Metallic Silver",
    @SerializedName("custom_color_hex") val customColorHex: String? = null,
    @SerializedName("nickname") val nickname: String = "",
    @SerializedName("fuel_type") val fuelType: String = "PETROL",
    @SerializedName("connector_type") val connectorType: String = "ANY",
    @SerializedName("battery_capacity_kwh") val batteryCapacityKwh: Double? = null,
    @SerializedName("preferred_charging_speed") val preferredChargingSpeed: String = "",
    @SerializedName("preferred_charging_network") val preferredChargingNetwork: String = "",
    @SerializedName("custom_photo_path") val customPhotoPath: String? = null
)

data class VehicleRequest(
    @SerializedName("vehicle_type") val vehicleType: String,
    @SerializedName("registration_number") val registrationNumber: String,
    @SerializedName("vehicle_name") val vehicleName: String,
    @SerializedName("is_default") val isDefault: Boolean = false,
    @SerializedName("brand") val brand: String? = null,
    @SerializedName("model") val model: String? = null,
    @SerializedName("variant") val variant: String? = null,
    @SerializedName("body_type") val bodyType: String? = null,
    @SerializedName("color") val color: String? = null,
    @SerializedName("custom_color_hex") val customColorHex: String? = null,
    @SerializedName("nickname") val nickname: String? = null,
    @SerializedName("fuel_type") val fuelType: String? = null,
    @SerializedName("connector_type") val connectorType: String? = null,
    @SerializedName("battery_capacity_kwh") val batteryCapacityKwh: Double? = null,
    @SerializedName("preferred_charging_speed") val preferredChargingSpeed: String? = null,
    @SerializedName("preferred_charging_network") val preferredChargingNetwork: String? = null,
    @SerializedName("custom_photo_path") val customPhotoPath: String? = null
)
