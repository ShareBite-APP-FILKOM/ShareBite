package com.example.sharebite.data.repository

import android.util.Log
import com.example.sharebite.data.model.ManageRequestItem
import com.example.sharebite.data.model.PickupRequestDto
import com.example.sharebite.data.model.PickupStatus
import com.example.sharebite.data.model.PickupStatusUpdateDto
import com.example.sharebite.data.model.RequestDirection
import com.example.sharebite.data.model.RequestFoodListingDto
import com.example.sharebite.data.model.RequestProfileDto
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

    private val mockRequests = mutableListOf(
        // Active / Pending (Aktivitas - Permintaan Masuk)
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
        ),
        // Active / Confirmed (Aktivitas - Permintaan Masuk / Pengambilan)
        ManageRequestItem(
            pickupId = 2L,
            foodId = 102L,
            foodName = "Aneka Roti Manis & Pastry",
            foodDescription = "Aneka roti yang masih layak dikonsumsi.",
            foodImageUrl = null,
            foodLocation = "Soekarno Hatta, Malang",
            ownerId = "demo-user-001",
            ownerName = "Dimas Anggara",
            requesterId = "demo-user-003",
            requesterName = "Siti Rahma",
            requesterPhone = "081987654321",
            requestedQuantity = 1,
            availableQuantity = 6,
            requestDate = "14 Des 2026 - 09:30",
            pickupDate = "14 Des 2026 - 12:00",
            status = PickupStatus.CONFIRMED,
            direction = RequestDirection.INCOMING,
            isOwner = true
        ),
        // Active / Outgoing Pending (Aktivitas - Pengambilan Saya)
        ManageRequestItem(
            pickupId = 3L,
            foodId = 103L,
            foodName = "Bubur Ayam Spesial",
            foodDescription = "Bubur hangat dengan suwiran ayam.",
            foodImageUrl = null,
            foodLocation = "Lowokwaru, Malang",
            ownerId = "demo-user-002",
            ownerName = "Resto Sambal Hijau",
            requesterId = "demo-user-001",
            requesterName = "Dimas Anggara",
            requesterPhone = "081234567890",
            requestedQuantity = 1,
            availableQuantity = 4,
            requestDate = "14 Des 2026 - 11:00",
            pickupDate = "14 Des 2026 - 13:00",
            status = PickupStatus.PENDING,
            direction = RequestDirection.OUTGOING,
            isOwner = false
        ),
        // Finished / History (Riwayat)
        ManageRequestItem(
            pickupId = 4L,
            foodId = 104L,
            foodName = "Kue Basah Tradisional",
            foodDescription = "Kue tradisional aneka rasa.",
            foodImageUrl = null,
            foodLocation = "Lowokwaru, Malang",
            ownerId = "demo-user-001",
            ownerName = "Dimas Anggara",
            requesterId = "demo-user-004",
            requesterName = "Budi Santoso",
            requesterPhone = "081122334455",
            requestedQuantity = 4,
            availableQuantity = 4,
            requestDate = "10 Nov 2024 - 11:00 WIB",
            pickupDate = null,
            status = PickupStatus.CANCELLED,
            direction = RequestDirection.INCOMING,
            isOwner = true
        ),
        ManageRequestItem(
            pickupId = 5L,
            foodId = 105L,
            foodName = "Paket Buah Segar",
            foodDescription = "Apel, jeruk, dan pisang pilihan.",
            foodImageUrl = null,
            foodLocation = "Blimbing, Malang",
            ownerId = "demo-user-005",
            ownerName = "Rian Hidayat",
            requesterId = "demo-user-001",
            requesterName = "Dimas Anggara",
            requesterPhone = "081234567890",
            requestedQuantity = 2,
            availableQuantity = 5,
            requestDate = "06 Nov 2024 - 09:30 WIB",
            pickupDate = "06 Nov 2024 - 10:00 WIB",
            status = PickupStatus.COMPLETED,
            direction = RequestDirection.OUTGOING,
            isOwner = false
        ),
        ManageRequestItem(
            pickupId = 6L,
            foodId = 106L,
            foodName = "Soto Ayam Lamongan",
            foodDescription = "Soto ayam hangat dengan kuah segar.",
            foodImageUrl = null,
            foodLocation = "Dinoyo, Malang",
            ownerId = "demo-user-001",
            ownerName = "Dimas Anggara",
            requesterId = "demo-user-006",
            requesterName = "Warung Soto Cak Amir",
            requesterPhone = "081234567890",
            requestedQuantity = 1,
            availableQuantity = 3,
            requestDate = "04 Nov 2024 - 12:00 WIB",
            pickupDate = "04 Nov 2024 - 13:00 WIB",
            status = PickupStatus.COMPLETED,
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

                if (mergedPickups.isEmpty() && mockRequests.isNotEmpty()) {
                    return@runCatching mockRequests.toList()
                }

                val profileIds = buildSet {
                    mergedPickups.forEach { pickup ->
                        pickup.requesterId?.let { add(it) }
                        pickup.requester?.id?.let { add(it) }
                        pickup.food?.ownerId?.let { add(it) }
                        ownedFoodMap[pickup.foodId]?.ownerId?.let { add(it) }
                    }
                }
                val profilesMap = fetchProfilesByIds(profileIds)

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
            }.recover {
                mockRequests.toList()
            }
        }

    suspend fun updateRequestStatus(
        pickupId: Long,
        newStatus: String
    ): Result<ManageRequestItem> = withContext(Dispatchers.IO) {
        runCatching {
            val currentUserId = getCurrentUserIdOrNull()
            val normalizedStatus = newStatus.lowercase()
            
            val mappedStatus = when (normalizedStatus) {
                PickupStatus.ACCEPTED, PickupStatus.CONFIRMED -> PickupStatus.CONFIRMED
                PickupStatus.REJECTED, PickupStatus.CANCELLED -> PickupStatus.CANCELLED
                PickupStatus.COMPLETED -> PickupStatus.COMPLETED
                else -> throw IllegalArgumentException("Status tindakan tidak valid: $newStatus")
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

            if (currentUserId != null) {
                try {
                    Log.d("SupabaseRepo", "Attempting to update request status for pickup $pickupId to $mappedStatus in Supabase")
                    val existingList = client.from("pickups")
                        .select(
                            columns = Columns.raw(
                                "id, food_id, user_id, quantity, pickup_status, pickup_date, created_at, " +
                                        "food_listings(id, user_id, food_name, description, quantity, image_url, location, status, created_at), " +
                                        "profiles(id, full_name, email, phone, role)"
                            )
                        ) {
                            filter {
                                eq("id", pickupId)
                            }
                        }
                        .decodeList<PickupRequestDto>()

                    val target = existingList.firstOrNull()
                    if (target != null) {
                        client.from("pickups")
                            .update(PickupStatusUpdateDto(pickupStatus = mappedStatus)) {
                                filter {
                                    eq("id", pickupId)
                                }
                            }
                        Log.d("SupabaseRepo", "Successfully updated request status for pickup $pickupId to $mappedStatus in Supabase")
                    }
                } catch (e: Exception) {
                    Log.e("SupabaseRepo", "Failed to update request status in Supabase: ${e.message}", e)
                }
            }

            updatedMockItem ?: mockRequests.firstOrNull { it.pickupId == pickupId }
                ?: ManageRequestItem(
                    pickupId = pickupId,
                    foodId = 101L,
                    foodName = "Makanan",
                    foodDescription = null,
                    foodImageUrl = null,
                    foodLocation = null,
                    ownerId = currentUserId ?: "demo-user-001",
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
