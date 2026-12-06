package com.app.sharebite.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val email: String,
    val phone: String = "",
    val photoUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
