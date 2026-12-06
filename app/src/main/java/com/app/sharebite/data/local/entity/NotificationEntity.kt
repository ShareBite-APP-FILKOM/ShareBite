package com.app.sharebite.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["userId"])]
)
data class NotificationEntity(
    @PrimaryKey
    val id: String,

    val userId: String,
    val requestId: String? = null,
    val foodId: String? = null,

    val title: String,
    val message: String,
    val type: String,

    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
