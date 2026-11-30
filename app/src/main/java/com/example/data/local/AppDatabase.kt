package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.example.data.local.dao.CatalogueDao
import com.example.data.local.dao.CustomerDao
import com.example.data.local.dao.DealerSettingsDao
import com.example.data.local.dao.FollowUpDao
import com.example.data.local.dao.QuotationDao
import com.example.data.local.entity.CatalogueUpdateLogEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.DealerSettingsEntity
import com.example.data.local.entity.FollowUpEntity
import com.example.data.local.entity.ManufacturerEntity
import com.example.data.local.entity.QuotationEntity
import com.example.data.local.entity.VehicleColourEntity
import com.example.data.local.entity.VehicleModelEntity
import com.example.data.local.entity.VehicleVariantEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

@Database(
    entities = [
        ManufacturerEntity::class,
        VehicleModelEntity::class,
        VehicleVariantEntity::class,
        VehicleColourEntity::class,
        CustomerEntity::class,
        QuotationEntity::class,
        FollowUpEntity::class,
        DealerSettingsEntity::class,
        CatalogueUpdateLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun catalogueDao(): CatalogueDao
    abstract fun customerDao(): CustomerDao
    abstract fun quotationDao(): QuotationDao
    abstract fun followUpDao(): FollowUpDao
    abstract fun dealerSettingsDao(): DealerSettingsDao

    suspend fun ensureSeeded() {
        val catalogueDao = catalogueDao()
        val settingsDao = dealerSettingsDao()
        if (settingsDao.getSettingsOnce() == null) {
            settingsDao.upsertSettings(DealerSettingsEntity())
        }
        if (catalogueDao.getManufacturerCount() == 0) {
            withTransaction {
                if (catalogueDao.getManufacturerCount() == 0) {
                    val today = "2026-11-30"
                    CatalogueSeedData.getAllManufacturers().forEach { mfg ->
                        val mfgSlug = slugify(mfg.name)
                        val mfgId = catalogueDao.insertManufacturer(
                            ManufacturerEntity(
                                stableId = "mfg_$mfgSlug",
                                name = mfg.name,
                                country = mfg.country,
                                hasPetrol = mfg.hasPetrol,
                                hasElectric = mfg.hasElectric,
                                officialWebsite = mfg.officialWebsite,
                                sourceUrl = mfg.officialWebsite,
                                lastVerifiedDate = today,
                                catalogueVersion = 1,
                                sortOrder = mfg.sortOrder
                            )
                        )
                        mfg.models.forEach { model ->
                            val modelSlug = slugify(model.name)
                            val modelId = catalogueDao.insertModel(
                                VehicleModelEntity(
                                    stableId = "mdl_${mfgSlug}_$modelSlug",
                                    manufacturerId = mfgId,
                                    name = model.name,
                                    vehicleType = model.vehicleType,
                                    fuelType = model.fuelCategory.label,
                                    officialProductUrl = model.officialProductUrl,
                                    sourceUrl = model.officialProductUrl,
                                    imageSource = "${mfg.name} Official Specification",
                                    lastVerifiedDate = today,
                                    catalogueVersion = 1,
                                    availabilityStatus = model.status.name
                                )
                            )
                            model.variants.forEach { variant ->
                                val varSlug = slugify(variant.name)
                                val variantId = catalogueDao.insertVariant(
                                    VehicleVariantEntity(
                                        stableId = "var_${mfgSlug}_${modelSlug}_$varSlug",
                                        modelId = modelId,
                                        name = variant.name,
                                        referenceExShowroomInr = variant.exShowroomInr,
                                        specSummary = variant.spec,
                                        sourceUrl = model.officialProductUrl,
                                        lastVerifiedDate = today,
                                        catalogueVersion = 1,
                                        availabilityStatus = variant.status.name
                                    )
                                )
                                variant.colours.forEach { colour ->
                                    val clrSlug = slugify(colour.name)
                                    catalogueDao.insertColour(
                                        VehicleColourEntity(
                                            stableId = "clr_${mfgSlug}_${modelSlug}_${varSlug}_$clrSlug",
                                            variantId = variantId,
                                            name = colour.name,
                                            hexCode = colour.hex,
                                            imageSource = "${mfg.name} Official Specification",
                                            lastVerifiedDate = today,
                                            catalogueVersion = 1,
                                            availabilityStatus = variant.status.name
                                        )
                                    )
                                }
                            }
                        }
                    }
                    catalogueDao.insertUpdateLog(
                        CatalogueUpdateLogEntity(
                            success = true,
                            summary = "Initial verified Indian market two-wheeler catalogue loaded (Manual Mode v1)",
                            verifiedCount = catalogueDao.getManufacturerCount()
                        )
                    )
                }
            }
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun slugify(raw: String): String =
            raw.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "item" }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "svanam_motors.db"
                )
                    .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
                    .build()
                INSTANCE = instance
                CoroutineScope(Dispatchers.IO).launch {
                    instance.ensureSeeded()
                }
                instance
            }
        }
    }
}
