package com.example.util

import com.example.data.local.AppDatabase
import com.example.data.remote.CatalogueFeedConfig
import com.example.data.repository.CatalogueStatusSnapshot
import com.example.data.repository.CatalogueSyncMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Provides local Room catalogue status snapshots reflecting the online-first sync state.
 */
object CatalogueUpdateManager {

    suspend fun getLocalCatalogueStatus(db: AppDatabase): CatalogueStatusSnapshot =
        withContext(Dispatchers.IO) {
            val dao = db.catalogueDao()
            val settings = db.dealerSettingsDao().getSettingsOnce()
            val mfgCount = dao.getManufacturerCount()
            val mdlCount = dao.getModelCount()
            val varCount = dao.getVariantCount()
            val clrCount = dao.getColourCount()
            val isReady = (settings?.initialCatalogueDownloaded == true) && mfgCount > 0

            CatalogueStatusSnapshot(
                mode = CatalogueSyncMode.ONLINE_FIRST_AUTO_SYNC,
                catalogueVersion = settings?.activeCatalogueVersion ?: 0,
                latestRemoteVersion = settings?.latestRemoteCatalogueVersion,
                initialCatalogueDownloaded = isReady,
                lastCheckedMillis = settings?.lastCatalogueCheckMillis,
                lastSuccessfulUpdateMillis = settings?.lastSuccessfulUpdateMillis,
                lastErrorMessage = settings?.lastCatalogueErrorMessage.orEmpty(),
                feedUrl = settings?.activeFeedUrl?.ifBlank { CatalogueFeedConfig.MANIFEST_URL }
                    ?: CatalogueFeedConfig.MANIFEST_URL,
                manufacturerCount = mfgCount,
                modelCount = mdlCount,
                variantCount = varCount,
                colourCount = clrCount,
                statusMessage = settings?.lastCatalogueUpdateStatus?.ifBlank {
                    if (isReady) "Saved locally (v${settings.activeCatalogueVersion})"
                    else "Internet required for initial online catalogue download."
                } ?: "Internet required for initial online catalogue download."
            )
        }
}
