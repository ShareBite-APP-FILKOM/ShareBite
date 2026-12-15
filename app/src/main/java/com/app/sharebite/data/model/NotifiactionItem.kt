package com.app.sharebite.data.model

/** 5 jenis notifikasi dari soal + OTHER untuk tipe yang tidak dikenal. */
enum class NotificationType {
    NEW_REQUEST,        // Permintaan makanan baru (untuk pemberi)
    REQUEST_APPROVED,   // Permintaan disetujui (untuk penerima)
    REQUEST_REJECTED,   // Permintaan ditolak (untuk penerima)
    PICKUP_REMINDER,    // Pengingat pengambilan makanan
    PICKUP_COMPLETED,   // Pengambilan makanan selesai
    OTHER;

    companion object {
        /** Nilai string dari backend -> enum. */
        fun fromApi(value: String?): NotificationType {
            return when (value?.trim()?.uppercase().orEmpty()) {
                "REQUEST_NEW", "NEW_REQUEST" -> NEW_REQUEST
                "REQUEST_APPROVED" -> REQUEST_APPROVED
                "REQUEST_REJECTED" -> REQUEST_REJECTED
                "PICKUP_REMINDER" -> PICKUP_REMINDER
                "PICKUP_COMPLETED", "REQUEST_COMPLETED" -> PICKUP_COMPLETED
                else -> OTHER
            }
        }
    }
}

/** Model yang dipakai oleh UI. */
data class NotificationItem(
    val id: String,
    val title: String,
    val message: String,
    val type: NotificationType,
    val isRead: Boolean,
    val createdAt: Long,
    val requestId: String? = null,
    val foodId: String? = null
)

data class NotificationDto(
    val id: String,
    val title: String,
    val message: String,
    val type: String?,
    val isRead: Boolean,
    val createdAt: Long,
    val requestId: String? = null,
    val foodId: String? = null
)

fun NotificationDto.toNotificationItem(): NotificationItem {
    return NotificationItem(
        id = id,
        title = title.trim(),
        message = message.trim(),
        type = NotificationType.fromApi(type),
        isRead = isRead,
        createdAt = createdAt,
        requestId = requestId?.takeIf { it.isNotBlank() },
        foodId = foodId?.takeIf { it.isNotBlank() }
    )
}
