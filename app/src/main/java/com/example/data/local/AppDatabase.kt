package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun catalogueDao(): CatalogueDao
    abstract fun customerDao(): CustomerDao
    abstract fun quotationDao(): QuotationDao
    abstract fun followUpDao(): FollowUpDao
    abstract fun dealerSettingsDao(): DealerSettingsDao

    suspend fun ensureSettingsInitialized() {
        val settingsDao = dealerSettingsDao()
        if (settingsDao.getSettingsOnce() == null) {
            settingsDao.upsertSettings(DealerSettingsEntity())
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
                    instance.ensureSettingsInitialized()
                }
                instance
            }
        }
    }
}
