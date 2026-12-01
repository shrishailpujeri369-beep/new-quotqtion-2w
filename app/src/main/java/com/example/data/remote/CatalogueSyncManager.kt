package com.example.data.remote

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AvailabilityStatus
import com.example.data.local.entity.CatalogueUpdateLogEntity
import com.example.data.local.entity.DealerSettingsEntity
import com.example.data.local.entity.ManufacturerEntity
import com.example.data.local.entity.VehicleColourEntity
import com.example.data.local.entity.VehicleModelEntity
import com.example.data.local.entity.VehicleVariantEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Authoritative online-first catalogue synchroniser backed by local Room SQLite storage.
 *
 * Responsibilities:
 * 1. Check remote manifest version over HTTPS.
 * 2. Skip full download if local catalogue is already up to date.
 * 3. Stream full catalogue JSON with progress callbacks.
 * 4. Strictly validate entire payload BEFORE opening a database transaction.
 * 5. Upsert manufacturers, models, variants, and colours by stable ID while preserving
 *    dealer-created custom entries, dealer-attached local logos/photos, customers,
 *    follow-ups, settings, and historical quotation snapshots.
 */
class CatalogueSyncManager(
    private val db: AppDatabase,
    private val remoteDataSource: CatalogueRemoteDataSource,
    private val connectivityChecker: NetworkConnectivityChecker,
    private val manifestUrl: String = CatalogueFeedConfig.MANIFEST_URL,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val assetManifestProvider: (() -> String)? = null,
    private val assetCatalogueProvider: (() -> String)? = null
) {
    private val syncMutex = Mutex()

    private val _progress = MutableStateFlow(CatalogueSyncProgress())
    val progress: StateFlow<CatalogueSyncProgress> = _progress.asStateFlow()

    suspend fun syncCatalogue(
        isInitialSetup: Boolean = false,
        forceDownloadIfSameVersion: Boolean = false
    ): CatalogueSyncOutcome = syncMutex.withLock {
        val dao = db.catalogueDao()
        val settingsDao = db.dealerSettingsDao()
        val settings = settingsDao.getSettingsOnce() ?: DealerSettingsEntity().also {
            settingsDao.upsertSettings(it)
        }
        val localCount = dao.getManufacturerCount()
        val hasLocalCatalogue = settings.initialCatalogueDownloaded && localCount > 0
        val effectiveInitial = isInitialSetup || !hasLocalCatalogue

        val now = clockMillis()

        if (!connectivityChecker.isInternetAvailable()) {
            val offlineMsg = if (hasLocalCatalogue) {
                MSG_OFFLINE_SAVED_AVAILABLE
            } else {
                MSG_OFFLINE_INITIAL_SETUP
            }
            settingsDao.upsertSettings(
                settings.copy(
                    lastCatalogueCheckMillis = now,
                    lastCatalogueErrorMessage = offlineMsg,
                    lastCatalogueUpdateStatus = offlineMsg
                )
            )
            if (hasLocalCatalogue) {
                dao.insertUpdateLog(
                    CatalogueUpdateLogEntity(
                        timestampMillis = now,
                        success = false,
                        summary = "Update check skipped: internet unavailable (local v${settings.activeCatalogueVersion} preserved)",
                        verifiedCount = localCount
                    )
                )
            }
            _progress.value = CatalogueSyncProgress(
                isRunning = false,
                stageLabel = "",
                progressFraction = null,
                lastStatusMessage = offlineMsg,
                isError = true
            )
            return@withLock CatalogueSyncOutcome.NoInternet(hasLocalCatalogue, offlineMsg)
        }

        _progress.value = CatalogueSyncProgress(
            isRunning = true,
            stageLabel = "Checking online catalogue version...",
            progressFraction = null,
            lastStatusMessage = "Connecting to HTTPS catalogue feed...",
            isError = false
        )

        return@withLock try {
            val manifest = remoteDataSource.fetchManifest(manifestUrl)
            val checkTime = clockMillis()

            if (!effectiveInitial && !forceDownloadIfSameVersion &&
                manifest.catalogueVersion <= settings.activeCatalogueVersion &&
                dao.getOnlineManufacturerCount() > 0
            ) {
                settingsDao.upsertSettings(
                    settings.copy(
                        lastCatalogueCheckMillis = checkTime,
                        latestRemoteCatalogueVersion = manifest.catalogueVersion,
                        lastCatalogueErrorMessage = "",
                        lastCatalogueUpdateStatus = MSG_ALREADY_UP_TO_DATE
                    )
                )
                dao.insertUpdateLog(
                    CatalogueUpdateLogEntity(
                        timestampMillis = checkTime,
                        success = true,
                        summary = "Checked online: Catalogue v${settings.activeCatalogueVersion} is already up to date",
                        verifiedCount = localCount
                    )
                )
                _progress.value = CatalogueSyncProgress(
                    isRunning = false,
                    stageLabel = "Up to date",
                    progressFraction = 1f,
                    lastStatusMessage = MSG_ALREADY_UP_TO_DATE,
                    isError = false
                )
                CatalogueSyncOutcome.AlreadyUpToDate(
                    localVersion = settings.activeCatalogueVersion,
                    remoteVersion = manifest.catalogueVersion
                )
            } else {
                _progress.value = CatalogueSyncProgress(
                    isRunning = true,
                    stageLabel = "Downloading catalogue v${manifest.catalogueVersion}...",
                    progressFraction = 0f,
                    bytesDownloaded = 0L,
                    totalBytes = -1L,
                    lastStatusMessage = "Downloading v${manifest.catalogueVersion} over HTTPS...",
                    isError = false
                )

                val catalogueUrl = manifest.catalogueUrl.ifBlank { CatalogueFeedConfig.CATALOGUE_URL }
                val rawCatalogueJson = remoteDataSource.downloadCatalogueJson(catalogueUrl) { read, total ->
                    val fraction = if (total > 0L) (read.toFloat() / total.toFloat()).coerceIn(0f, 1f) else null
                    val pctText = fraction?.let { " (${(it * 100).toInt()}%)" }.orEmpty()
                    _progress.value = _progress.value.copy(
                        isRunning = true,
                        stageLabel = "Downloading catalogue v${manifest.catalogueVersion}$pctText...",
                        progressFraction = fraction,
                        bytesDownloaded = read,
                        totalBytes = total
                    )
                }

                _progress.value = _progress.value.copy(
                    stageLabel = "Validating catalogue integrity...",
                    progressFraction = 0.92f
                )
                val payload = CatalogueJsonParser.parseAndValidateCatalogue(rawCatalogueJson)
                if (payload.catalogueVersion < manifest.catalogueVersion) {
                    throw CatalogueSyncException(
                        SyncErrorType.INVALID_DATA,
                        "Downloaded catalogue version (${payload.catalogueVersion}) is older than manifest (${manifest.catalogueVersion})."
                    )
                }

                _progress.value = _progress.value.copy(
                    stageLabel = "Saving catalogue v${payload.catalogueVersion} to phone...",
                    progressFraction = 0.96f
                )

                val counts = applyValidatedCatalogueInTransaction(payload, manifest.catalogueVersion, checkTime)

                val successMsg = "Catalogue v${payload.catalogueVersion} synced (${counts.manufacturers} brands, ${counts.models} models, ${counts.variants} variants, ${counts.colours} colours)."
                _progress.value = CatalogueSyncProgress(
                    isRunning = false,
                    stageLabel = "Completed",
                    progressFraction = 1f,
                    lastStatusMessage = successMsg,
                    isError = false
                )

                CatalogueSyncOutcome.Updated(
                    appliedVersion = payload.catalogueVersion,
                    manufacturerCount = counts.manufacturers,
                    modelCount = counts.models,
                    variantCount = counts.variants,
                    colourCount = counts.colours
                )
            }
        } catch (e: CatalogueSyncException) {
            val failTime = clockMillis()
            if (effectiveInitial && assetManifestProvider != null && assetCatalogueProvider != null) {
                try {
                    val manifestJson = assetManifestProvider()
                    val catalogueJson = assetCatalogueProvider()
                    val manifest = CatalogueJsonParser.parseAndValidateManifest(manifestJson)
                    val payload = CatalogueJsonParser.parseAndValidateCatalogue(catalogueJson)
                    val counts = applyValidatedCatalogueInTransaction(payload, manifest.catalogueVersion, failTime)
                    val successMsg = "Catalogue v${payload.catalogueVersion} loaded from local asset fallback (${counts.manufacturers} brands)."
                    _progress.value = CatalogueSyncProgress(
                        isRunning = false,
                        stageLabel = "Completed",
                        progressFraction = 1f,
                        lastStatusMessage = successMsg,
                        isError = false
                    )
                    return@withLock CatalogueSyncOutcome.Updated(
                        appliedVersion = payload.catalogueVersion,
                        manufacturerCount = counts.manufacturers,
                        modelCount = counts.models,
                        variantCount = counts.variants,
                        colourCount = counts.colours
                    )
                } catch (assetErr: Exception) {
                    // fall through
                }
            }
            val refreshedSettings = settingsDao.getSettingsOnce() ?: settings
            settingsDao.upsertSettings(
                refreshedSettings.copy(
                    lastCatalogueCheckMillis = failTime,
                    lastCatalogueErrorMessage = e.message,
                    lastCatalogueUpdateStatus = if (hasLocalCatalogue) {
                        "${e.message} Saved local catalogue (v${refreshedSettings.activeCatalogueVersion}) preserved."
                    } else {
                        e.message
                    }
                )
            )
            if (hasLocalCatalogue) {
                dao.insertUpdateLog(
                    CatalogueUpdateLogEntity(
                        timestampMillis = failTime,
                        success = false,
                        summary = "Update failed (${e.errorType.name}): ${e.message}",
                        verifiedCount = localCount
                    )
                )
            }
            _progress.value = CatalogueSyncProgress(
                isRunning = false,
                stageLabel = "",
                progressFraction = null,
                lastStatusMessage = e.message,
                isError = true
            )
            CatalogueSyncOutcome.Failed(
                errorType = e.errorType,
                retryable = e.isTransientRetryable,
                userMessage = e.message
            )
        } catch (e: Exception) {
            val failTime = clockMillis()
            if (effectiveInitial && assetManifestProvider != null && assetCatalogueProvider != null) {
                try {
                    val manifestJson = assetManifestProvider()
                    val catalogueJson = assetCatalogueProvider()
                    val manifest = CatalogueJsonParser.parseAndValidateManifest(manifestJson)
                    val payload = CatalogueJsonParser.parseAndValidateCatalogue(catalogueJson)
                    val counts = applyValidatedCatalogueInTransaction(payload, manifest.catalogueVersion, failTime)
                    val successMsg = "Catalogue v${payload.catalogueVersion} loaded from local asset fallback (${counts.manufacturers} brands)."
                    _progress.value = CatalogueSyncProgress(
                        isRunning = false,
                        stageLabel = "Completed",
                        progressFraction = 1f,
                        lastStatusMessage = successMsg,
                        isError = false
                    )
                    return@withLock CatalogueSyncOutcome.Updated(
                        appliedVersion = payload.catalogueVersion,
                        manufacturerCount = counts.manufacturers,
                        modelCount = counts.models,
                        variantCount = counts.variants,
                        colourCount = counts.colours
                    )
                } catch (assetErr: Exception) {
                    // fall through
                }
            }
            val msg = e.message ?: "Unexpected error while updating catalogue."
            val refreshedSettings = settingsDao.getSettingsOnce() ?: settings
            settingsDao.upsertSettings(
                refreshedSettings.copy(
                    lastCatalogueCheckMillis = failTime,
                    lastCatalogueErrorMessage = msg,
                    lastCatalogueUpdateStatus = msg
                )
            )
            _progress.value = CatalogueSyncProgress(
                isRunning = false,
                stageLabel = "",
                progressFraction = null,
                lastStatusMessage = msg,
                isError = true
            )
            CatalogueSyncOutcome.Failed(
                errorType = SyncErrorType.SERVER_ERROR,
                retryable = true,
                userMessage = msg
            )
        }
    }

    private data class AppliedCounts(
        val manufacturers: Int,
        val models: Int,
        val variants: Int,
        val colours: Int
    )

    private suspend fun applyValidatedCatalogueInTransaction(
        payload: OnlineCataloguePayload,
        manifestVersion: Int,
        syncTimeMillis: Long
    ): AppliedCounts {
        val dao = db.catalogueDao()
        val settingsDao = db.dealerSettingsDao()

        return db.withTransaction {
            val seenMfgStableIds = HashSet<String>()
            val seenModelStableIds = HashSet<String>()
            val seenVariantStableIds = HashSet<String>()
            val seenColourStableIds = HashSet<String>()

            payload.manufacturers.forEach { mfgDto ->
                seenMfgStableIds.add(mfgDto.stableId)
                val existingMfg = dao.findManufacturerByStableId(mfgDto.stableId)
                    ?: dao.findManufacturerByNameIgnoreCase(mfgDto.name)?.takeIf { !it.isCustom }

                val mfgRowId = if (existingMfg != null && existingMfg.isCustom) {
                    // Never overwrite a dealer-created custom manufacturer record
                    existingMfg.id
                } else if (existingMfg != null) {
                    val updated = existingMfg.copy(
                        stableId = mfgDto.stableId,
                        name = mfgDto.name,
                        country = mfgDto.country,
                        hasPetrol = mfgDto.hasPetrol,
                        hasElectric = mfgDto.hasElectric,
                        officialWebsite = mfgDto.officialWebsite,
                        sourceUrl = mfgDto.sourceUrl,
                        logoUrl = mfgDto.logoUrl,
                        localLogoPath = existingMfg.localLogoPath, // Preserve dealer-uploaded local logo
                        logoLicenseInfo = if (existingMfg.localLogoPath.isNotBlank()) existingMfg.logoLicenseInfo else mfgDto.logoLicenseInfo,
                        lastVerifiedDate = mfgDto.lastVerifiedDate,
                        catalogueVersion = payload.catalogueVersion,
                        availabilityStatus = mfgDto.availabilityStatus.name,
                        sortOrder = mfgDto.sortOrder,
                        isCustom = false
                    )
                    dao.updateManufacturer(updated)
                    updated.id
                } else {
                    dao.insertManufacturer(
                        ManufacturerEntity(
                            stableId = mfgDto.stableId,
                            name = mfgDto.name,
                            country = mfgDto.country,
                            hasPetrol = mfgDto.hasPetrol,
                            hasElectric = mfgDto.hasElectric,
                            officialWebsite = mfgDto.officialWebsite,
                            sourceUrl = mfgDto.sourceUrl,
                            logoUrl = mfgDto.logoUrl,
                            logoLicenseInfo = mfgDto.logoLicenseInfo,
                            lastVerifiedDate = mfgDto.lastVerifiedDate,
                            catalogueVersion = payload.catalogueVersion,
                            availabilityStatus = mfgDto.availabilityStatus.name,
                            isCustom = false,
                            sortOrder = mfgDto.sortOrder
                        )
                    )
                }

                mfgDto.models.forEach { mdlDto ->
                    seenModelStableIds.add(mdlDto.stableId)
                    val existingMdl = dao.findModelByStableId(mdlDto.stableId)
                        ?: dao.findModelByNameIgnoreCase(mfgRowId, mdlDto.name)?.takeIf { !it.isCustom }

                    val modelRowId = if (existingMdl != null && existingMdl.isCustom) {
                        existingMdl.id
                    } else if (existingMdl != null) {
                        val updated = existingMdl.copy(
                            stableId = mdlDto.stableId,
                            manufacturerId = mfgRowId,
                            name = mdlDto.name,
                            vehicleType = mdlDto.vehicleCategory,
                            fuelType = mdlDto.fuelType,
                            launchYear = mdlDto.launchYear,
                            officialProductUrl = mdlDto.officialSourceUrl,
                            sourceUrl = mdlDto.officialSourceUrl,
                            imageUrl = mdlDto.imageUrl,
                            localImagePath = existingMdl.localImagePath, // Preserve dealer-uploaded photo
                            imageSource = if (existingMdl.localImagePath.isNotBlank()) existingMdl.imageSource else mdlDto.imageSource,
                            imageLicenseInfo = if (existingMdl.localImagePath.isNotBlank()) existingMdl.imageLicenseInfo else mdlDto.imageLicenseInfo,
                            lastVerifiedDate = mdlDto.lastVerifiedDate,
                            catalogueVersion = payload.catalogueVersion,
                            availabilityStatus = mdlDto.availabilityStatus.name,
                            isCustom = false
                        )
                        dao.updateModel(updated)
                        updated.id
                    } else {
                        dao.insertModel(
                            VehicleModelEntity(
                                stableId = mdlDto.stableId,
                                manufacturerId = mfgRowId,
                                name = mdlDto.name,
                                vehicleType = mdlDto.vehicleCategory,
                                fuelType = mdlDto.fuelType,
                                launchYear = mdlDto.launchYear,
                                officialProductUrl = mdlDto.officialSourceUrl,
                                sourceUrl = mdlDto.officialSourceUrl,
                                imageUrl = mdlDto.imageUrl,
                                imageSource = mdlDto.imageSource,
                                imageLicenseInfo = mdlDto.imageLicenseInfo,
                                lastVerifiedDate = mdlDto.lastVerifiedDate,
                                catalogueVersion = payload.catalogueVersion,
                                availabilityStatus = mdlDto.availabilityStatus.name,
                                isCustom = false
                            )
                        )
                    }

                    mdlDto.variants.forEach { varDto ->
                        seenVariantStableIds.add(varDto.stableId)
                        val existingVar = dao.findVariantByStableId(varDto.stableId)
                            ?: dao.findVariantByNameIgnoreCase(modelRowId, varDto.name)?.takeIf { !it.isCustom }

                        val variantRowId = if (existingVar != null && existingVar.isCustom) {
                            existingVar.id
                        } else if (existingVar != null) {
                            val updated = existingVar.copy(
                                stableId = varDto.stableId,
                                modelId = modelRowId,
                                name = varDto.name,
                                referenceExShowroomInr = varDto.referenceExShowroomInr,
                                specSummary = varDto.specSummary,
                                sourceUrl = varDto.officialSourceUrl,
                                lastVerifiedDate = mdlDto.lastVerifiedDate,
                                catalogueVersion = payload.catalogueVersion,
                                availabilityStatus = varDto.availabilityStatus.name,
                                isCustom = false
                            )
                            dao.updateVariant(updated)
                            updated.id
                        } else {
                            dao.insertVariant(
                                VehicleVariantEntity(
                                    stableId = varDto.stableId,
                                    modelId = modelRowId,
                                    name = varDto.name,
                                    referenceExShowroomInr = varDto.referenceExShowroomInr,
                                    specSummary = varDto.specSummary,
                                    sourceUrl = varDto.officialSourceUrl,
                                    lastVerifiedDate = mdlDto.lastVerifiedDate,
                                    catalogueVersion = payload.catalogueVersion,
                                    availabilityStatus = varDto.availabilityStatus.name,
                                    isCustom = false
                                )
                            )
                        }

                        varDto.colours.forEach { clrDto ->
                            seenColourStableIds.add(clrDto.stableId)
                            val existingClr = dao.findColourByStableId(clrDto.stableId)
                                ?: dao.findColourByNameIgnoreCase(variantRowId, clrDto.name)?.takeIf { !it.isCustom }

                            if (existingClr != null && !existingClr.isCustom) {
                                dao.updateColour(
                                    existingClr.copy(
                                        stableId = clrDto.stableId,
                                        variantId = variantRowId,
                                        name = clrDto.name,
                                        hexCode = clrDto.hexCode,
                                        imageUrl = clrDto.imageUrl,
                                        localImagePath = existingClr.localImagePath, // Preserve dealer photo
                                        imageSource = if (existingClr.localImagePath.isNotBlank()) existingClr.imageSource else clrDto.imageSource,
                                        imageLicenseInfo = if (existingClr.localImagePath.isNotBlank()) existingClr.imageLicenseInfo else clrDto.imageLicenseInfo,
                                        lastVerifiedDate = mdlDto.lastVerifiedDate,
                                        catalogueVersion = payload.catalogueVersion,
                                        availabilityStatus = clrDto.availabilityStatus.name,
                                        isCustom = false
                                    )
                                )
                            } else if (existingClr == null) {
                                dao.insertColour(
                                    VehicleColourEntity(
                                        stableId = clrDto.stableId,
                                        variantId = variantRowId,
                                        name = clrDto.name,
                                        hexCode = clrDto.hexCode,
                                        imageUrl = clrDto.imageUrl,
                                        imageSource = clrDto.imageSource,
                                        imageLicenseInfo = clrDto.imageLicenseInfo,
                                        lastVerifiedDate = mdlDto.lastVerifiedDate,
                                        catalogueVersion = payload.catalogueVersion,
                                        availabilityStatus = clrDto.availabilityStatus.name,
                                        isCustom = false
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Safely prune stale online-only entries absent from newer feed without ever touching custom entries
            dao.getAllColoursOnce()
                .filter { !it.isCustom && it.stableId !in seenColourStableIds }
                .forEach { dao.deleteOnlineColourById(it.id) }

            dao.getAllVariantsOnce()
                .filter { !it.isCustom && it.stableId !in seenVariantStableIds }
                .forEach { v ->
                    if (dao.countCustomColoursUnderVariant(v.id) == 0) {
                        dao.deleteOnlineVariantById(v.id)
                    } else {
                        dao.updateVariant(v.copy(availabilityStatus = AvailabilityStatus.DISCONTINUED.name))
                    }
                }

            dao.getAllModelsOnce()
                .filter { !it.isCustom && it.stableId !in seenModelStableIds }
                .forEach { m ->
                    if (dao.countCustomVariantsUnderModel(m.id) == 0) {
                        dao.deleteOnlineModelById(m.id)
                    } else {
                        dao.updateModel(m.copy(availabilityStatus = AvailabilityStatus.DISCONTINUED.name))
                    }
                }

            dao.getAllManufacturersOnce()
                .filter { !it.isCustom && it.stableId !in seenMfgStableIds }
                .forEach { mfg ->
                    if (dao.countCustomModelsUnderManufacturer(mfg.id) == 0) {
                        dao.deleteOnlineManufacturerById(mfg.id)
                    } else {
                        dao.updateManufacturer(mfg.copy(availabilityStatus = AvailabilityStatus.DISCONTINUED.name))
                    }
                }

            val finalMfgCount = dao.getManufacturerCount()
            val finalModelCount = dao.getModelCount()
            val finalVariantCount = dao.getVariantCount()
            val finalColourCount = dao.getColourCount()

            val currentSettings = settingsDao.getSettingsOnce() ?: DealerSettingsEntity()
            settingsDao.upsertSettings(
                currentSettings.copy(
                    activeCatalogueVersion = payload.catalogueVersion,
                    initialCatalogueDownloaded = true,
                    lastCatalogueCheckMillis = syncTimeMillis,
                    lastSuccessfulUpdateMillis = syncTimeMillis,
                    lastCatalogueUpdateMillis = syncTimeMillis,
                    latestRemoteCatalogueVersion = manifestVersion,
                    lastCatalogueErrorMessage = "",
                    activeFeedUrl = manifestUrl,
                    lastCatalogueUpdateStatus = "Synced Catalogue v${payload.catalogueVersion} ($finalMfgCount brands, $finalModelCount models)"
                )
            )

            dao.insertUpdateLog(
                CatalogueUpdateLogEntity(
                    timestampMillis = syncTimeMillis,
                    success = true,
                    summary = "Synced online catalogue v${payload.catalogueVersion} ($finalMfgCount brands, $finalModelCount models)",
                    verifiedCount = finalMfgCount
                )
            )

            AppliedCounts(
                manufacturers = finalMfgCount,
                models = finalModelCount,
                variants = finalVariantCount,
                colours = finalColourCount
            )
        }
    }

    companion object {
        const val MSG_ALREADY_UP_TO_DATE = "Your vehicle catalogue is already up to date."
        const val MSG_OFFLINE_SAVED_AVAILABLE =
            "Internet connection unavailable. Your saved catalogue is available on this phone. Please try again later."
        const val MSG_OFFLINE_INITIAL_SETUP =
            "Internet connection unavailable. Please connect to the internet to download the initial vehicle catalogue."
    }
}
