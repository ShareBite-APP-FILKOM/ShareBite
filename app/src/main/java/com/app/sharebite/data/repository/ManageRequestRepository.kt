package com.app.sharebite.data.repository

import com.app.sharebite.data.model.ManageRequestItem
import com.app.sharebite.data.model.RequestDirection
import com.app.sharebite.data.remote.SupabaseProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Locale

@Serializable
private data class ManageRequestRemoteRow(
    @SerialName("pickup_id") val pickupId: Long,
    @SerialName("food_id") val foodId: Long,
    @SerialName("food_name") val foodName: String? = null,
    @SerialName("food_description") val foodDescription: String? = null,
    @SerialName("food_image_url") val foodImageUrl: String? = null,
    @SerialName("food_location") val foodLocation: String? = null,
    @SerialName("owner_id") val ownerId: String? = null,
    @SerialName("owner_name") val ownerName: String? = null,
    @SerialName("requester_id") val requesterId: String? = null,
    @SerialName("requester_name") val requesterName: String? = null,
    @SerialName("requester_phone") val requesterPhone: String? = null,
    @SerialName("requested_quantity") val requestedQuantity: Int,
    @SerialName("available_quantity") val availableQuantity: Int,
    @SerialName("request_date") val requestDate: String? = null,
    @SerialName("pickup_date") val pickupDate: String? = null,
    @SerialName("pickup_status") val pickupStatus: String,
    @SerialName("rejection_reason") val rejectionReason: String? = null,
    val note: String? = null,
    @SerialName("approved_at") val approvedAt: String? = null,
    @SerialName("completed_at") val completedAt: String? = null,
    @SerialName("cancelled_at") val cancelledAt: String? = null,
    @SerialName("status_updated_at") val statusUpdatedAt: String? = null,
    @SerialName("expired_at") val expiredAt: String? = null,
    val direction: String,
    @SerialName("is_owner") val isOwner: Boolean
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
        val items = client.postgrest.rpc("get_my_manage_requests_v2")
            .decodeList<ManageRequestRemoteRow>()
            .map { it.toItem() }
        check(getCurrentUserIdOrNull() == userId) { "Sesi berubah. Silakan muat ulang." }
        return items
    }

    suspend fun getRequestsForCurrentUser(): Result<List<ManageRequestItem>> =
        withContext(Dispatchers.IO) {
            resultOf {
                val userId = requireCurrentUser()
                val items = readRequests()

                val hiddenIds = client.postgrest
                    .rpc("get_my_hidden_pickups")
                    .decodeList<HiddenPickupRow>()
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
            client.postgrest.rpc(
                "change_pickup_status",
                buildJsonObject {
                    put("p_pickup_id", pickupId)
                    put("p_new_status", mappedStatus)
                    if (mappedStatus == "rejected" && rejectionReason != null) {
                        put("p_rejection_reason", rejectionReason)
                    }
                }
            )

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
    @Serializable
    private data class HiddenPickupRow(
        @SerialName("pickup_id") val pickupId: Long
    )

    suspend fun deletePickup(pickupId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            resultOf {
                val userId = requireCurrentUser()
                require(pickupId > 0) {
                    "ID riwayat tidak valid."
                }

                client.postgrest.rpc(
                    "hide_my_pickup_history",
                    buildJsonObject {
                        put("p_pickup_id", pickupId)
                    }
                )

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
