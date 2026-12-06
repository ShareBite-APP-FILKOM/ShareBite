package com.app.sharebite.data.local

import androidx.room.withTransaction
import com.app.sharebite.data.local.entity.UserEntity
import com.app.sharebite.data.local.entity.FoodEntity
import com.app.sharebite.data.local.entity.RequestEntity
import com.app.sharebite.data.local.entity.NotificationEntity

object DummyData {

    const val DEMO_USER_ID = "demo-user-001"

    private const val HOUR = 60 * 60 * 1000L

    suspend fun seedDatabase(database: AppDatabase) {

        database.withTransaction {

            // Prevent duplicate initialization
            if (database.userDao()
                    .getUserById(DEMO_USER_ID) != null
            ) {
                return@withTransaction
            }

            val now = System.currentTimeMillis()

            // ========================
            // USERS
            // ========================

            val users = listOf(
                UserEntity(
                    id = DEMO_USER_ID,
                    name = "Dimas Anggara",
                    email = "dimas@example.com"
                ),
                UserEntity(
                    id = "demo-user-002",
                    name = "Resto Sambal Hijau",
                    email = "resto@example.com"
                ),
                UserEntity(
                    id = "demo-user-003",
                    name = "Toko Roti Bu Siti",
                    email = "rotisiti@example.com"
                )
            )

            // ========================
            // FOODS
            // ========================

            val foods = listOf(

                FoodEntity(
                    id = "demo-food-001",
                    providerId = "demo-user-002",
                    name = "Nasi Kotak Ayam Bakar",
                    category = "Makanan Berat",
                    description = "Nasi, ayam bakar, sayur, dan sambal.",
                    totalPortions = 10,
                    availablePortions = 10,
                    location = "FILKOM Universitas Brawijaya",
                    preparedAt = now - HOUR,
                    pickupDeadline = now + 3 * HOUR,
                    foodCondition = "Baru dimasak",
                    allergens = "Kedelai",
                    safetyConfirmed = true
                ),

                FoodEntity(
                    id = "demo-food-002",
                    providerId = "demo-user-003",
                    name = "Aneka Roti Manis & Pastry",
                    category = "Roti & Pastry",
                    description = "Aneka roti yang masih layak dikonsumsi.",
                    totalPortions = 8,
                    availablePortions = 6,
                    location = "Soekarno Hatta, Malang",
                    preparedAt = now - 2 * HOUR,
                    pickupDeadline = now + 5 * HOUR,
                    foodCondition = "Layak konsumsi",
                    allergens = "Telur, susu, gluten",
                    safetyConfirmed = true
                ),

                FoodEntity(
                    id = "demo-food-003",
                    providerId = DEMO_USER_ID,
                    name = "Pisang Cavendish Segar",
                    category = "Buah & Sayur",
                    description = "Pisang segar dalam kondisi baik.",
                    totalPortions = 5,
                    availablePortions = 4,
                    location = "Lowokwaru, Malang",
                    preparedAt = now - HOUR,
                    pickupDeadline = now + 6 * HOUR,
                    foodCondition = "Segar",
                    safetyConfirmed = true
                ),

                FoodEntity(
                    id = "demo-food-004",
                    providerId = "demo-user-002",
                    name = "Snack Box Rapat",
                    category = "Minuman & Camilan",
                    description = "Snack box sisa acara yang belum dibuka.",
                    totalPortions = 12,
                    availablePortions = 12,
                    location = "Ketawanggede, Malang",
                    preparedAt = now - HOUR,
                    pickupDeadline = now + 3 * HOUR,
                    foodCondition = "Kemasan tersegel",
                    allergens = "Gluten, telur",
                    safetyConfirmed = true
                )
            )

            // ========================
            // PICKUP REQUESTS
            // ========================

            val requests = listOf(

                RequestEntity(
                    id = "demo-request-001",
                    foodId = "demo-food-001",
                    recipientId = DEMO_USER_ID,
                    providerId = "demo-user-002",
                    quantity = 1,
                    status = "PENDING",
                    requestedAt = now - 20 * 60 * 1000L
                ),

                RequestEntity(
                    id = "demo-request-002",
                    foodId = "demo-food-002",
                    recipientId = DEMO_USER_ID,
                    providerId = "demo-user-003",
                    quantity = 2,
                    status = "APPROVED",
                    requestedAt = now - HOUR,
                    approvedAt = now - 30 * 60 * 1000L
                ),

                RequestEntity(
                    id = "demo-request-003",
                    foodId = "demo-food-003",
                    recipientId = "demo-user-002",
                    providerId = DEMO_USER_ID,
                    quantity = 1,
                    status = "COMPLETED",
                    requestedAt = now - 3 * HOUR,
                    approvedAt = now - 2 * HOUR,
                    completedAt = now - HOUR
                )
            )

            // ========================
            // NOTIFICATIONS
            // ========================

            val notifications = listOf(

                NotificationEntity(
                    id = "demo-notif-001",
                    userId = DEMO_USER_ID,
                    requestId = "demo-request-002",
                    foodId = "demo-food-002",
                    title = "Permintaan Disetujui",
                    message = "Permintaan pengambilan roti telah disetujui.",
                    type = "REQUEST_APPROVED",
                    isRead = false,
                    createdAt = now - 30 * 60 * 1000L
                ),

                NotificationEntity(
                    id = "demo-notif-002",
                    userId = DEMO_USER_ID,
                    requestId = "demo-request-003",
                    foodId = "demo-food-003",
                    title = "Pengambilan Selesai",
                    message = "Serah terima makanan berhasil diselesaikan.",
                    type = "REQUEST_COMPLETED",
                    isRead = true,
                    createdAt = now - HOUR
                ),

                NotificationEntity(
                    id = "demo-notif-003",
                    userId = DEMO_USER_ID,
                    foodId = "demo-food-004",
                    title = "Makanan Baru Tersedia",
                    message = "Ada makanan baru di sekitarmu.",
                    type = "NEW_FOOD",
                    isRead = false,
                    createdAt = now
                )
            )

            // Insert dummy data into Room
            database.userDao().upsertUsers(users)

            database.foodDao().upsertFoods(foods)

            database.requestDao().upsertRequests(requests)

            database.notificationDao()
                .upsertNotifications(notifications)
        }
    }
}
