package com.app.sharebite.data.repository

import com.app.sharebite.data.common.ApiErrorType
import com.app.sharebite.data.common.ApiResult
import com.app.sharebite.data.model.SupabaseProfileRow
import com.app.sharebite.data.model.SupabaseProfileUpdate
import com.app.sharebite.data.model.SupabaseUserStatsRow
import com.app.sharebite.data.model.UserProfile
import com.app.sharebite.data.model.UserStats
import com.app.sharebite.data.model.toUserProfile
import com.app.sharebite.data.model.toUserStats
import com.app.sharebite.data.remote.SupabaseProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Penghubung ProfileViewModel & EditProfileViewModel dengan Supabase (`profiles` dan `user_stats`).
 * Pengguna diidentifikasi lewat `userId` dari sesi login aktif.
 */
class ProfileRepository(
    private val client: SupabaseClient = SupabaseProvider.client
) {

    /** Ambil profil pengguna berdasarkan `id` pada tabel `public.profiles`. */
    suspend fun getProfile(userId: String): ApiResult<UserProfile> = execute {
        val cleanId = userId.trim()
        require(cleanId.isNotBlank()) { "ID pengguna tidak valid." }

        val row = client.from(TABLE_PROFILES)
            .select(columns = Columns.raw("id, full_name, email, phone, role, created_at")) {
                filter {
                    eq("id", cleanId)
                }
            }
            .decodeSingleOrNull<SupabaseProfileRow>()
            ?: throw NoSuchElementException("Data profil tidak ditemukan.")

        row.toUserProfile()
    }

    /** Ambil statistik pengguna berdasarkan `user_id` pada view `public.user_stats`. */
    suspend fun getStats(userId: String): ApiResult<UserStats> = execute {
        val cleanId = userId.trim()
        require(cleanId.isNotBlank()) { "ID pengguna tidak valid." }

        val row = client.from(VIEW_USER_STATS)
            .select(columns = Columns.raw("user_id, shared_portions, received_portions, saved_food_kg")) {
                filter {
                    eq("user_id", cleanId)
                }
            }
            .decodeSingleOrNull<SupabaseUserStatsRow>()

        row?.toUserStats() ?: UserStats(
            sharedPortions = 0,
            receivedPortions = 0,
            savedFoodKg = 0.0
        )
    }

    /** Update `full_name` dan `phone` pada `public.profiles` untuk pengguna yang sedang login (`id`). */
    suspend fun updateProfile(
        userId: String,
        name: String,
        phone: String
    ): ApiResult<UserProfile> = execute {
        val cleanId = userId.trim()
        require(cleanId.isNotBlank()) { "ID pengguna tidak valid." }

        val updated = client.from(TABLE_PROFILES)
            .update(
                SupabaseProfileUpdate(
                    fullName = name.trim(),
                    phone = phone.trim()
                )
            ) {
                select(columns = Columns.raw("id, full_name, email, phone, role, created_at"))
                filter {
                    eq("id", cleanId)
                }
            }
            .decodeSingleOrNull<SupabaseProfileRow>()
            ?: throw IllegalStateException("Gagal memperbarui data profil.")

        updated.toUserProfile()
    }

    private suspend fun <T> execute(block: suspend () -> T): ApiResult<T> =
        withContext(Dispatchers.IO) {
            try {
                ApiResult.Success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: PostgrestRestException) {
                val code = e.statusCode
                val errorType = when (code) {
                    401 -> ApiErrorType.UNAUTHORIZED
                    403 -> ApiErrorType.FORBIDDEN
                    404 -> ApiErrorType.NOT_FOUND
                    in 500..599 -> ApiErrorType.SERVER
                    else -> ApiErrorType.UNKNOWN
                }
                ApiResult.Error(
                    type = errorType,
                    message = e.message?.takeIf { it.isNotBlank() }
                        ?: "Terjadi kesalahan pada server Supabase.",
                    httpCode = code
                )
            } catch (e: SocketTimeoutException) {
                ApiResult.Error(
                    type = ApiErrorType.TIMEOUT,
                    message = "Server terlalu lama merespons. Silakan coba lagi."
                )
            } catch (e: UnknownHostException) {
                ApiResult.Error(
                    type = ApiErrorType.NO_INTERNET,
                    message = "Tidak dapat terhubung ke server. Periksa koneksi internet Anda."
                )
            } catch (e: IOException) {
                ApiResult.Error(
                    type = ApiErrorType.NO_INTERNET,
                    message = "Tidak dapat terhubung ke server. Periksa koneksi internet Anda."
                )
            } catch (e: SerializationException) {
                ApiResult.Error(
                    type = ApiErrorType.INVALID_RESPONSE,
                    message = "Data dari server tidak valid."
                )
            } catch (e: NoSuchElementException) {
                ApiResult.Error(
                    type = ApiErrorType.NOT_FOUND,
                    message = e.message ?: "Data tidak ditemukan."
                )
            } catch (e: IllegalArgumentException) {
                ApiResult.Error(
                    type = ApiErrorType.UNKNOWN,
                    message = e.message ?: "Data tidak valid."
                )
            } catch (e: Exception) {
                ApiResult.Error(
                    type = ApiErrorType.UNKNOWN,
                    message = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Terjadi kesalahan yang tidak diketahui."
                )
            }
        }

    companion object {
        private const val TABLE_PROFILES = "profiles"
        private const val VIEW_USER_STATS = "user_stats"
    }
}