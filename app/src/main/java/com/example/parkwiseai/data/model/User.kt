package com.example.parkwiseai.data.model

import com.google.gson.annotations.SerializedName

data class User(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("full_name") val fullName: String = "",
    @SerializedName("email") val email: String = "",
    @SerializedName("phone") val phone: String = "",
    @SerializedName("city") val city: String = "Chennai",
    @SerializedName("role") val role: String = "DRIVER",
    @SerializedName("organization_id") val organizationId: Int? = null,
    @SerializedName("organization_name") val organizationName: String? = null,
    @SerializedName("priority_preference") val priorityPreference: String = "BALANCED"
)

data class SecurityOfficer(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("officer_code") val officerCode: String = "",
    @SerializedName("full_name") val fullName: String = "",
    @SerializedName("organization_id") val organizationId: Int = 1,
    @SerializedName("organization_name") val organizationName: String = "City Mall Management",
    @SerializedName("assigned_gate") val assignedGate: String = "Gate A - North Entrance",
    @SerializedName("shift_status") val shiftStatus: String = "ON_DUTY",
    @SerializedName("location_id") val locationId: Int = 1,
    @SerializedName("location_name") val locationName: String = "City Mall"
)
