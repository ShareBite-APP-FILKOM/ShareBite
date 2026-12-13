package com.app.sharebite.data.remote

import com.app.sharebite.data.remote.dto.*
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PATCH
import retrofit2.http.Path

interface ApiService {

    // AUTHENTICATION
    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): AuthResponse

    @POST("auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): AuthResponse

    // USER PROFILE
    @GET("users/me")
    suspend fun getProfile(): UserDto

    @PATCH("users/me")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequest
    ): UserDto
    @GET("users/{id}")
    suspend fun getUserById(
        @Path("id") userId: String
    ): UserDto

    @PATCH("users/{id}")
    suspend fun updateUserById(
        @Path("id") userId: String,
        @Body request: UpdateProfileRequest
    ): UserDto

    @GET("users/{id}/stats")
    suspend fun getUserStats(
        @Path("id") userId: String
     ): UserStatsDto
    // FOOD
    @GET("foods")
    suspend fun getFoods(): List<FoodDto>

    @GET("foods/{id}")
    suspend fun getFoodDetail(
        @Path("id") foodId: String
    ): FoodDto

    @POST("foods")
    suspend fun createFood(
        @Body request: CreateFoodRequest
    ): FoodDto

    // PICKUP REQUEST
    @POST("requests")
    suspend fun createPickupRequest(
        @Body request: CreatePickupRequest
    ): PickupRequestDto

    @GET("requests/me")
    suspend fun getMyRequests(): List<PickupRequestDto>

    @GET("requests/incoming")
    suspend fun getIncomingRequests(): List<PickupRequestDto>

    @GET("requests/{id}")
    suspend fun getRequestDetail(
        @Path("id") requestId: String
    ): PickupRequestDto

    @PATCH("requests/{id}/approve")
    suspend fun approveRequest(
        @Path("id") requestId: String
    ): PickupRequestDto

    @PATCH("requests/{id}/reject")
    suspend fun rejectRequest(
        @Path("id") requestId: String,
        @Body request: RejectPickupRequest
    ): PickupRequestDto

    @PATCH("requests/{id}/cancel")
    suspend fun cancelRequest(
        @Path("id") requestId: String
    ): PickupRequestDto

    @PATCH("requests/{id}/complete")
    suspend fun completeRequest(
        @Path("id") requestId: String
    ): PickupRequestDto

    // HISTORY
    @GET("history/given")
    suspend fun getGivenHistory(): List<PickupRequestDto>

    @GET("history/received")
    suspend fun getReceivedHistory(): List<PickupRequestDto>

    // NOTIFICATIONS
    @GET("notifications")
    suspend fun getNotifications(): List<NotificationDto>

    @PATCH("notifications/{id}/read")
    suspend fun markNotificationAsRead(
        @Path("id") notificationId: String
    ): NotificationDto
}
