package com.example.parkwiseai.data.model

import com.google.gson.annotations.SerializedName

data class Vehicle(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("user_id") val userId: Int = 0,
    @SerializedName("vehicle_type") val vehicleType: String = "Car",
    @SerializedName("registration_number") val registrationNumber: String = "",
    @SerializedName("vehicle_name") val vehicleName: String = "",
    @SerializedName("is_default") val isDefault: Boolean = false
)

data class VehicleRequest(
    @SerializedName("vehicle_type") val vehicleType: String,
    @SerializedName("registration_number") val registrationNumber: String,
    @SerializedName("vehicle_name") val vehicleName: String,
    @SerializedName("is_default") val isDefault: Boolean = false
)
