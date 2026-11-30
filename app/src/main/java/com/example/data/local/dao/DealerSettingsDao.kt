package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.DealerSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DealerSettingsDao {
    @Query("SELECT * FROM dealer_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<DealerSettingsEntity?>

    @Query("SELECT * FROM dealer_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsOnce(): DealerSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: DealerSettingsEntity)
}
