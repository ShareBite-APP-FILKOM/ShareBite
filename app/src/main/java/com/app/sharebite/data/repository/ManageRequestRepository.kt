package com.app.sharebite.data.repository

import android.util.Log
import com.app.sharebite.data.model.ManageRequestItem
import com.app.sharebite.data.model.PickupRequestDto
import com.app.sharebite.data.model.PickupStatus
import com.app.sharebite.data.model.RequestDirection
import com.app.sharebite.data.model.RequestFoodListingDto
import com.app.sharebite.data.model.RequestProfileDto
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.app.sharebite.data.remote.SupabaseProvider

class ManageRequestsRepository {

    private val client get() = SupabaseProvider.client

    fun getCurrentUserIdOrNull(): String? {
        return try {
            client.auth.currentSessionOrNull()?.user?.id
                ?: client.auth.currentUserOrNull()?.id
        } catch (_: Exception) {
            null
        }
    }

    // Dummy data only for offline / guest mode when no Supabase session exists
    private val mockRequests = mutableListOf(
        ManageRequestItem(
            pickupId = 1L,
            foodId = 101L,
            foodName = "Nasi Kotak Ayam Bakar",
            foodDescription = "Nasi, ayam bakar, sayur, dan sambal.",
            foodImageUrl = null,
            foodLocation = "FILKOM Universitas Brawijaya",
            ownerId = "demo-user-001",
            ownerName = "Dimas Anggara",
            requesterId = "demo-user-002",
            requesterName = "Resto Sambal Hijau",
            requesterPhone = "081234567890",
            requestedQuantity = 2,
            availableQuantity = 10,
            requestDate = "14 Des 2026 - 10:00",
            pickupDate = "14 Des 2026 - 14:00",
            status = PickupStatus.PENDING,
            direction = RequestDirection.INCOMING,
            isOwner = true
        )
    )

    private suspend fun fetchProfilesByIds(ids: Set<String>): Map<String, RequestProfileDto> {
        if (ids.isEmpty()) return emptyMap()
        return try {
            client.from("profiles")
                .select(columns = Columns.raw("id, full_name, email, phone, role")) {
                    filter {
                        isIn("id", ids.toList())
                    }
                }
                .decodeList<RequestProfileDto>()
                .associateBy { it.id }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private suspend fun fetchOwnedFoods(userId: String): List<RequestFoodListingDto> {
        return try {
            client.from("food_listings")
                .select(
                    columns = Columns.raw(
                        "id, user_id, food_name, description, quantity, image_url, location, status, created_at"
                    )
                ) {
                    filter {
                        eq("user_id", userId)
                    }
                    order("created_at", order = Order.DESCENDING)
                }
                .decodeList<RequestFoodListingDto>()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun getRequestsForCurrentUser(): Result<List<ManageRequestItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val currentUserId = getCurrentUserIdOrNull()
                // If not logged in via Supabase, return mock data
                if (currentUserId == null) {
                    return@runCatching mockRequests.toList()
                }

                val ownedFoods = fetchOwnedFoods(currentUserId)
                val ownedFoodMap = ownedFoods.associateBy { it.id }
                val ownedFoodIds = ownedFoods.map { it.id }

                val outgoingPickups = try {
                    client.from("pickups")
                        .select(
                            columns = Columns.raw(
                                "id, food_id, user_id, quantity, pickup_status, pickup_date, created_at, " +
                                        "food_listings(id, user_id, food_name, description, quantity, image_url, location, status, created_at), " +
                                        "profiles(id, full_name, email, phone, role)"
                            )
                        ) {
                            filter {
                                eq("user_id", currentUserId)
                            }
                            order("created_at", order = Order.DESCENDING)
                        }
                        .decodeList<PickupRequestDto>()
                } catch (_: Exception) {
                    emptyList()
                }

                val incomingPickups = if (ownedFoodIds.isNotEmpty()) {
                    try {
                        client.from("pickups")
                            .select(
                                columns = Columns.raw(
                                    "id, food_id, user_id, quantity, pickup_status, pickup_date, created_at, " +
                                            "food_listings(id, user_id, food_name, description, quantity, image_url, location, status, created_at), " +
                                            "profiles(id, full_name, email, phone, role)"
                                )
                            ) {
                                filter {
                                    isIn("food_id", ownedFoodIds)
                                }
                                order("created_at", order = Order.DESCENDING)
                            }
                            .decodeList<PickupRequestDto>()
                    } catch (_: Exception) {
                        emptyList()
                    }
                } else {
                    emptyList()
                }

                val mergedPickups = (incomingPickups + outgoingPickups)
                    .associateBy { it.id }
                    .values

                val profileIds = buildSet {
                    mergedPickups.forEach { pickup ->
                        pickup.requesterId?.let { add(it) }
                        pickup.requester?.id?.let { add(it) }
                        pickup.food?.ownerId?.let { add(it) }
                        ownedFoodMap[pickup.foodId]?.ownerId?.let { add(it) }
                    }
                }
                val profilesMap = fetchProfilesByIds(profileIds)

                // Return real Supabase data without falling back to dummy data when connected to Supabase
                mergedPickups.map { pickup ->
                    val foodInfo = pickup.food ?: ownedFoodMap[pickup.foodId]
                    val ownerId = foodInfo?.ownerId
                    val isOwner = ownerId != null && ownerId == currentUserId
                    val requesterId = pickup.requesterId ?: pickup.requester?.id
                    val requesterProfile = pickup.requester ?: requesterId?.let { profilesMap[it] }
                    val ownerProfile = ownerId?.let { profilesMap[it] }
                    val displayDate = pickup.pickupDate ?: pickup.createdAt ?: "-"

                    ManageRequestItem(
                        pickupId = pickup.id,
                        foodId = pickup.foodId,
                        foodName = foodInfo?.foodName ?: "Makanan #${pickup.foodId}",
                        foodDescription = foodInfo?.description,
                        foodImageUrl = foodInfo?.imageUrl,
                        foodLocation = foodInfo?.location,
                        ownerId = ownerId,
                        ownerName = ownerProfile?.fullName ?: "Pemilik Makanan",
                        requesterId = requesterId,
                        requesterName = requesterProfile?.fullName ?: "Pengguna",
                        requesterPhone = requesterProfile?.phone,
                        requestedQuantity = pickup.quantity,
                        availableQuantity = foodInfo?.quantity ?: pickup.quantity,
                        requestDate = displayDate,
                        pickupDate = pickup.pickupDate,
                        status = pickup.pickupStatus,
                        direction = if (isOwner) RequestDirection.INCOMING else RequestDirection.OUTGOING,
                        isOwner = isOwner
                    )
                }.sortedByDescending { it.requestDate }
            }
        }

    suspend fun updateRequestStatus(
        pickupId: Long,
        newStatus: String
    ): Result<ManageRequestItem> = withContext(Dispatchers.IO) {
        runCatching {
            val currentUserId = getCurrentUserIdOrNull() ?: "demo-user-001"
            val normalizedStatus = newStatus.lowercase()
            
            // Map status without forcing rejected to cancelled (using "rejected" as requested)
            val mappedStatus = when (normalizedStatus) {
                "accepted", "confirmed" -> "confirmed"
                "rejected", "cancelled" -> "rejected"
                "completed" -> "completed"
                else -> throw IllegalArgumentException("Status tindakan tidak valid: $newStatus")
            }

            val reasonParam = when (mappedStatus) {
                "rejected" -> "Ditolak oleh pemberi makanan"
                "confirmed" -> "Permintaan disetujui"
                "completed" -> "Pengambilan selesai"
                else -> "Pembaruan status"
            }

            // Update in mockRequests immediately for responsiveness
            val mockIndex = mockRequests.indexOfFirst { it.pickupId == pickupId }
            val updatedMockItem = if (mockIndex != -1) {
                val old = mockRequests[mockIndex]
                val updated = old.copy(status = mappedStatus)
                mockRequests[mockIndex] = updated
                updated
            } else {
                null
            }

            // Update via Supabase RPC `change_pickup_status(p_pickup_id, p_new_status, p_rejection_reason)` matching exact database schema
            try {
                Log.d("SupabaseRepo", "Calling RPC change_pickup_status for pickup $pickupId with status $mappedStatus")
                client.postgrest.rpc(
                    "change_pickup_status",
                    buildJsonObject {
                        put("p_pickup_id", pickupId)
                        put("p_new_status", mappedStatus)
                        put("p_rejection_reason", reasonParam)
                    }
                )
                Log.d("SupabaseRepo", "Successfully executed RPC change_pickup_status for pickup $pickupId")
            } catch (e: Exception) {
                Log.e("SupabaseRepo", "Failed RPC change_pickup_status: ${e.message}", e)
                throw e
            }

            val refreshedList = getRequestsForCurrentUser().getOrThrow()
            refreshedList.firstOrNull { it.pickupId == pickupId }
                ?: updatedMockItem ?: ManageRequestItem(
                    pickupId = pickupId,
                    foodId = 101L,
                    foodName = "Makanan",
                    foodDescription = null,
                    foodImageUrl = null,
                    foodLocation = null,
                    ownerId = currentUserId,
                    ownerName = "Pemilik Makanan",
                    requesterId = "demo-user-002",
                    requesterName = "Penerima",
                    requesterPhone = null,
                    requestedQuantity = 1,
                    availableQuantity = 5,
                    requestDate = "2026-12-14",
                    pickupDate = null,
                    status = mappedStatus,
                    direction = RequestDirection.INCOMING,
                    isOwner = true
                ).also { mockRequests.add(it) }
        }
    }

    suspend fun deletePickup(pickupId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            mockRequests.removeAll { it.pickupId == pickupId }
            try {
                Log.d("SupabaseRepo", "Attempting to delete pickup $pickupId from Supabase")
                client.from("pickups").delete {
                    filter {
                        eq("id", pickupId)
                    }
                }
                Log.d("SupabaseRepo", "Successfully deleted pickup $pickupId from Supabase")
            } catch (e: Exception) {
                Log.e("SupabaseRepo", "Failed to delete pickup $pickupId from Supabase: ${e.message}", e)
            }
            Unit
        }
    }

    suspend fun setFavorite(pickupId: Long, isFavorite: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Log.d("SupabaseRepo", "Toggled local favorite for pickup $pickupId to $isFavorite")
            Unit
        }
    }
}
