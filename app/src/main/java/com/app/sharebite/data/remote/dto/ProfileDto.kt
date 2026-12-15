package com.app.sharebite.data.remote.dto

/**
 * Statistik dampak kebaikan pengguna (GET users/{id}/stats).
 * Endpoint ini USULAN, menunggu konfirmasi backend (lihat docs/PROFILE_API_CONTRACT.md).
 */
data class UserStatsDto(
    val sharedPortions: Int = 0,
    val receivedPortions: Int = 0,
    val savedFoodKg: Double = 0.0
)