package com.app.sharebite.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "foods",
    indices = [Index(value = ["providerId"])]
)
data class FoodEntity(
    @PrimaryKey
    val id: String,
    val providerId: String,
    val name: String,
    val category: String,
    val description: String,

    val totalPortions: Int,
    val availablePortions: Int,

    val photoUrl1: String? = null,
    val photoUrl2: String? = null,
    val photoUrl3: String? = null,

    val location: String,
    val latitude: Double? = null,
    val longitude: Double? = null,

    val preparedAt: Long,
    val pickupDeadline: Long,

    val foodCondition: String,
    val allergens: String = "",
    val safetyConfirmed: Boolean = false,

    val status: String = "AVAILABLE",
    val createdAt: Long = System.currentTimeMillis()
)
