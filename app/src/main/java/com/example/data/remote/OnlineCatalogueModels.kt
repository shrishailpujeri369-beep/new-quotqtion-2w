package com.example.data.remote

import com.example.data.local.entity.AvailabilityStatus

enum class SyncErrorType {
    NO_INTERNET,
    TIMEOUT,
    SERVER_ERROR,
    INTERRUPTED_DOWNLOAD,
    INVALID_DATA,
    SECURITY_HTTPS_REQUIRED
}

class CatalogueSyncException(
    val errorType: SyncErrorType,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause) {
    val isTransientRetryable: Boolean
        get() = errorType == SyncErrorType.NO_INTERNET ||
            errorType == SyncErrorType.TIMEOUT ||
            errorType == SyncErrorType.SERVER_ERROR ||
            errorType == SyncErrorType.INTERRUPTED_DOWNLOAD
}

data class RemoteCatalogueManifest(
    val schemaVersion: Int,
    val catalogueVersion: Int,
    val publishedDate: String,
    val lastVerifiedDate: String,
    val catalogueUrl: String,
    val manufacturerCount: Int,
    val modelCount: Int,
    val variantCount: Int,
    val colourCount: Int,
    val notes: String
)

data class OnlineColourDto(
    val stableId: String,
    val name: String,
    val hexCode: String,
    val imageUrl: String,
    val imageSource: String,
    val imageLicenseInfo: String,
    val availabilityStatus: AvailabilityStatus
)

data class OnlineVariantDto(
    val stableId: String,
    val name: String,
    val referenceExShowroomInr: Double,
    val specSummary: String,
    val officialSourceUrl: String,
    val availabilityStatus: AvailabilityStatus,
    val colours: List<OnlineColourDto>
)

data class OnlineModelDto(
    val stableId: String,
    val manufacturerStableId: String,
    val name: String,
    val vehicleCategory: String,
    val fuelType: String,
    val launchYear: Int?,
    val officialSourceUrl: String,
    val imageUrl: String,
    val imageSource: String,
    val imageLicenseInfo: String,
    val lastVerifiedDate: String,
    val availabilityStatus: AvailabilityStatus,
    val variants: List<OnlineVariantDto>
)

data class OnlineManufacturerDto(
    val stableId: String,
    val name: String,
    val country: String,
    val hasPetrol: Boolean,
    val hasElectric: Boolean,
    val officialWebsite: String,
    val sourceUrl: String,
    val logoUrl: String,
    val logoLicenseInfo: String,
    val lastVerifiedDate: String,
    val availabilityStatus: AvailabilityStatus,
    val sortOrder: Int,
    val models: List<OnlineModelDto>
)

data class OnlineCataloguePayload(
    val schemaVersion: Int,
    val catalogueVersion: Int,
    val publishedDate: String,
    val lastVerifiedDate: String,
    val manufacturers: List<OnlineManufacturerDto>
)

data class CatalogueSyncProgress(
    val isRunning: Boolean = false,
    val stageLabel: String = "",
    val progressFraction: Float? = null,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val lastStatusMessage: String = "",
    val isError: Boolean = false
)

sealed class CatalogueSyncOutcome {
    data class Updated(
        val appliedVersion: Int,
        val manufacturerCount: Int,
        val modelCount: Int,
        val variantCount: Int,
        val colourCount: Int
    ) : CatalogueSyncOutcome()

    data class AlreadyUpToDate(
        val localVersion: Int,
        val remoteVersion: Int
    ) : CatalogueSyncOutcome()

    data class NoInternet(
        val hasLocalCatalogue: Boolean,
        val userMessage: String
    ) : CatalogueSyncOutcome()

    data class Failed(
        val errorType: SyncErrorType,
        val retryable: Boolean,
        val userMessage: String
    ) : CatalogueSyncOutcome()
}
