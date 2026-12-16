package com.app.sharebite.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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

/** Representasi baris tabel `public.profiles` sesuai struktur kolom di Supabase. */
@Serializable
data class SupabaseProfileRow(
    val id: String,
    @SerialName("full_name")
    val fullName: String = "",
    val email: String? = null,
    val phone: String? = null,
    val role: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null
)

/** Payload update tabel `public.profiles` (hanya `full_name` dan `phone`; `email` tidak diubah). */
@Serializable
data class SupabaseProfileUpdate(
    @SerialName("full_name")
    val fullName: String,
    val phone: String
)

/** Representasi baris view `public.user_stats` pada Supabase. */
@Serializable
data class SupabaseUserStatsRow(
    @SerialName("user_id")
    val userId: String? = null,
    @SerialName("shared_portions")
    val sharedPortions: Int = 0,
    @SerialName("received_portions")
    val receivedPortions: Int = 0,
    @SerialName("saved_food_kg")
    val savedFoodKg: Double = 0.0
)

fun SupabaseProfileRow.toUserProfile(): UserProfile = UserProfile(
    id = id,
    name = fullName.trim(),
    email = email.orEmpty().trim(),
    phone = phone.orEmpty().trim(),
    photoUrl = null
)

fun SupabaseUserStatsRow.toUserStats(): UserStats = UserStats(
    sharedPortions = sharedPortions,
    receivedPortions = receivedPortions,
    savedFoodKg = savedFoodKg
)