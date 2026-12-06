package com.app.sharebite.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.app.sharebite.data.local.entity.FoodEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {

    @Upsert
    suspend fun upsertFood(food: FoodEntity)

    @Upsert
    suspend fun upsertFoods(foods: List<FoodEntity>)

    @Query("SELECT * FROM foods ORDER BY createdAt DESC")
    fun observeAllFoods(): Flow<List<FoodEntity>>

    @Query("""
        SELECT * FROM foods
        WHERE status = 'AVAILABLE'
        AND availablePortions > 0
        AND pickupDeadline > :currentTime
        ORDER BY createdAt DESC
    """)
    fun observeAvailableFoods(
        currentTime: Long
    ): Flow<List<FoodEntity>>

    @Query("SELECT * FROM foods WHERE id = :foodId")
    fun observeFoodById(foodId: String): Flow<FoodEntity?>

    @Query("SELECT * FROM foods WHERE id = :foodId")
    suspend fun getFoodById(foodId: String): FoodEntity?

    @Query("""
        SELECT * FROM foods
        WHERE providerId = :providerId
        ORDER BY createdAt DESC
    """)
    fun observeFoodsByProvider(
        providerId: String
    ): Flow<List<FoodEntity>>

    @Query("DELETE FROM foods WHERE id = :foodId")
    suspend fun deleteFood(foodId: String)
}
