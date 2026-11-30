package com.example.util

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.DealerSettingsEntity
import com.example.data.local.entity.FollowUpEntity
import com.example.data.local.entity.ManufacturerEntity
import com.example.data.local.entity.QuotationEntity
import com.example.data.local.entity.VehicleColourEntity
import com.example.data.local.entity.VehicleModelEntity
import com.example.data.local.entity.VehicleVariantEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class RestoreMode {
    MERGE_KEEP_EXISTING,
    REPLACE_ALL
}

data class BackupSummary(
    val customersCount: Int,
    val quotationsCount: Int,
    val followUpsCount: Int,
    val customCatalogueCount: Int,
    val mediaFilesCount: Int
)

object BackupRestoreManager {

    private const val BACKUP_JSON_ENTRY = "svanam_backup.json"
    private const val MEDIA_DIR_PREFIX = "media/"

    suspend fun exportBackupToUri(
        context: Context,
        db: AppDatabase,
        destUri: Uri
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        try {
            val customers = db.customerDao().getAllCustomersOnce()
            val quotations = db.quotationDao().getAllQuotationsOnce()
            val followUps = db.followUpDao().getAllFollowUpsOnce()
            val settings = db.dealerSettingsDao().getSettingsOnce() ?: DealerSettingsEntity()

            val customManufacturers = db.catalogueDao().getAllManufacturersOnce().filter { it.isCustom }
            val customModels = db.catalogueDao().getAllModelsOnce().filter { it.isCustom }
            val customVariants = db.catalogueDao().getAllVariantsOnce().filter { it.isCustom }
            val customColours = db.catalogueDao().getAllColoursOnce().filter { it.isCustom }

            val root = JSONObject().apply {
                put("backupVersion", 1)
                put("exportedAt", System.currentTimeMillis())
                put("app", "SVANAM Motors")
                put("dealerSettings", settingsToJson(settings))
                put("customers", JSONArray().apply { customers.forEach { put(customerToJson(it)) } })
                put("quotations", JSONArray().apply { quotations.forEach { put(quotationToJson(it)) } })
                put("followUps", JSONArray().apply { followUps.forEach { put(followUpToJson(it)) } })
                put("customManufacturers", JSONArray().apply { customManufacturers.forEach { put(manufacturerToJson(it)) } })
                put("customModels", JSONArray().apply { customModels.forEach { put(modelToJson(it)) } })
                put("customVariants", JSONArray().apply { customVariants.forEach { put(variantToJson(it)) } })
                put("customColours", JSONArray().apply { customColours.forEach { put(colourToJson(it)) } })
            }

            val mediaFiles = LocalMediaStorage.listAllInternalMediaFiles(context)

            context.contentResolver.openOutputStream(destUri)?.use { os ->
                ZipOutputStream(os).use { zos ->
                    zos.putNextEntry(ZipEntry(BACKUP_JSON_ENTRY))
                    zos.write(root.toString(2).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    for (file in mediaFiles) {
                        zos.putNextEntry(ZipEntry("$MEDIA_DIR_PREFIX${file.name}"))
                        FileInputStream(file).use { fis -> fis.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open backup destination."))

            Result.success(
                BackupSummary(
                    customersCount = customers.size,
                    quotationsCount = quotations.size,
                    followUpsCount = followUps.size,
                    customCatalogueCount = customManufacturers.size + customModels.size + customVariants.size + customColours.size,
                    mediaFilesCount = mediaFiles.size
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreBackupFromUri(
        context: Context,
        db: AppDatabase,
        sourceUri: Uri,
        mode: RestoreMode
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        try {
            var jsonContent: String? = null
            var restoredMediaCount = 0
            val photosDir = File(context.filesDir, "photos").apply { mkdirs() }
            val restoredPathsByFileName = mutableMapOf<String, String>()

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            if (entry.name == BACKUP_JSON_ENTRY) {
                                jsonContent = zis.readBytes().toString(Charsets.UTF_8)
                            } else if (entry.name.startsWith(MEDIA_DIR_PREFIX)) {
                                val fileName = File(entry.name).name
                                if (fileName.isNotBlank()) {
                                    val dest = File(photosDir, fileName)
                                    FileOutputStream(dest).use { fos -> zis.copyTo(fos) }
                                    restoredPathsByFileName[fileName] = dest.absolutePath
                                    restoredMediaCount++
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected backup file."))

            val rawJson = jsonContent
                ?: return@withContext Result.failure(IllegalArgumentException("Invalid backup file: missing $BACKUP_JSON_ENTRY."))

            val root = JSONObject(rawJson)
            if (root.optString("app") != "SVANAM Motors") {
                return@withContext Result.failure(IllegalArgumentException("Selected file is not a SVANAM Motors backup."))
            }

            fun remapPath(originalPath: String): String {
                if (originalPath.isBlank()) return ""
                val fileName = File(originalPath).name
                return restoredPathsByFileName[fileName] ?: if (File(originalPath).exists()) originalPath else ""
            }

            val settingsObj = root.optJSONObject("dealerSettings")
            val customersArr = root.optJSONArray("customers") ?: JSONArray()
            val quotationsArr = root.optJSONArray("quotations") ?: JSONArray()
            val followUpsArr = root.optJSONArray("followUps") ?: JSONArray()

            var restoredCustomers = 0
            var restoredQuotations = 0
            var restoredFollowUps = 0

            db.withTransaction {
                if (mode == RestoreMode.REPLACE_ALL) {
                    db.followUpDao().deleteAll()
                    db.quotationDao().deleteAll()
                    db.customerDao().deleteAll()
                }

                if (settingsObj != null) {
                    val existing = db.dealerSettingsDao().getSettingsOnce()
                    if (mode == RestoreMode.REPLACE_ALL || existing == null || existing.showroomName == "SVANAM Motors") {
                        val parsed = jsonToSettings(settingsObj).let {
                            it.copy(logoPath = remapPath(it.logoPath))
                        }
                        db.dealerSettingsDao().upsertSettings(parsed)
                    }
                }

                val customerIdMap = mutableMapOf<Long, Long>()
                for (i in 0 until customersArr.length()) {
                    val c = jsonToCustomer(customersArr.getJSONObject(i))
                    if (mode == RestoreMode.REPLACE_ALL) {
                        val newId = db.customerDao().insertCustomer(c.copy(id = 0))
                        customerIdMap[c.id] = newId
                        restoredCustomers++
                    } else {
                        val existing = if (c.mobile.isNotBlank()) db.customerDao().findActiveByMobile(c.mobile) else null
                        if (existing == null) {
                            val newId = db.customerDao().insertCustomer(c.copy(id = 0))
                            customerIdMap[c.id] = newId
                            restoredCustomers++
                        } else {
                            customerIdMap[c.id] = existing.id
                        }
                    }
                }

                val quotationIdMap = mutableMapOf<Long, Long>()
                for (i in 0 until quotationsArr.length()) {
                    val q = jsonToQuotation(quotationsArr.getJSONObject(i))
                    val existingQ = db.quotationDao().getByQuotationNumber(q.quotationNumber)
                    if (existingQ == null || mode == RestoreMode.REPLACE_ALL) {
                        val mappedCustomerId = q.customerId?.let { customerIdMap[it] }
                        val restoredQ = q.copy(
                            id = 0,
                            customerId = mappedCustomerId,
                            snapshotVehicleImagePath = remapPath(q.snapshotVehicleImagePath),
                            buyerPhotoPath = remapPath(q.buyerPhotoPath),
                            pdfFilePath = "" // Regenerated cleanly on demand
                        )
                        val newId = db.quotationDao().upsertQuotation(restoredQ)
                        quotationIdMap[q.id] = newId
                        restoredQuotations++
                    } else {
                        quotationIdMap[q.id] = existingQ.id
                    }
                }

                for (i in 0 until followUpsArr.length()) {
                    val f = jsonToFollowUp(followUpsArr.getJSONObject(i))
                    val mappedQId = quotationIdMap[f.quotationId] ?: continue
                    val existingF = db.followUpDao().getByQuotationId(mappedQId)
                    if (existingF == null || mode == RestoreMode.REPLACE_ALL) {
                        db.followUpDao().insertFollowUp(f.copy(id = 0, quotationId = mappedQId))
                        restoredFollowUps++
                    }
                }
            }

            Result.success(
                BackupSummary(
                    customersCount = restoredCustomers,
                    quotationsCount = restoredQuotations,
                    followUpsCount = restoredFollowUps,
                    customCatalogueCount = 0,
                    mediaFilesCount = restoredMediaCount
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun settingsToJson(s: DealerSettingsEntity) = JSONObject().apply {
        put("showroomName", s.showroomName)
        put("logoPath", s.logoPath)
        put("address", s.address)
        put("mobile", s.mobile)
        put("email", s.email)
        put("defaultTerms", s.defaultTerms)
        put("defaultValidityDays", s.defaultValidityDays)
        put("defaultLayout", s.defaultLayout)
        put("defaultShowFinance", s.defaultShowFinance)
        put("defaultFollowUpDays", s.defaultFollowUpDays)
    }

    private fun jsonToSettings(o: JSONObject) = DealerSettingsEntity(
        id = 1,
        showroomName = o.optString("showroomName", "SVANAM Motors"),
        logoPath = o.optString("logoPath", ""),
        address = o.optString("address", ""),
        mobile = o.optString("mobile", ""),
        email = o.optString("email", ""),
        defaultTerms = o.optString("defaultTerms", DealerSettingsEntity().defaultTerms),
        defaultValidityDays = o.optInt("defaultValidityDays", 7),
        defaultLayout = o.optString("defaultLayout", "CLASSIC"),
        defaultShowFinance = o.optBoolean("defaultShowFinance", false),
        defaultFollowUpDays = o.optInt("defaultFollowUpDays", 3)
    )

    private fun customerToJson(c: CustomerEntity) = JSONObject().apply {
        put("id", c.id)
        put("name", c.name)
        put("mobile", c.mobile)
        put("address", c.address)
        put("isPersonalDataCleared", c.isPersonalDataCleared)
        put("createdAt", c.createdAt)
        put("updatedAt", c.updatedAt)
    }

    private fun jsonToCustomer(o: JSONObject) = CustomerEntity(
        id = o.optLong("id", 0),
        name = o.optString("name", ""),
        mobile = o.optString("mobile", ""),
        address = o.optString("address", ""),
        isPersonalDataCleared = o.optBoolean("isPersonalDataCleared", false),
        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
    )

    private fun quotationToJson(q: QuotationEntity) = JSONObject().apply {
        put("id", q.id)
        put("quotationNumber", q.quotationNumber)
        put("customerId", q.customerId ?: JSONObject.NULL)
        put("snapshotCustomerName", q.snapshotCustomerName)
        put("snapshotCustomerMobile", q.snapshotCustomerMobile)
        put("snapshotCustomerAddress", q.snapshotCustomerAddress)
        put("salespersonName", q.salespersonName)
        put("quotationDateMillis", q.quotationDateMillis)
        put("validityDateMillis", q.validityDateMillis ?: JSONObject.NULL)
        put("snapshotManufacturer", q.snapshotManufacturer)
        put("snapshotModel", q.snapshotModel)
        put("snapshotVariant", q.snapshotVariant)
        put("snapshotColour", q.snapshotColour)
        put("snapshotColourHex", q.snapshotColourHex)
        put("snapshotVehicleType", q.snapshotVehicleType)
        put("snapshotFuelType", q.snapshotFuelType)
        put("snapshotSpecSummary", q.snapshotSpecSummary)
        put("snapshotVehicleImagePath", q.snapshotVehicleImagePath)
        put("snapshotVehicleImageUrl", q.snapshotVehicleImageUrl)
        put("photoOption", q.photoOption)
        put("buyerPhotoPath", q.buyerPhotoPath)
        put("buyerPhotoPermissionGranted", q.buyerPhotoPermissionGranted)
        put("buyerPhotoPermissionTimestamp", q.buyerPhotoPermissionTimestamp ?: JSONObject.NULL)
        put("exShowroomPrice", q.exShowroomPrice)
        put("includeRto", q.includeRto)
        put("rtoCharges", q.rtoCharges)
        put("includeInsurance", q.includeInsurance)
        put("insuranceCharges", q.insuranceCharges)
        put("includeAccessories", q.includeAccessories)
        put("accessoriesCharges", q.accessoriesCharges)
        put("includeExtendedWarranty", q.includeExtendedWarranty)
        put("extendedWarrantyCharges", q.extendedWarrantyCharges)
        put("includeOtherCharges", q.includeOtherCharges)
        put("otherChargesLabel", q.otherChargesLabel)
        put("otherCharges", q.otherCharges)
        put("includeAdditionalCharges", q.includeAdditionalCharges)
        put("additionalChargesLabel", q.additionalChargesLabel)
        put("additionalCharges", q.additionalCharges)
        put("discountAmount", q.discountAmount)
        put("totalOnRoadPrice", q.totalOnRoadPrice)
        put("isProvisionalEstimate", q.isProvisionalEstimate)
        put("includeFinance", q.includeFinance)
        put("downPayment", q.downPayment)
        put("loanAmount", q.loanAmount)
        put("interestRateAnnual", q.interestRateAnnual)
        put("tenureMonths", q.tenureMonths)
        put("processingFee", q.processingFee)
        put("calculatedMonthlyEmi", q.calculatedMonthlyEmi)
        put("termsText", q.termsText)
        put("layoutStyle", q.layoutStyle)
        put("notes", q.notes)
        put("status", q.status)
        put("createdAt", q.createdAt)
        put("updatedAt", q.updatedAt)
    }

    private fun jsonToQuotation(o: JSONObject) = QuotationEntity(
        id = o.optLong("id", 0),
        quotationNumber = o.optString("quotationNumber"),
        customerId = if (o.isNull("customerId")) null else o.optLong("customerId"),
        snapshotCustomerName = o.optString("snapshotCustomerName"),
        snapshotCustomerMobile = o.optString("snapshotCustomerMobile"),
        snapshotCustomerAddress = o.optString("snapshotCustomerAddress", ""),
        salespersonName = o.optString("salespersonName", ""),
        quotationDateMillis = o.optLong("quotationDateMillis", System.currentTimeMillis()),
        validityDateMillis = if (o.isNull("validityDateMillis")) null else o.optLong("validityDateMillis"),
        snapshotManufacturer = o.optString("snapshotManufacturer"),
        snapshotModel = o.optString("snapshotModel"),
        snapshotVariant = o.optString("snapshotVariant"),
        snapshotColour = o.optString("snapshotColour"),
        snapshotColourHex = o.optString("snapshotColourHex", "#1F2937"),
        snapshotVehicleType = o.optString("snapshotVehicleType"),
        snapshotFuelType = o.optString("snapshotFuelType"),
        snapshotSpecSummary = o.optString("snapshotSpecSummary", ""),
        snapshotVehicleImagePath = o.optString("snapshotVehicleImagePath", ""),
        snapshotVehicleImageUrl = o.optString("snapshotVehicleImageUrl", ""),
        photoOption = o.optString("photoOption", "NONE"),
        buyerPhotoPath = o.optString("buyerPhotoPath", ""),
        buyerPhotoPermissionGranted = o.optBoolean("buyerPhotoPermissionGranted", false),
        buyerPhotoPermissionTimestamp = if (o.isNull("buyerPhotoPermissionTimestamp")) null else o.optLong("buyerPhotoPermissionTimestamp"),
        exShowroomPrice = o.optDouble("exShowroomPrice", 0.0),
        includeRto = o.optBoolean("includeRto", true),
        rtoCharges = o.optDouble("rtoCharges", 0.0),
        includeInsurance = o.optBoolean("includeInsurance", true),
        insuranceCharges = o.optDouble("insuranceCharges", 0.0),
        includeAccessories = o.optBoolean("includeAccessories", false),
        accessoriesCharges = o.optDouble("accessoriesCharges", 0.0),
        includeExtendedWarranty = o.optBoolean("includeExtendedWarranty", false),
        extendedWarrantyCharges = o.optDouble("extendedWarrantyCharges", 0.0),
        includeOtherCharges = o.optBoolean("includeOtherCharges", false),
        otherChargesLabel = o.optString("otherChargesLabel", "Other Charges"),
        otherCharges = o.optDouble("otherCharges", 0.0),
        includeAdditionalCharges = o.optBoolean("includeAdditionalCharges", false),
        additionalChargesLabel = o.optString("additionalChargesLabel", "Additional Charges"),
        additionalCharges = o.optDouble("additionalCharges", 0.0),
        discountAmount = o.optDouble("discountAmount", 0.0),
        totalOnRoadPrice = o.optDouble("totalOnRoadPrice", 0.0),
        isProvisionalEstimate = o.optBoolean("isProvisionalEstimate", true),
        includeFinance = o.optBoolean("includeFinance", false),
        downPayment = o.optDouble("downPayment", 0.0),
        loanAmount = o.optDouble("loanAmount", 0.0),
        interestRateAnnual = o.optDouble("interestRateAnnual", 9.5),
        tenureMonths = o.optInt("tenureMonths", 36),
        processingFee = o.optDouble("processingFee", 0.0),
        calculatedMonthlyEmi = o.optDouble("calculatedMonthlyEmi", 0.0),
        termsText = o.optString("termsText", ""),
        layoutStyle = o.optString("layoutStyle", "CLASSIC"),
        notes = o.optString("notes", ""),
        status = o.optString("status", "SENT"),
        pdfFilePath = "",
        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
    )

    private fun followUpToJson(f: FollowUpEntity) = JSONObject().apply {
        put("id", f.id)
        put("quotationId", f.quotationId)
        put("customerName", f.customerName)
        put("customerMobile", f.customerMobile)
        put("vehicleSummary", f.vehicleSummary)
        put("quotationAmount", f.quotationAmount)
        put("scheduledDateMillis", f.scheduledDateMillis)
        put("status", f.status)
        put("notes", f.notes)
        put("completedAt", f.completedAt ?: JSONObject.NULL)
        put("createdAt", f.createdAt)
    }

    private fun jsonToFollowUp(o: JSONObject) = FollowUpEntity(
        id = o.optLong("id", 0),
        quotationId = o.optLong("quotationId"),
        customerName = o.optString("customerName"),
        customerMobile = o.optString("customerMobile"),
        vehicleSummary = o.optString("vehicleSummary"),
        quotationAmount = o.optDouble("quotationAmount", 0.0),
        scheduledDateMillis = o.optLong("scheduledDateMillis"),
        status = o.optString("status", "PENDING"),
        notes = o.optString("notes", ""),
        completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt"),
        createdAt = o.optLong("createdAt", System.currentTimeMillis())
    )

    private fun manufacturerToJson(m: ManufacturerEntity) = JSONObject().apply {
        put("name", m.name)
        put("country", m.country)
        put("hasPetrol", m.hasPetrol)
        put("hasElectric", m.hasElectric)
        put("officialWebsite", m.officialWebsite)
    }

    private fun modelToJson(m: VehicleModelEntity) = JSONObject().apply {
        put("name", m.name)
        put("vehicleType", m.vehicleType)
        put("fuelType", m.fuelType)
    }

    private fun variantToJson(v: VehicleVariantEntity) = JSONObject().apply {
        put("name", v.name)
        put("referenceExShowroomInr", v.referenceExShowroomInr)
        put("specSummary", v.specSummary)
    }

    private fun colourToJson(c: VehicleColourEntity) = JSONObject().apply {
        put("name", c.name)
        put("hexCode", c.hexCode)
    }
}
