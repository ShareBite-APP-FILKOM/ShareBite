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

// SUPABASE AUTH & PROFILES
data class SupabaseSignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String> = emptyMap()
)

data class SupabaseLoginRequest(
    val email: String,
    val password: String
)

data class SupabaseAuthUser(
    val id: String,
    val email: String? = null
)

data class SupabaseAuthResponse(
    @com.google.gson.annotations.SerializedName("access_token")
    val accessToken: String? = null,
    val user: SupabaseAuthUser? = null
)

data class ProfileDto(
    val id: String,
    @com.google.gson.annotations.SerializedName("full_name")
    val fullName: String,
    val email: String,
    val phone: String = "",
    val role: String = "both"
)
// SUPABASE FOOD LISTINGS
data class SupabaseFoodRequest(
    @com.google.gson.annotations.SerializedName("user_id")
    val userId: String,
    @com.google.gson.annotations.SerializedName("category_id")
    val categoryId: Long,
    @com.google.gson.annotations.SerializedName("food_name")
    val foodName: String,
    val description: String,
    val quantity: Int,
    @com.google.gson.annotations.SerializedName("total_quantity")
    val totalQuantity: Int,
    @com.google.gson.annotations.SerializedName("image_url")
    val imageUrl: String? = null,
    @com.google.gson.annotations.SerializedName("image_url_2")
    val imageUrl2: String? = null,
    @com.google.gson.annotations.SerializedName("image_url_3")
    val imageUrl3: String? = null,
    val location: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @com.google.gson.annotations.SerializedName("prepared_at")
    val preparedAt: String,
    @com.google.gson.annotations.SerializedName("expired_at")
    val expiredAt: String,
    @com.google.gson.annotations.SerializedName("food_condition")
    val foodCondition: String,
    val allergens: String = "",
    @com.google.gson.annotations.SerializedName("safety_confirmed")
    val safetyConfirmed: Boolean = true
)

data class SupabaseFoodResponse(
    val id: Long? = null,
    @com.google.gson.annotations.SerializedName("food_name")
    val foodName: String? = null
)

// SUPABASE RECOVER PASSWORD
data class SupabaseRecoverRequest(
    val email: String
)