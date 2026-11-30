package com.example.data.repository

import com.example.data.remote.CatalogueFeedConfig

/**
 * Online-first catalogue synchronisation contract & local status snapshot.
 * The online GitHub HTTPS JSON feed is authoritative for OEM catalogue updates
 * while Room SQLite keeps all data cached locally for instant offline quoting.
 */
enum class CatalogueSyncMode {
    ONLINE_FIRST_AUTO_SYNC
}

data class CatalogueStatusSnapshot(
    val mode: CatalogueSyncMode = CatalogueSyncMode.ONLINE_FIRST_AUTO_SYNC,
    val catalogueVersion: Int = 0,
    val latestRemoteVersion: Int? = null,
    val initialCatalogueDownloaded: Boolean = false,
    val lastCheckedMillis: Long? = null,
    val lastSuccessfulUpdateMillis: Long? = null,
    val lastErrorMessage: String = "",
    val feedUrl: String = CatalogueFeedConfig.MANIFEST_URL,
    val manufacturerCount: Int = 0,
    val modelCount: Int = 0,
    val variantCount: Int = 0,
    val colourCount: Int = 0,
    val statusMessage: String = "Initial online catalogue download required"
)
