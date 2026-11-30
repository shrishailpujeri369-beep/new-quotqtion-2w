package com.example.data.repository

/**
 * Future-ready contract for connecting a legitimate, authorised online two-wheeler
 * catalogue service later without refactoring the local Room schema, dropdown UI,
 * or saved quotation snapshots.
 *
 * Currently inactive: all catalogue management is manual and strictly offline.
 */
enum class CatalogueSyncMode {
    MANUAL_OFFLINE_ONLY,
    FUTURE_ONLINE_SERVICE_READY
}

data class CatalogueStatusSnapshot(
    val mode: CatalogueSyncMode,
    val catalogueVersion: Int,
    val manufacturerCount: Int,
    val modelCount: Int,
    val variantCount: Int,
    val colourCount: Int,
    val statusMessage: String
)

data class RemoteCataloguePackage(
    val version: Int,
    val publishedDate: String,
    val sourceAttribution: String
)

interface CatalogueSyncPort {
    val isOnlineSyncEnabled: Boolean
    suspend fun checkAvailableUpdate(): Result<RemoteCataloguePackage?>
}

/**
 * Default inactive implementation ensuring zero background network activity
 * and zero automatic model/variant/colour modifications.
 */
class InactiveManualCatalogueSyncPort : CatalogueSyncPort {
    override val isOnlineSyncEnabled: Boolean = false

    override suspend fun checkAvailableUpdate(): Result<RemoteCataloguePackage?> {
        return Result.success(null)
    }
}
