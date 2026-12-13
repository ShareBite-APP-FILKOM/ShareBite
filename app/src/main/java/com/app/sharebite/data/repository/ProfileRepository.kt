package com.app.sharebite.data.repository

import com.app.sharebite.data.common.ApiErrorType
import com.app.sharebite.data.common.ApiResult
import com.app.sharebite.data.common.safeApiCall
import com.app.sharebite.data.model.UserProfile
import com.app.sharebite.data.model.UserStats
import com.app.sharebite.data.model.toUserProfile
import com.app.sharebite.data.model.toUserStats
import com.app.sharebite.data.remote.ApiConfig
import com.app.sharebite.data.remote.ApiService
import com.app.sharebite.data.remote.dto.UpdateProfileRequest

/**
 * Penghubung ProfileViewModel dengan ApiService (Retrofit).
 * Pengguna diidentifikasi lewat userId dari sesi login (GET/PATCH users/{id}).
 */
class ProfileRepository(
    private val api: ApiService
) {

    /** GET users/{id} */
    suspend fun getProfile(userId: String): ApiResult<UserProfile> = execute {
        api.getUserById(userId).toUserProfile()
    }

    /** GET users/{id}/stats */
    suspend fun getStats(userId: String): ApiResult<UserStats> = execute {
        api.getUserStats(userId).toUserStats()
    }

    /** PATCH users/{id}. Hanya nama dan telepon; email tidak pernah dikirim. */
    suspend fun updateProfile(
        userId: String,
        name: String,
        phone: String
    ): ApiResult<UserProfile> = execute {
        api.updateUserById(
            userId = userId,
            request = UpdateProfileRequest(name = name, phone = phone)
        ).toUserProfile()
    }

    private suspend fun <T> execute(block: suspend () -> T): ApiResult<T> {
        if (!ApiConfig.isConfigured) {
            return ApiResult.Error(
                type = ApiErrorType.NOT_CONFIGURED,
                message = "Alamat backend (BASE_URL) belum diatur di ApiConfig.kt."
            )
        }
        return safeApiCall(block)
    }
}