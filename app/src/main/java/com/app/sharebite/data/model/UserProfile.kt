package com.app.sharebite.data.model

import com.app.sharebite.data.remote.dto.UserDto
import com.app.sharebite.data.remote.dto.UserStatsDto

/** Model profil yang dipakai UI. */
data class UserProfile(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val photoUrl: String?
)

/** Statistik dampak kebaikan yang dipakai UI. */
data class UserStats(
    val sharedPortions: Int,
    val receivedPortions: Int,
    val savedFoodKg: Double
)

fun UserDto.toUserProfile(): UserProfile {
    // Gson dapat mengisi null walau tipenya String; variabel nullable ini membuatnya aman.
    val safePhone: String? = phone
    return UserProfile(
        id = id,
        name = name.trim(),
        email = email.trim(),
        phone = safePhone?.trim().orEmpty(),
        photoUrl = photoUrl?.takeIf { it.isNotBlank() }
    )
}

fun UserStatsDto.toUserStats(): UserStats = UserStats(
    sharedPortions = sharedPortions,
    receivedPortions = receivedPortions,
    savedFoodKg = savedFoodKg
)