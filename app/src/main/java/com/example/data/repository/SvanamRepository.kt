package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AvailabilityStatus
import com.example.data.local.entity.CatalogueUpdateLogEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.DealerSettingsEntity
import com.example.data.local.entity.FollowUpEntity
import com.example.data.local.entity.FollowUpStatus
import com.example.data.local.entity.ManufacturerEntity
import com.example.data.local.entity.QuotationEntity
import com.example.data.local.entity.QuotationStatus
import com.example.data.local.entity.VehicleColourEntity
import com.example.data.local.entity.VehicleModelEntity
import com.example.data.local.entity.VehicleVariantEntity
import com.example.util.CatalogueUpdateManager
import com.example.util.QuotationPdfGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class SvanamRepository(private val db: AppDatabase) {

    private val catalogueDao = db.catalogueDao()
    private val customerDao = db.customerDao()
    private val quotationDao = db.quotationDao()
    private val followUpDao = db.followUpDao()
    private val settingsDao = db.dealerSettingsDao()

    val syncPort: CatalogueSyncPort get() = CatalogueUpdateManager.syncPort

    // Observations
    fun observeManufacturers(): Flow<List<ManufacturerEntity>> = catalogueDao.observeManufacturers()
    fun observeModels(manufacturerId: Long): Flow<List<VehicleModelEntity>> = catalogueDao.observeModelsForManufacturer(manufacturerId)
    fun observeVariants(modelId: Long): Flow<List<VehicleVariantEntity>> = catalogueDao.observeVariantsForModel(modelId)
    fun observeColours(variantId: Long): Flow<List<VehicleColourEntity>> = catalogueDao.observeColoursForVariant(variantId)
    fun observeUpdateLogs(): Flow<List<CatalogueUpdateLogEntity>> = catalogueDao.observeUpdateLogs()

    fun observeActiveCustomers(): Flow<List<CustomerEntity>> = customerDao.observeActiveCustomers()
    fun observeAllQuotations(): Flow<List<QuotationEntity>> = quotationDao.observeAllQuotations()
    fun observeRecentQuotations(limit: Int = 6): Flow<List<QuotationEntity>> = quotationDao.observeRecentQuotations(limit)
    fun observeQuotationById(id: Long): Flow<QuotationEntity?> = quotationDao.observeQuotationById(id)
    fun observeQuotationsForCustomer(customerId: Long): Flow<List<QuotationEntity>> = quotationDao.observeQuotationsForCustomer(customerId)
    fun observeTotalQuotationCount(): Flow<Int> = quotationDao.observeTotalCount()
    fun observeMonthQuotationCount(): Flow<Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return quotationDao.observeMonthCount(cal.timeInMillis)
    }

    fun observeAllFollowUps(): Flow<List<FollowUpEntity>> = followUpDao.observeAllFollowUps()
    fun observePendingFollowUps(): Flow<List<FollowUpEntity>> = followUpDao.observePendingFollowUps()
    fun observePendingFollowUpCount(): Flow<Int> = followUpDao.observePendingCount()

    fun observeSettings(): Flow<DealerSettingsEntity> =
        settingsDao.observeSettings().map { it ?: DealerSettingsEntity() }

    suspend fun getSettingsOnce(): DealerSettingsEntity =
        settingsDao.getSettingsOnce() ?: DealerSettingsEntity().also { settingsDao.upsertSettings(it) }

    suspend fun saveSettings(settings: DealerSettingsEntity) {
        settingsDao.upsertSettings(settings)
    }

    suspend fun getLocalCatalogueStatus(): CatalogueStatusSnapshot =
        CatalogueUpdateManager.getLocalCatalogueStatus(db)

    suspend fun generateUniqueQuotationNumber(): String {
        val ym = SimpleDateFormat("yyyyMM", Locale.US).format(Date())
        repeat(10) {
            val suffix = UUID.randomUUID().toString().substring(0, 4).uppercase(Locale.US)
            val candidate = "SVM-$ym-$suffix"
            if (quotationDao.getByQuotationNumber(candidate) == null) {
                return candidate
            }
        }
        return "SVM-$ym-${System.currentTimeMillis() % 100000}"
    }

    suspend fun saveQuotationAndGeneratePdf(
        context: Context,
        draftQuotation: QuotationEntity,
        scheduleFollowUpDays: Int?
    ): Result<QuotationEntity> {
        return try {
            val settings = getSettingsOnce()
            val savedQuotation = db.withTransaction {
                val mobileNorm = draftQuotation.snapshotCustomerMobile.trim()
                val existingCustomer = if (mobileNorm.isNotBlank()) {
                    customerDao.findActiveByMobile(mobileNorm)
                } else null

                val customerId = if (existingCustomer != null) {
                    customerDao.updateCustomer(
                        existingCustomer.copy(
                            name = draftQuotation.snapshotCustomerName.trim(),
                            address = draftQuotation.snapshotCustomerAddress.trim().ifBlank { existingCustomer.address },
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    existingCustomer.id
                } else {
                    customerDao.insertCustomer(
                        CustomerEntity(
                            name = draftQuotation.snapshotCustomerName.trim(),
                            mobile = mobileNorm,
                            address = draftQuotation.snapshotCustomerAddress.trim()
                        )
                    )
                }

                val now = System.currentTimeMillis()
                val finalNumber = if (draftQuotation.id == 0L) {
                    val existing = quotationDao.getByQuotationNumber(draftQuotation.quotationNumber)
                    if (existing != null) generateUniqueQuotationNumber() else draftQuotation.quotationNumber
                } else {
                    draftQuotation.quotationNumber
                }

                val entityToSave = draftQuotation.copy(
                    quotationNumber = finalNumber,
                    customerId = customerId,
                    updatedAt = now,
                    createdAt = if (draftQuotation.id == 0L) now else draftQuotation.createdAt
                )

                val qId = if (entityToSave.id == 0L) {
                    quotationDao.insertQuotation(entityToSave)
                } else {
                    quotationDao.updateQuotation(entityToSave)
                    entityToSave.id
                }

                val withId = entityToSave.copy(id = qId)

                if (scheduleFollowUpDays != null && scheduleFollowUpDays > 0) {
                    val existingFollowUp = followUpDao.getByQuotationId(qId)
                    val dueMillis = entityToSave.quotationDateMillis + scheduleFollowUpDays * 86_400_000L
                    val vehicleSummary = "${withId.snapshotManufacturer} ${withId.snapshotModel} (${withId.snapshotVariant})"
                    if (existingFollowUp == null) {
                        followUpDao.insertFollowUp(
                            FollowUpEntity(
                                quotationId = qId,
                                customerName = withId.snapshotCustomerName,
                                customerMobile = withId.snapshotCustomerMobile,
                                vehicleSummary = vehicleSummary,
                                quotationAmount = withId.totalOnRoadPrice,
                                scheduledDateMillis = dueMillis,
                                status = FollowUpStatus.PENDING.name
                            )
                        )
                    } else if (existingFollowUp.status == FollowUpStatus.PENDING.name) {
                        followUpDao.updateFollowUp(
                            existingFollowUp.copy(
                                customerName = withId.snapshotCustomerName,
                                customerMobile = withId.snapshotCustomerMobile,
                                vehicleSummary = vehicleSummary,
                                quotationAmount = withId.totalOnRoadPrice,
                                scheduledDateMillis = dueMillis
                            )
                        )
                    }
                }
                withId
            }

            val pdfResult = QuotationPdfGenerator.generateQuotationPdf(context, savedQuotation, settings)
            val finalEntity = if (pdfResult.isSuccess) {
                val pdfPath = pdfResult.getOrThrow().absolutePath
                savedQuotation.copy(pdfFilePath = pdfPath).also {
                    quotationDao.updateQuotation(it)
                }
            } else {
                savedQuotation
            }

            if (pdfResult.isFailure) {
                return Result.failure(pdfResult.exceptionOrNull() ?: IllegalStateException("PDF generation failed"))
            }
            Result.success(finalEntity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun regeneratePdf(context: Context, quotation: QuotationEntity): Result<File> {
        val settings = getSettingsOnce()
        val result = QuotationPdfGenerator.generateQuotationPdf(context, quotation, settings)
        result.getOrNull()?.let { file ->
            quotationDao.updateQuotation(quotation.copy(pdfFilePath = file.absolutePath, updatedAt = System.currentTimeMillis()))
        }
        return result
    }

    suspend fun getQuotationById(id: Long): QuotationEntity? = quotationDao.getQuotationById(id)

    suspend fun updateFollowUpStatus(
        followUp: FollowUpEntity,
        newStatus: FollowUpStatus,
        rescheduleDaysFromNow: Int? = null,
        notes: String = followUp.notes
    ) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            if (rescheduleDaysFromNow != null && rescheduleDaysFromNow > 0) {
                followUpDao.updateFollowUp(
                    followUp.copy(
                        status = FollowUpStatus.PENDING.name,
                        scheduledDateMillis = now + rescheduleDaysFromNow * 86_400_000L,
                        completedAt = null,
                        notes = notes
                    )
                )
            } else {
                followUpDao.updateFollowUp(
                    followUp.copy(
                        status = newStatus.name,
                        completedAt = if (newStatus == FollowUpStatus.PENDING) null else now,
                        notes = notes
                    )
                )
                val qStatus = when (newStatus) {
                    FollowUpStatus.PENDING -> QuotationStatus.SENT
                    FollowUpStatus.INTERESTED -> QuotationStatus.INTERESTED
                    FollowUpStatus.PURCHASED -> QuotationStatus.PURCHASED
                    FollowUpStatus.PURCHASED_ELSEWHERE -> QuotationStatus.PURCHASED_ELSEWHERE
                    FollowUpStatus.CANCELLED -> QuotationStatus.CANCELLED
                }
                quotationDao.updateStatus(followUp.quotationId, qStatus.name, now)
            }
        }
    }

    suspend fun closeRecordAndRemovePersonalData(
        followUp: FollowUpEntity,
        finalStatus: FollowUpStatus,
        keepAnonymizedQuotationHistory: Boolean
    ) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val quotation = quotationDao.getQuotationById(followUp.quotationId)
            quotation?.customerId?.let { cId ->
                customerDao.clearPersonalData(cId, now)
            }
            if (keepAnonymizedQuotationHistory) {
                quotationDao.updateStatus(followUp.quotationId, finalStatus.name, now)
                quotationDao.anonymizeQuotationPersonalData(followUp.quotationId, now)
                followUpDao.anonymizeFollowUpForQuotation(followUp.quotationId)
                followUpDao.updateFollowUp(
                    followUp.copy(
                        customerName = "Closed Customer",
                        customerMobile = "",
                        status = finalStatus.name,
                        completedAt = now
                    )
                )
            } else {
                followUpDao.deleteById(followUp.id)
                quotationDao.deleteQuotationById(followUp.quotationId)
            }
        }
    }

    suspend fun scheduleFollowUpForQuotation(quotation: QuotationEntity, daysFromNow: Int) {
        val existing = followUpDao.getByQuotationId(quotation.id)
        val dueMillis = System.currentTimeMillis() + daysFromNow * 86_400_000L
        val summary = "${quotation.snapshotManufacturer} ${quotation.snapshotModel} (${quotation.snapshotVariant})"
        if (existing != null) {
            followUpDao.updateFollowUp(
                existing.copy(
                    scheduledDateMillis = dueMillis,
                    status = FollowUpStatus.PENDING.name,
                    completedAt = null
                )
            )
        } else {
            followUpDao.insertFollowUp(
                FollowUpEntity(
                    quotationId = quotation.id,
                    customerName = quotation.snapshotCustomerName,
                    customerMobile = quotation.snapshotCustomerMobile,
                    vehicleSummary = summary,
                    quotationAmount = quotation.totalOnRoadPrice,
                    scheduledDateMillis = dueMillis,
                    status = FollowUpStatus.PENDING.name
                )
            )
        }
    }

    suspend fun deleteQuotation(quotationId: Long) {
        quotationDao.deleteQuotationById(quotationId)
    }

    private fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // Duplicate-safe Manual Catalogue Additions with Stable IDs
    suspend fun addCustomManufacturer(
        name: String,
        hasPetrol: Boolean,
        hasElectric: Boolean,
        officialWebsite: String,
        localLogoPath: String = ""
    ): Result<ManufacturerEntity> {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Manufacturer name is required."))
        val existing = catalogueDao.findManufacturerByNameIgnoreCase(cleanName)
        if (existing != null) {
            return Result.failure(IllegalStateException("'${existing.name}' already exists in the catalogue."))
        }
        val slug = AppDatabase.slugify(cleanName)
        val stableId = "mfg_custom_${slug}_${UUID.randomUUID().toString().take(6)}"
        val entity = ManufacturerEntity(
            stableId = stableId,
            name = cleanName,
            hasPetrol = hasPetrol,
            hasElectric = hasElectric,
            officialWebsite = officialWebsite.trim(),
            sourceUrl = officialWebsite.trim(),
            localLogoPath = localLogoPath,
            logoLicenseInfo = if (localLogoPath.isNotBlank()) "Dealer-Provided Logo" else "Monogram",
            lastVerifiedDate = todayIso(),
            catalogueVersion = 1,
            availabilityStatus = AvailabilityStatus.AVAILABLE.name,
            isCustom = true,
            sortOrder = 200
        )
        val id = catalogueDao.insertManufacturer(entity)
        return Result.success(entity.copy(id = id))
    }

    suspend fun addCustomModel(
        manufacturerId: Long,
        name: String,
        vehicleType: String,
        fuelType: String,
        localImagePath: String = ""
    ): Result<VehicleModelEntity> {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Model name is required."))
        val existing = catalogueDao.findModelByNameIgnoreCase(manufacturerId, cleanName)
        if (existing != null) {
            return Result.failure(IllegalStateException("'${existing.name}' already exists under this manufacturer."))
        }
        val slug = AppDatabase.slugify(cleanName)
        val stableId = "mdl_custom_${manufacturerId}_${slug}_${UUID.randomUUID().toString().take(6)}"
        val entity = VehicleModelEntity(
            stableId = stableId,
            manufacturerId = manufacturerId,
            name = cleanName,
            vehicleType = vehicleType,
            fuelType = fuelType,
            localImagePath = localImagePath,
            imageSource = if (localImagePath.isNotBlank()) "Dealer-Provided Photograph" else "Dealer Custom Entry",
            imageLicenseInfo = "Dealer Supplied",
            lastVerifiedDate = todayIso(),
            catalogueVersion = 1,
            availabilityStatus = AvailabilityStatus.AVAILABLE.name,
            isCustom = true
        )
        val id = catalogueDao.insertModel(entity)
        return Result.success(entity.copy(id = id))
    }

    suspend fun addCustomVariant(
        modelId: Long,
        name: String,
        referenceExShowroomInr: Double,
        specSummary: String
    ): Result<VehicleVariantEntity> {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Variant name is required."))
        val existing = catalogueDao.findVariantByNameIgnoreCase(modelId, cleanName)
        if (existing != null) {
            return Result.failure(IllegalStateException("'${existing.name}' already exists for this model."))
        }
        val slug = AppDatabase.slugify(cleanName)
        val stableId = "var_custom_${modelId}_${slug}_${UUID.randomUUID().toString().take(6)}"
        val entity = VehicleVariantEntity(
            stableId = stableId,
            modelId = modelId,
            name = cleanName,
            referenceExShowroomInr = referenceExShowroomInr,
            specSummary = specSummary.trim(),
            lastVerifiedDate = todayIso(),
            catalogueVersion = 1,
            availabilityStatus = AvailabilityStatus.AVAILABLE.name,
            isCustom = true
        )
        val id = catalogueDao.insertVariant(entity)
        return Result.success(entity.copy(id = id))
    }

    suspend fun addCustomColour(
        variantId: Long,
        name: String,
        hexCode: String,
        localImagePath: String = ""
    ): Result<VehicleColourEntity> {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Colour name is required."))
        val existing = catalogueDao.findColourByNameIgnoreCase(variantId, cleanName)
        if (existing != null) {
            return Result.failure(IllegalStateException("'${existing.name}' already exists for this variant."))
        }
        val slug = AppDatabase.slugify(cleanName)
        val stableId = "clr_custom_${variantId}_${slug}_${UUID.randomUUID().toString().take(6)}"
        val entity = VehicleColourEntity(
            stableId = stableId,
            variantId = variantId,
            name = cleanName,
            hexCode = hexCode.ifBlank { "#1F2937" },
            localImagePath = localImagePath,
            imageSource = if (localImagePath.isNotBlank()) "Dealer-Provided Photograph" else "Dealer Custom Entry",
            lastVerifiedDate = todayIso(),
            catalogueVersion = 1,
            availabilityStatus = AvailabilityStatus.AVAILABLE.name,
            isCustom = true
        )
        val id = catalogueDao.insertColour(entity)
        return Result.success(entity.copy(id = id))
    }

    suspend fun updateManufacturerLocalLogo(manufacturer: ManufacturerEntity, localPath: String) {
        catalogueDao.updateManufacturer(
            manufacturer.copy(
                localLogoPath = localPath,
                logoLicenseInfo = if (localPath.isNotBlank()) "Dealer-Provided Logo" else "Monogram"
            )
        )
    }

    suspend fun updateModelLocalPhoto(model: VehicleModelEntity, localPath: String) {
        catalogueDao.updateModel(
            model.copy(
                localImagePath = localPath,
                imageSource = if (localPath.isNotBlank()) "Dealer-Provided Photograph" else model.imageSource
            )
        )
    }

    suspend fun updateColourLocalPhoto(colour: VehicleColourEntity, localPath: String) {
        catalogueDao.updateColour(colour.copy(localImagePath = localPath))
    }

    suspend fun updateModelAvailability(model: VehicleModelEntity, status: AvailabilityStatus) {
        catalogueDao.updateModel(
            model.copy(
                availabilityStatus = status.name,
                lastVerifiedDate = todayIso()
            )
        )
    }
}
