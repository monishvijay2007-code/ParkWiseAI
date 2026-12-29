package com.example.parkwiseai.data.model

import com.google.gson.annotations.SerializedName

data class AppNotification(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("title") val title: String = "",
    @SerializedName("message") val message: String = "",
    @SerializedName("category") val category: String = "BOOKING", // BOOKING, PERMIT, QUEUE, SESSION, SECURITY
    @SerializedName("is_read") val isRead: Boolean = false,
    @SerializedName("created_at") val createdAt: String = ""
)

data class IssueReportRequest(
    @SerializedName("location_id") val locationId: Int,
    @SerializedName("issue_type") val issueType: String,
    @SerializedName("slot_code") val slotCode: String,
    @SerializedName("description") val description: String,
    @SerializedName("image_base64") val imageBase64: String? = null
)

data class IssueReportResponse(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("ticket_code") val ticketCode: String = "",
    @SerializedName("status") val status: String = "OPEN"
)
