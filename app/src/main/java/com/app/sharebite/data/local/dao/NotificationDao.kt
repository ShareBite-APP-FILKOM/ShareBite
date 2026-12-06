package com.app.sharebite.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.app.sharebite.data.local.entity.NotificationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {

    @Upsert
    suspend fun upsertNotification(
        notification: NotificationEntity
    )

    @Upsert
    suspend fun upsertNotifications(
        notifications: List<NotificationEntity>
    )

    @Query("""
        SELECT * FROM notifications
        WHERE userId = :userId
        ORDER BY createdAt DESC
    """)
    fun observeNotifications(
        userId: String
    ): Flow<List<NotificationEntity>>

    @Query("""
        SELECT COUNT(*) FROM notifications
        WHERE userId = :userId
        AND isRead = 0
    """)
    fun observeUnreadCount(userId: String): Flow<Int>

    @Query("""
        UPDATE notifications SET isRead = 1
        WHERE id = :notificationId
        AND userId = :userId
    """)
    suspend fun markAsRead(
        notificationId: String,
        userId: String
    )

    @Query("""
        UPDATE notifications SET isRead = 1
        WHERE userId = :userId
    """)
    suspend fun markAllAsRead(userId: String)
}
