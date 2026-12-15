package com.app.sharebite.data.repository

import com.app.sharebite.data.common.ApiResult
import com.app.sharebite.data.model.NotificationItem
import com.app.sharebite.data.model.NotificationType

/**
 * Repository penyedia data notifikasi terkait penerimaan, pengambilan, dan status antar makanan.
 */
class NotificationRepository {

    private val dummyNotifications = mutableListOf(
        NotificationItem(
            id = "notif-1",
            title = "Permintaan Makanan Baru",
            message = "Resto Sambal Hijau mengajukan permintaan 2 porsi Nasi Kotak Ayam Bakar.",
            type = NotificationType.NEW_REQUEST,
            isRead = false,
            createdAt = System.currentTimeMillis() - 10 * 60 * 1000,
            requestId = "req-001",
            foodId = "food-101"
        ),
        NotificationItem(
            id = "notif-2",
            title = "Permintaan Disetujui!",
            message = "Pemilik makanan telah menyetujui permintaan pengambilan Nasi Kotak Ayam Bakar Anda.",
            type = NotificationType.REQUEST_APPROVED,
            isRead = false,
            createdAt = System.currentTimeMillis() - 2 * 60 * 60 * 1000,
            requestId = "req-002",
            foodId = "food-102"
        ),
        NotificationItem(
            id = "notif-3",
            title = "Pengingat Pengambilan",
            message = "Jadwal pengambilan makanan Anda untuk menu Roti Bakar Keju adalah hari ini pukul 15:00 WIB.",
            type = NotificationType.PICKUP_REMINDER,
            isRead = true,
            createdAt = System.currentTimeMillis() - 24 * 60 * 60 * 1000,
            requestId = "req-003",
            foodId = "food-103"
        ),
        NotificationItem(
            id = "notif-4",
            title = "Pengambilan Selesai",
            message = "Transaksi pengambilan 3 porsi Bubur Ayam telah dikonfirmasi selesai. Terima kasih telah berbagi!",
            type = NotificationType.PICKUP_COMPLETED,
            isRead = true,
            createdAt = System.currentTimeMillis() - 2 * 24 * 60 * 60 * 1000,
            requestId = "req-004",
            foodId = "food-104"
        ),
        NotificationItem(
            id = "notif-5",
            title = "Permintaan Ditolak",
            message = "Maaf, permintaan pengambilan Es Teler Spesial tidak dapat disetujui karena stok telah habis.",
            type = NotificationType.REQUEST_REJECTED,
            isRead = true,
            createdAt = System.currentTimeMillis() - 3 * 24 * 60 * 60 * 1000,
            requestId = "req-005",
            foodId = "food-105"
        )
    )

    suspend fun getNotifications(): ApiResult<List<NotificationItem>> {
        return ApiResult.Success(dummyNotifications.toList())
    }

    suspend fun markAsRead(notificationId: String): ApiResult<Unit> {
        val index = dummyNotifications.indexOfFirst { it.id == notificationId }
        if (index != -1) {
            dummyNotifications[index] = dummyNotifications[index].copy(isRead = true)
        }
        return ApiResult.Success(Unit)
    }

    suspend fun markAllAsRead(): ApiResult<Unit> {
        for (i in dummyNotifications.indices) {
            dummyNotifications[i] = dummyNotifications[i].copy(isRead = true)
        }
        return ApiResult.Success(Unit)
    }
}
