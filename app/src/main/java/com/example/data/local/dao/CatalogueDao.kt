package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.CatalogueUpdateLogEntity
import com.example.data.local.entity.ManufacturerEntity
import com.example.data.local.entity.VehicleColourEntity
import com.example.data.local.entity.VehicleModelEntity
import com.example.data.local.entity.VehicleVariantEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogueDao {
    @Query("SELECT * FROM manufacturers ORDER BY sortOrder ASC, name ASC")
    fun observeManufacturers(): Flow<List<ManufacturerEntity>>

    @Query("SELECT * FROM manufacturers ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllManufacturersOnce(): List<ManufacturerEntity>

    @Query("SELECT * FROM manufacturers WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findManufacturerByNameIgnoreCase(name: String): ManufacturerEntity?

    @Query("SELECT * FROM manufacturers WHERE stableId = :stableId LIMIT 1")
    suspend fun findManufacturerByStableId(stableId: String): ManufacturerEntity?

    @Query("SELECT COUNT(*) FROM manufacturers")
    suspend fun getManufacturerCount(): Int

    @Query("SELECT COUNT(*) FROM manufacturers WHERE isCustom = 0")
    suspend fun getOnlineManufacturerCount(): Int

    @Query("SELECT COUNT(*) FROM vehicle_models")
    suspend fun getModelCount(): Int

    @Query("SELECT COUNT(*) FROM vehicle_variants")
    suspend fun getVariantCount(): Int

    @Query("SELECT COUNT(*) FROM vehicle_colours")
    suspend fun getColourCount(): Int

    @Query("SELECT * FROM vehicle_models WHERE manufacturerId = :manufacturerId ORDER BY name ASC")
    fun observeModelsForManufacturer(manufacturerId: Long): Flow<List<VehicleModelEntity>>

    @Query("SELECT * FROM vehicle_models WHERE manufacturerId = :manufacturerId AND LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findModelByNameIgnoreCase(manufacturerId: Long, name: String): VehicleModelEntity?

    @Query("SELECT * FROM vehicle_models WHERE stableId = :stableId LIMIT 1")
    suspend fun findModelByStableId(stableId: String): VehicleModelEntity?

    @Query("SELECT * FROM vehicle_models ORDER BY name ASC")
    suspend fun getAllModelsOnce(): List<VehicleModelEntity>

    @Query("SELECT * FROM vehicle_models WHERE id = :modelId LIMIT 1")
    suspend fun getModelById(modelId: Long): VehicleModelEntity?

    @Query("SELECT * FROM vehicle_variants WHERE modelId = :modelId ORDER BY referenceExShowroomInr ASC, name ASC")
    fun observeVariantsForModel(modelId: Long): Flow<List<VehicleVariantEntity>>

    @Query("SELECT * FROM vehicle_variants WHERE modelId = :modelId AND LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findVariantByNameIgnoreCase(modelId: Long, name: String): VehicleVariantEntity?

    @Query("SELECT * FROM vehicle_variants WHERE stableId = :stableId LIMIT 1")
    suspend fun findVariantByStableId(stableId: String): VehicleVariantEntity?

    @Query("SELECT * FROM vehicle_variants ORDER BY name ASC")
    suspend fun getAllVariantsOnce(): List<VehicleVariantEntity>

    @Query("SELECT * FROM vehicle_colours WHERE variantId = :variantId ORDER BY name ASC")
    fun observeColoursForVariant(variantId: Long): Flow<List<VehicleColourEntity>>

    @Query("SELECT * FROM vehicle_colours WHERE variantId = :variantId AND LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findColourByNameIgnoreCase(variantId: Long, name: String): VehicleColourEntity?

    @Query("SELECT * FROM vehicle_colours WHERE stableId = :stableId LIMIT 1")
    suspend fun findColourByStableId(stableId: String): VehicleColourEntity?

    @Query("SELECT * FROM vehicle_colours ORDER BY name ASC")
    suspend fun getAllColoursOnce(): List<VehicleColourEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertManufacturer(manufacturer: ManufacturerEntity): Long

    @Update
    suspend fun updateManufacturer(manufacturer: ManufacturerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModel(model: VehicleModelEntity): Long

    @Update
    suspend fun updateModel(model: VehicleModelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVariant(variant: VehicleVariantEntity): Long

    @Update
    suspend fun updateVariant(variant: VehicleVariantEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertColour(colour: VehicleColourEntity): Long

    @Update
    suspend fun updateColour(colour: VehicleColourEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUpdateLog(log: CatalogueUpdateLogEntity): Long

    @Query("SELECT * FROM catalogue_update_logs ORDER BY timestampMillis DESC LIMIT 10")
    fun observeUpdateLogs(): Flow<List<CatalogueUpdateLogEntity>>

    @Query("SELECT COUNT(*) FROM vehicle_models WHERE manufacturerId = :mfgId AND isCustom = 1")
    suspend fun countCustomModelsUnderManufacturer(mfgId: Long): Int

    @Query("SELECT COUNT(*) FROM vehicle_variants WHERE modelId = :modelId AND isCustom = 1")
    suspend fun countCustomVariantsUnderModel(modelId: Long): Int

    @Query("SELECT COUNT(*) FROM vehicle_colours WHERE variantId = :variantId AND isCustom = 1")
    suspend fun countCustomColoursUnderVariant(variantId: Long): Int

    @Query("DELETE FROM manufacturers WHERE id = :id AND isCustom = 0")
    suspend fun deleteOnlineManufacturerById(id: Long)

    @Query("DELETE FROM vehicle_models WHERE id = :id AND isCustom = 0")
    suspend fun deleteOnlineModelById(id: Long)

    @Query("DELETE FROM vehicle_variants WHERE id = :id AND isCustom = 0")
    suspend fun deleteOnlineVariantById(id: Long)

    @Query("DELETE FROM vehicle_colours WHERE id = :id AND isCustom = 0")
    suspend fun deleteOnlineColourById(id: Long)

    @Query("DELETE FROM manufacturers WHERE isCustom = 1 AND id = :id")
    suspend fun deleteCustomManufacturer(id: Long)

    @Query("DELETE FROM vehicle_models WHERE isCustom = 1 AND id = :id")
    suspend fun deleteCustomModel(id: Long)

    @Query("DELETE FROM vehicle_variants WHERE isCustom = 1 AND id = :id")
    suspend fun deleteCustomVariant(id: Long)

    @Query("DELETE FROM vehicle_colours WHERE isCustom = 1 AND id = :id")
    suspend fun deleteCustomColour(id: Long)
}
