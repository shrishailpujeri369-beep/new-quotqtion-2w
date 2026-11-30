package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.CustomerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers WHERE isPersonalDataCleared = 0 ORDER BY updatedAt DESC")
    fun observeActiveCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY updatedAt DESC")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE mobile = :mobile AND isPersonalDataCleared = 0 LIMIT 1")
    suspend fun findActiveByMobile(mobile: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query(
        "UPDATE customers SET name = 'Closed Customer', mobile = '', address = '', isPersonalDataCleared = 1, updatedAt = :timestamp WHERE id = :customerId"
    )
    suspend fun clearPersonalData(customerId: Long, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM customers")
    suspend fun deleteAll()
}
