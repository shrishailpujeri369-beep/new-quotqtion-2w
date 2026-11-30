package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.QuotationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuotationDao {
    @Query("SELECT * FROM quotations ORDER BY createdAt DESC")
    fun observeAllQuotations(): Flow<List<QuotationEntity>>

    @Query("SELECT * FROM quotations ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecentQuotations(limit: Int = 5): Flow<List<QuotationEntity>>

    @Query("SELECT * FROM quotations ORDER BY createdAt DESC")
    suspend fun getAllQuotationsOnce(): List<QuotationEntity>

    @Query("SELECT * FROM quotations WHERE id = :id LIMIT 1")
    fun observeQuotationById(id: Long): Flow<QuotationEntity?>

    @Query("SELECT * FROM quotations WHERE id = :id LIMIT 1")
    suspend fun getQuotationById(id: Long): QuotationEntity?

    @Query("SELECT * FROM quotations WHERE quotationNumber = :number LIMIT 1")
    suspend fun getByQuotationNumber(number: String): QuotationEntity?

    @Query("SELECT * FROM quotations WHERE customerId = :customerId ORDER BY createdAt DESC")
    fun observeQuotationsForCustomer(customerId: Long): Flow<List<QuotationEntity>>

    @Query("SELECT COUNT(*) FROM quotations")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM quotations WHERE createdAt >= :monthStartMillis")
    fun observeMonthCount(monthStartMillis: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertQuotation(quotation: QuotationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuotation(quotation: QuotationEntity): Long

    @Update
    suspend fun updateQuotation(quotation: QuotationEntity)

    @Query("UPDATE quotations SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query(
        "UPDATE quotations SET snapshotCustomerName = 'Closed Customer', snapshotCustomerMobile = '', snapshotCustomerAddress = '', buyerPhotoPath = '', buyerPhotoPermissionGranted = 0, customerId = NULL, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun anonymizeQuotationPersonalData(id: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM quotations WHERE id = :id")
    suspend fun deleteQuotationById(id: Long)

    @Query("DELETE FROM quotations")
    suspend fun deleteAll()
}
