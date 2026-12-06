package com.app.sharebite.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.app.sharebite.data.local.entity.RequestEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RequestDao {

    @Upsert
    suspend fun upsertRequest(request: RequestEntity)

    @Upsert
    suspend fun upsertRequests(requests: List<RequestEntity>)

    @Query("SELECT * FROM requests WHERE id = :requestId")
    fun observeRequestById(
        requestId: String
    ): Flow<RequestEntity?>

    @Query("SELECT * FROM requests WHERE id = :requestId")
    suspend fun getRequestById(
        requestId: String
    ): RequestEntity?

    @Query("""
        SELECT * FROM requests
        WHERE recipientId = :userId
        ORDER BY requestedAt DESC
    """)
    fun observeMyRequests(
        userId: String
    ): Flow<List<RequestEntity>>

    @Query("""
        SELECT * FROM requests
        WHERE providerId = :userId
        ORDER BY requestedAt DESC
    """)
    fun observeIncomingRequests(
        userId: String
    ): Flow<List<RequestEntity>>

    @Query("""
        SELECT * FROM requests
        WHERE recipientId = :userId
        AND status IN ('COMPLETED', 'REJECTED', 'CANCELLED')
        ORDER BY requestedAt DESC
    """)
    fun observeReceivedHistory(
        userId: String
    ): Flow<List<RequestEntity>>

    @Query("""
        SELECT * FROM requests
        WHERE providerId = :userId
        AND status IN ('COMPLETED', 'REJECTED', 'CANCELLED')
        ORDER BY requestedAt DESC
    """)
    fun observeGivenHistory(
        userId: String
    ): Flow<List<RequestEntity>>
}
