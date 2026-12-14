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

    // SUPABASE AUTH & PROFILES
    @retrofit2.http.POST("auth/v1/signup")
    suspend fun supabaseSignUp(
        @retrofit2.http.Body request: SupabaseSignUpRequest
    ): retrofit2.Response<SupabaseAuthResponse>

    @retrofit2.http.POST("auth/v1/token")
    suspend fun supabaseLogin(
        @retrofit2.http.Query("grant_type") grantType: String = "password",
        @retrofit2.http.Body request: SupabaseLoginRequest
    ): retrofit2.Response<SupabaseAuthResponse>

    @retrofit2.http.POST("rest/v1/profiles")
    suspend fun upsertProfile(
        @retrofit2.http.Header("Authorization") bearerToken: String,
        @retrofit2.http.Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @retrofit2.http.Body profile: ProfileDto
    ): retrofit2.Response<List<ProfileDto>>

    // SUPABASE STORAGE & FOOD LISTINGS
    @retrofit2.http.POST("storage/v1/object/food-images/{fileName}")
    suspend fun uploadFoodImage(
        @retrofit2.http.Path("fileName") fileName: String,
        @retrofit2.http.Header("x-upsert") upsert: String = "true",
        @retrofit2.http.Body imageBody: okhttp3.RequestBody
    ): retrofit2.Response<okhttp3.ResponseBody>

    @retrofit2.http.POST("rest/v1/food_listings")
    suspend fun createSupabaseFood(
        @retrofit2.http.Header("Prefer") prefer: String = "return=representation",
        @retrofit2.http.Body request: SupabaseFoodRequest
    ): retrofit2.Response<List<SupabaseFoodResponse>>

    @retrofit2.http.POST("auth/v1/recover")
    suspend fun supabaseRecoverPassword(
        @retrofit2.http.Body request: SupabaseRecoverRequest
    ): retrofit2.Response<okhttp3.ResponseBody>
}
