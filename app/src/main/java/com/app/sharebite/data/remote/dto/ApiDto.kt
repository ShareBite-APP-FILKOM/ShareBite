package com.app.sharebite.data.remote.dto

// USER
data class UserDto(
    val id: String,
    val name: String,
    val email: String,
    val phone: String = "",
    val photoUrl: String? = null
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val phone: String,
    val password: String
)

data class AuthResponse(
    val token: String,
    val user: UserDto
)

data class UpdateProfileRequest(
    val name: String,
    val phone: String,
    val photoUrl: String? = null
)

// FOOD
data class FoodDto(
    val id: String,
    val providerId: String,
    val name: String,
    val category: String,
    val description: String,
    val totalPortions: Int,
    val availablePortions: Int,
    val photoUrl1: String? = null,
    val photoUrl2: String? = null,
    val photoUrl3: String? = null,
    val location: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val preparedAt: Long,
    val pickupDeadline: Long,
    val foodCondition: String,
    val allergens: String = "",
    val safetyConfirmed: Boolean,
    val status: String,
    val createdAt: Long
)

data class CreateFoodRequest(
    val name: String,
    val category: String,
    val description: String,
    val totalPortions: Int,
    val photoUrl1: String? = null,
    val photoUrl2: String? = null,
    val photoUrl3: String? = null,
    val location: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val preparedAt: Long,
    val pickupDeadline: Long,
    val foodCondition: String,
    val allergens: String = "",
    val safetyConfirmed: Boolean
)

// PICKUP REQUEST
data class PickupRequestDto(
    val id: String,
    val foodId: String,
    val recipientId: String,
    val providerId: String,
    val quantity: Int,
    val status: String,
    val rejectionReason: String? = null,
    val requestedAt: Long,
    val approvedAt: Long? = null,
    val completedAt: Long? = null,
    val cancelledAt: Long? = null
)

data class CreatePickupRequest(
    val foodId: String,
    val quantity: Int
)

data class RejectPickupRequest(
    val reason: String? = null
)

// NOTIFICATION
data class NotificationDto(
    val id: String,
    val userId: String,
    val requestId: String? = null,
    val foodId: String? = null,
    val title: String,
    val message: String,
    val type: String,
    val isRead: Boolean,
    val createdAt: Long
)
