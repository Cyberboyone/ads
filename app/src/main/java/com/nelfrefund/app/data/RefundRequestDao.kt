package com.nelfrefund.app.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface RefundRequestDao {
    @Upsert
    suspend fun upsert(request: RefundRequestEntity)

    @Query("SELECT * FROM refund_requests ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<RefundRequestEntity>>

    @Query("SELECT * FROM refund_requests WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RefundRequestEntity?

    @Query("DELETE FROM refund_requests WHERE id = :id")
    suspend fun deleteById(id: String)
}
