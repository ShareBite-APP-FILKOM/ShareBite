package com.app.sharebite.data.repository

import com.app.sharebite.data.common.ApiErrorType
import com.app.sharebite.data.common.ApiResult
import com.app.sharebite.data.common.safeApiCall
import com.app.sharebite.data.model.NotificationItem
import com.app.sharebite.data.model.toNotificationItem
import com.app.sharebite.data.remote.ApiConfig
import com.app.sharebite.data.remote.ApiService

/**
 * Penghubung antara NotificationViewModel dan ApiService (Retrofit).
 * Semua data berasal dari API online.
 */
class NotificationRepository(
    private val api: ApiService
) {

    /** GET notifications */
    suspend fun getNotifications(): ApiResult<List<NotificationItem>> = execute {
        api.getNotifications().map { it.toNotificationItem() }
    }

    /** PATCH notifications/{id}/read */
    suspend fun markAsRead(notificationId: String): ApiResult<Unit> = execute {
        api.markNotificationAsRead(notificationId)
        Unit
    }

    /** PATCH notifications/read-all (menunggu backend, lihat ApiConfig) */
    suspend fun markAllAsRead(): ApiResult<Unit> = execute {
        api.markAllNotificationsAsRead()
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
