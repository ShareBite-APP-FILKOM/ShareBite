package com.app.sharebite.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "requests",
    indices = [
        Index(value = ["foodId"]),
        Index(value = ["recipientId"]),
        Index(value = ["providerId"])
    ]
)
data class RequestEntity(
    @PrimaryKey
    val id: String,

    val foodId: String,
    val recipientId: String,
    val providerId: String,

    val quantity: Int,
    val status: String = "PENDING",
    val rejectionReason: String? = null,

    val requestedAt: Long = System.currentTimeMillis(),
    val approvedAt: Long? = null,
    val completedAt: Long? = null,
    val cancelledAt: Long? = null
)
