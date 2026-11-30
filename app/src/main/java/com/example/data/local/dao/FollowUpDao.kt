package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.FollowUpEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FollowUpDao {
    @Query("SELECT * FROM follow_ups ORDER BY scheduledDateMillis ASC")
    fun observeAllFollowUps(): Flow<List<FollowUpEntity>>

    @Query("SELECT * FROM follow_ups WHERE status = 'PENDING' ORDER BY scheduledDateMillis ASC")
    fun observePendingFollowUps(): Flow<List<FollowUpEntity>>

    @Query("SELECT COUNT(*) FROM follow_ups WHERE status = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM follow_ups ORDER BY scheduledDateMillis ASC")
    suspend fun getAllFollowUpsOnce(): List<FollowUpEntity>

    @Query("SELECT * FROM follow_ups WHERE quotationId = :quotationId LIMIT 1")
    suspend fun getByQuotationId(quotationId: Long): FollowUpEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollowUp(followUp: FollowUpEntity): Long

    @Update
    suspend fun updateFollowUp(followUp: FollowUpEntity)

    @Query("UPDATE follow_ups SET customerName = 'Closed Customer', customerMobile = '' WHERE quotationId = :quotationId")
    suspend fun anonymizeFollowUpForQuotation(quotationId: Long)

    @Query("DELETE FROM follow_ups WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM follow_ups")
    suspend fun deleteAll()
}
