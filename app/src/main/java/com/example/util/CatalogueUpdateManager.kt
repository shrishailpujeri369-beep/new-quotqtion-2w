package com.example.util

import com.example.data.local.AppDatabase
import com.example.data.repository.CatalogueStatusSnapshot
import com.example.data.repository.CatalogueSyncMode
import com.example.data.repository.CatalogueSyncPort
import com.example.data.repository.InactiveManualCatalogueSyncPort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Manages local catalogue status and holds the inactive future sync port.
 * Automatic scraping, downloading, or background sync is intentionally disabled.
 */
object CatalogueUpdateManager {

    val syncPort: CatalogueSyncPort = InactiveManualCatalogueSyncPort()

    suspend fun getLocalCatalogueStatus(db: AppDatabase): CatalogueStatusSnapshot =
        withContext(Dispatchers.IO) {
            val dao = db.catalogueDao()
            val settings = db.dealerSettingsDao().getSettingsOnce()
            CatalogueStatusSnapshot(
                mode = CatalogueSyncMode.MANUAL_OFFLINE_ONLY,
                catalogueVersion = settings?.activeCatalogueVersion ?: 1,
                manufacturerCount = dao.getManufacturerCount(),
                modelCount = dao.getModelCount(),
                variantCount = dao.getVariantCount(),
                colourCount = dao.getColourCount(),
                statusMessage = "Catalogue is manually managed offline (no automatic network updates active). Schema is ready for future catalogue service integration."
            )
        }
}
