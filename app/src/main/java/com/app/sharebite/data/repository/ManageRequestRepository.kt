package com.app.sharebite.data.repository

import com.app.sharebite.data.model.ManageRequestItem
import com.app.sharebite.data.model.RequestDirection
import com.app.sharebite.data.remote.SupabaseProvider
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.app.sharebite.data.remote.ManageRequestApiClient
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName
import okhttp3.ResponseBody
import retrofit2.Response
import java.util.Locale

private data class ManageRequestRemoteRow(
    @SerializedName("pickup_id") val pickupId: Long,
    @SerializedName("food_id") val foodId: Long,
    @SerializedName("food_name") val foodName: String? = null,
    @SerializedName("food_description") val foodDescription: String? = null,
    @SerializedName("food_image_url") val foodImageUrl: String? = null,
    @SerializedName("food_location") val foodLocation: String? = null,
    @SerializedName("owner_id") val ownerId: String? = null,
    @SerializedName("owner_name") val ownerName: String? = null,
    @SerializedName("requester_id") val requesterId: String? = null,
    @SerializedName("requester_name") val requesterName: String? = null,
    @SerializedName("requester_phone") val requesterPhone: String? = null,
    @SerializedName("requested_quantity") val requestedQuantity: Int,
    @SerializedName("available_quantity") val availableQuantity: Int,
    @SerializedName("request_date") val requestDate: String? = null,
    @SerializedName("pickup_date") val pickupDate: String? = null,
    @SerializedName("pickup_status") val pickupStatus: String,
    @SerializedName("rejection_reason") val rejectionReason: String? = null,
    val note: String? = null,
    @SerializedName("approved_at") val approvedAt: String? = null,
    @SerializedName("completed_at") val completedAt: String? = null,
    @SerializedName("cancelled_at") val cancelledAt: String? = null,
    @SerializedName("status_updated_at") val statusUpdatedAt: String? = null,
    @SerializedName("expired_at") val expiredAt: String? = null,
    val direction: String,
    @SerializedName("is_owner") val isOwner: Boolean
) {
    fun toItem(): ManageRequestItem = ManageRequestItem(
        pickupId = pickupId,
        foodId = foodId,
        foodName = foodName?.takeIf { it.isNotBlank() } ?: "Makanan #$foodId",
        foodDescription = foodDescription,
        foodImageUrl = foodImageUrl,
        foodLocation = foodLocation,
        ownerId = ownerId,
        ownerName = ownerName?.takeIf { it.isNotBlank() } ?: "Pemberi makanan",
        requesterId = requesterId,
        requesterName = requesterName?.takeIf { it.isNotBlank() } ?: "Pengguna ShareBite",
        requesterPhone = if (isOwner && pickupStatus.equals("confirmed", true)) requesterPhone else null,
        requestedQuantity = requestedQuantity,
        availableQuantity = availableQuantity,
        requestDate = requestDate ?: "-",
        pickupDate = pickupDate,
        status = pickupStatus.lowercase(Locale.ROOT),
        direction = when (direction.uppercase(Locale.ROOT)) {
            "INCOMING" -> RequestDirection.INCOMING
            "OUTGOING" -> RequestDirection.OUTGOING
            else -> error("Arah permintaan tidak valid.")
        },
        isOwner = isOwner,
        rejectionReason = rejectionReason,
        note = note,
        approvedAt = approvedAt,
        completedAt = completedAt,
        cancelledAt = cancelledAt,
        statusUpdatedAt = statusUpdatedAt,
        expiredAt = expiredAt
    )
}

class ManageRequestsRepository {
    private val client get() = SupabaseProvider.client
    private val api get() = ManageRequestApiClient.api
    private val gson = Gson()

    // Mengembalikan isi response, atau melempar pesan error dari Supabase
    private fun Response<ResponseBody>.bodyOrThrow(): String {
        if (isSuccessful) return body()?.string().orEmpty()
        val message = runCatching {
            gson.fromJson(errorBody()?.string(), JsonObject::class.java).get("message").asString
        }.getOrNull()
        throw IllegalStateException(message ?: "Permintaan gagal (HTTP ${code()}).")
    }

    // Kept for compatibility with existing screens. Suspend operations await initialization.
    fun getCurrentUserIdOrNull(): String? =
        client.auth.currentSessionOrNull()?.user?.id
            ?: client.auth.currentUserOrNull()?.id

    private suspend fun requireCurrentUser(): String {
        client.auth.awaitInitialization()
        return getCurrentUserIdOrNull()?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Silakan masuk kembali untuk melihat permintaan.")
    }

    private suspend fun readRequests(): List<ManageRequestItem> {
        val userId = requireCurrentUser()
        val json = api.getRequests().bodyOrThrow()
        val items = gson.fromJson(json, Array<ManageRequestRemoteRow>::class.java)
            .map { it.toItem() }
        check(getCurrentUserIdOrNull() == userId) { "Sesi berubah. Silakan muat ulang." }
        return items
    }

    suspend fun getRequestsForCurrentUser(): Result<List<ManageRequestItem>> =
        withContext(Dispatchers.IO) {
            resultOf {
                val userId = requireCurrentUser()
                val items = readRequests()

                val hiddenJson = api.getHiddenPickups().bodyOrThrow()
                val hiddenIds = gson.fromJson(hiddenJson, Array<HiddenPickupRow>::class.java)
                    .map { it.pickupId }
                    .toSet()

                check(getCurrentUserIdOrNull() == userId) {
                    "Sesi berubah. Silakan muat ulang."
                }

                items.filterNot { it.pickupId in hiddenIds }
            }
        }

    suspend fun updateRequestStatus(
        pickupId: Long,
        newStatus: String,
        reason: String? = null
    ): Result<ManageRequestItem> = withContext(Dispatchers.IO) {
        resultOf {
            val userId = requireCurrentUser()
            require(pickupId > 0) { "ID permintaan tidak valid." }
            val mappedStatus = when (newStatus.trim().lowercase(Locale.ROOT)) {
                "accepted", "confirmed" -> "confirmed"
                "rejected" -> "rejected"
                "cancelled" -> "cancelled"
                "completed" -> "completed"
                else -> throw IllegalArgumentException("Status tindakan tidak valid.")
            }
            val rejectionReason = reason?.trim()?.takeIf { it.isNotEmpty() }
            require(mappedStatus != "rejected" || rejectionReason != null) {
                "Alasan penolakan wajib diisi."
            }

            // The database RPC enforces ownership, permitted transitions, stock and expiry.
            val body = JsonObject().apply {
                addProperty("p_pickup_id", pickupId)
                addProperty("p_new_status", mappedStatus)
                if (mappedStatus == "rejected") {
                    addProperty("p_rejection_reason", rejectionReason)
                }
            }
            api.changePickupStatus(body).bodyOrThrow()

            // No fabricated success rows. A successful write may still be followed by a read failure.
            try {
                check(getCurrentUserIdOrNull() == userId) { "Sesi berubah." }
                val updated = readRequests().firstOrNull { it.pickupId == pickupId }
                checkNotNull(updated) { "Permintaan tidak ditemukan." }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw IllegalStateException(
                    "Status telah dikirim ke server, tetapi data terbaru belum dapat dimuat. Muat ulang sebelum mencoba lagi.",
                    e
                )
            }
        }
    }

    // Pickup records are retained as transaction history. Direct DELETE is not permitted.
    private data class HiddenPickupRow(
        @SerializedName("pickup_id") val pickupId: Long
    )

    suspend fun deletePickup(pickupId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            resultOf {
                val userId = requireCurrentUser()
                require(pickupId > 0) {
                    "ID riwayat tidak valid."
                }

                val body = JsonObject().apply { addProperty("p_pickup_id", pickupId) }
                api.hidePickupHistory(body).bodyOrThrow()

                check(getCurrentUserIdOrNull() == userId) {
                    "Sesi berubah. Silakan muat ulang."
                }

                Unit
            }
        }

    // Favorites currently belong only to the ViewModel's local state; no server persistence.
    suspend fun setFavorite(pickupId: Long, isFavorite: Boolean): Result<Unit> =
        Result.success(Unit)

    private suspend fun <T> resultOf(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
