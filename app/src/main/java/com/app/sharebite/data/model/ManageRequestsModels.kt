package com.app.sharebite.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

object PickupStatus {
    const val PENDING = "pending"
    const val CONFIRMED = "confirmed"
    const val COMPLETED = "completed"
    const val REJECTED = "rejected"
    const val CANCELLED = "cancelled"

    // Alias opsional kalau ada kode lama yang masih mereferensikan ACCEPTED
    const val ACCEPTED = CONFIRMED

    fun isPending(status: String): Boolean = status.equals(PENDING, ignoreCase = true)

    fun label(status: String): String = when (status.lowercase()) {
        PENDING -> "Menunggu"
        CONFIRMED -> "Disetujui"
        COMPLETED -> "Selesai"
        REJECTED -> "Ditolak"
        CANCELLED -> "Dibatalkan"
        else -> status.replaceFirstChar { it.uppercase() }
    }
}

@Serializable
data class RequestProfileDto(
    val id: String,
    @SerialName("full_name") val fullName: String = "Pengguna ShareBite",
    val email: String? = null,
    val phone: String? = null,
    val role: String? = null
)

@Serializable
data class RequestFoodListingDto(
    val id: Long,
    @SerialName("user_id") val ownerId: String? = null,
    @SerialName("food_name") val foodName: String,
    val description: String? = null,
    val quantity: Int = 0,
    @SerialName("image_url") val imageUrl: String? = null,
    val location: String? = null,
    val status: String = "available",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class PickupRequestDto(
    val id: Long,
    @SerialName("food_id") val foodId: Long,
    @SerialName("user_id") val requesterId: String? = null,
    val quantity: Int,
    @SerialName("pickup_status") val pickupStatus: String,
    @SerialName("pickup_date") val pickupDate: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("food_listings") val food: RequestFoodListingDto? = null,
    @SerialName("profiles") val requester: RequestProfileDto? = null
)

@Serializable
data class PickupStatusUpdateDto(
    @SerialName("pickup_status") val pickupStatus: String
)

enum class RequestDirection {
    INCOMING, // Permintaan masuk ke makanan milik user yang sedang login
    OUTGOING  // Permintaan yang diajukan oleh user yang sedang login
}

data class ManageRequestItem(
    val pickupId: Long,
    val foodId: Long,
    val foodName: String,
    val foodDescription: String?,
    val foodImageUrl: String?,
    val foodLocation: String?,
    val ownerId: String?,
    val ownerName: String,
    val requesterId: String?,
    val requesterName: String,
    val requesterPhone: String?,
    val requestedQuantity: Int,
    val availableQuantity: Int,
    val requestDate: String,
    val pickupDate: String?,
    val status: String,
    val direction: RequestDirection,
    val isOwner: Boolean,
    val rejectionReason: String? = null,
    val note: String? = null,
    val approvedAt: String? = null,
    val completedAt: String? = null,
    val cancelledAt: String? = null,
    val statusUpdatedAt: String? = null,
    val expiredAt: String? = null
) {
    val canManageStatus: Boolean
        get() = isOwner && PickupStatus.isPending(status)
}
