package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.DatabaseMigrations
import com.example.data.local.entity.AvailabilityStatus
import com.example.data.local.entity.DealerSettingsEntity
import com.example.data.local.entity.FollowUpStatus
import com.example.data.local.entity.QuotationEntity
import com.example.data.local.entity.QuotationPhotoOption
import com.example.data.repository.CatalogueSyncMode
import com.example.data.repository.SvanamRepository
import com.example.util.BackupRestoreManager
import com.example.util.CatalogueUpdateManager
import com.example.util.EmiCalculator
import com.example.util.IndianCurrencyFormatter
import com.example.util.QuotationPdfGenerator
import com.example.util.RestoreMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SvanamWorkflowTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: SvanamRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = SvanamRepository(db)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `indian currency formatting and mobile validation`() {
        assertEquals("₹ 1,24,500", IndianCurrencyFormatter.formatInr(124500.0))
        assertEquals("₹ 85,000", IndianCurrencyFormatter.formatInr(85000.0))
        assertTrue(IndianCurrencyFormatter.isValidIndianMobile("9876543210"))
        assertTrue(IndianCurrencyFormatter.isValidIndianMobile("916360953674"))
        assertFalse(IndianCurrencyFormatter.isValidIndianMobile("1234567890"))
        assertFalse(IndianCurrencyFormatter.isValidIndianMobile("98765"))
    }

    @Test
    fun `reducing balance emi calculation accuracy`() {
        val result = EmiCalculator.calculateReducingBalanceEmi(
            loanAmount = 100000.0,
            annualInterestRatePercent = 12.0,
            tenureMonths = 12
        )
        assertTrue(result.isValid)
        assertTrue(abs(result.monthlyEmi - 8884.88) < 1.0)
    }

    @Test
    fun `catalogue seeds petrol and electric oems and isolates models per manufacturer`() = runTest {
        TestCatalogueFeedHelper.syncDatabaseWithRealRepoFeed(db)
        val manufacturers = repo.observeManufacturers().first()
        assertEquals(25, manufacturers.size)
        assertTrue(manufacturers.any { it.name == "Hero MotoCorp" && it.hasPetrol && it.stableId.isNotBlank() })
        assertTrue(manufacturers.any { it.name == "Ather" && it.hasElectric && it.stableId.isNotBlank() })
        assertTrue(manufacturers.any { it.name == "Royal Enfield" })
        assertTrue(manufacturers.any { it.name == "Ultraviolette" })

        val re = manufacturers.first { it.name == "Royal Enfield" }
        val honda = manufacturers.first { it.name == "Honda" }
        val reModels = repo.observeModels(re.id).first()
        val hondaModels = repo.observeModels(honda.id).first()

        assertTrue(reModels.any { it.name == "Classic 350" && it.availabilityStatus == AvailabilityStatus.AVAILABLE.name })
        assertTrue(reModels.any { it.name == "Classic 500" && it.availabilityStatus == AvailabilityStatus.DISCONTINUED.name })
        assertTrue(reModels.all { it.manufacturerId == re.id })
        assertFalse(reModels.any { it.name == "Activa 6G" })
        assertTrue(hondaModels.any { it.name == "Activa 6G" })
        assertFalse(hondaModels.any { it.name == "Classic 350" })
    }

    @Test
    fun `duplicate prevention blocks duplicate manufacturers models variants and colours`() = runTest {
        TestCatalogueFeedHelper.syncDatabaseWithRealRepoFeed(db)
        val dupMfg = repo.addCustomManufacturer("  hero motocorp ", true, false, "")
        assertTrue(dupMfg.isFailure)

        val customMfg = repo.addCustomManufacturer("Brixton Motorcycles", true, false, "https://example.com").getOrThrow()
        assertTrue(customMfg.stableId.startsWith("mfg_custom_"))

        val model1 = repo.addCustomModel(customMfg.id, "Cromwell 1200", "Motorcycle", "Petrol").getOrThrow()
        assertTrue(repo.addCustomModel(customMfg.id, "cromwell 1200", "Motorcycle", "Petrol").isFailure)

        val variant1 = repo.addCustomVariant(model1.id, "Standard BS6", 784000.0, "1222 cc").getOrThrow()
        assertTrue(repo.addCustomVariant(model1.id, "STANDARD BS6", 784000.0, "").isFailure)

        val colour1 = repo.addCustomColour(variant1.id, "Backstage Black", "#111827").getOrThrow()
        assertTrue(colour1.stableId.startsWith("clr_custom_"))
        assertTrue(repo.addCustomColour(variant1.id, "backstage black", "#111827").isFailure)
    }

    @Test
    fun `online-first status snapshot reflects downloaded github catalogue counts`() = runTest {
        TestCatalogueFeedHelper.syncDatabaseWithRealRepoFeed(db)

        val status = CatalogueUpdateManager.getLocalCatalogueStatus(db)
        assertEquals(CatalogueSyncMode.ONLINE_FIRST_AUTO_SYNC, status.mode)
        assertTrue(status.initialCatalogueDownloaded)
        assertEquals(2, status.catalogueVersion)
        assertEquals(25, status.manufacturerCount)
        assertEquals(73, status.modelCount)
        assertEquals(121, status.variantCount)
        assertEquals(319, status.colourCount)
    }

    @Test
    fun `room migration 1 to 2 preserves existing records and backfills stable ids non-destructively`() = runTest {
        val dbName = "svanam_migration_test.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create authentic v1 SQLite schema matching pre-update AppDatabase
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sqlite ->
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `manufacturers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `country` TEXT NOT NULL, `hasPetrol` INTEGER NOT NULL, `hasElectric` INTEGER NOT NULL, `officialWebsite` TEXT NOT NULL, `lastVerifiedDate` TEXT NOT NULL, `availabilityStatus` TEXT NOT NULL, `isCustom` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `vehicle_models` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `manufacturerId` INTEGER NOT NULL, `name` TEXT NOT NULL, `vehicleType` TEXT NOT NULL, `fuelType` TEXT NOT NULL, `officialProductUrl` TEXT NOT NULL, `imageUrl` TEXT NOT NULL, `localImagePath` TEXT NOT NULL, `imageSource` TEXT NOT NULL, `lastVerifiedDate` TEXT NOT NULL, `availabilityStatus` TEXT NOT NULL, `isCustom` INTEGER NOT NULL, FOREIGN KEY(`manufacturerId`) REFERENCES `manufacturers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_vehicle_models_manufacturerId` ON `vehicle_models` (`manufacturerId`)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `vehicle_variants` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `modelId` INTEGER NOT NULL, `name` TEXT NOT NULL, `referenceExShowroomInr` REAL NOT NULL, `specSummary` TEXT NOT NULL, `lastVerifiedDate` TEXT NOT NULL, `availabilityStatus` TEXT NOT NULL, `isCustom` INTEGER NOT NULL, FOREIGN KEY(`modelId`) REFERENCES `vehicle_models`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_vehicle_variants_modelId` ON `vehicle_variants` (`modelId`)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `vehicle_colours` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `variantId` INTEGER NOT NULL, `name` TEXT NOT NULL, `hexCode` TEXT NOT NULL, `imageUrl` TEXT NOT NULL, `localImagePath` TEXT NOT NULL, `availabilityStatus` TEXT NOT NULL, `isCustom` INTEGER NOT NULL, FOREIGN KEY(`variantId`) REFERENCES `vehicle_variants`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_vehicle_colours_variantId` ON `vehicle_colours` (`variantId`)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `customers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `mobile` TEXT NOT NULL, `address` TEXT NOT NULL, `isPersonalDataCleared` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `quotations` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `quotationNumber` TEXT NOT NULL, `customerId` INTEGER, `snapshotCustomerName` TEXT NOT NULL, `snapshotCustomerMobile` TEXT NOT NULL, `snapshotCustomerAddress` TEXT NOT NULL, `salespersonName` TEXT NOT NULL, `quotationDateMillis` INTEGER NOT NULL, `validityDateMillis` INTEGER, `snapshotManufacturer` TEXT NOT NULL, `snapshotModel` TEXT NOT NULL, `snapshotVariant` TEXT NOT NULL, `snapshotColour` TEXT NOT NULL, `snapshotColourHex` TEXT NOT NULL, `snapshotVehicleType` TEXT NOT NULL, `snapshotFuelType` TEXT NOT NULL, `snapshotSpecSummary` TEXT NOT NULL, `snapshotVehicleImagePath` TEXT NOT NULL, `snapshotVehicleImageUrl` TEXT NOT NULL, `photoOption` TEXT NOT NULL, `buyerPhotoPath` TEXT NOT NULL, `buyerPhotoPermissionGranted` INTEGER NOT NULL, `buyerPhotoPermissionTimestamp` INTEGER, `exShowroomPrice` REAL NOT NULL, `includeRto` INTEGER NOT NULL, `rtoCharges` REAL NOT NULL, `includeInsurance` INTEGER NOT NULL, `insuranceCharges` REAL NOT NULL, `includeAccessories` INTEGER NOT NULL, `accessoriesCharges` REAL NOT NULL, `includeExtendedWarranty` INTEGER NOT NULL, `extendedWarrantyCharges` REAL NOT NULL, `includeOtherCharges` INTEGER NOT NULL, `otherChargesLabel` TEXT NOT NULL, `otherCharges` REAL NOT NULL, `includeAdditionalCharges` INTEGER NOT NULL, `additionalChargesLabel` TEXT NOT NULL, `additionalCharges` REAL NOT NULL, `discountAmount` REAL NOT NULL, `totalOnRoadPrice` REAL NOT NULL, `isProvisionalEstimate` INTEGER NOT NULL, `includeFinance` INTEGER NOT NULL, `downPayment` REAL NOT NULL, `loanAmount` REAL NOT NULL, `interestRateAnnual` REAL NOT NULL, `tenureMonths` INTEGER NOT NULL, `processingFee` REAL NOT NULL, `calculatedMonthlyEmi` REAL NOT NULL, `termsText` TEXT NOT NULL, `layoutStyle` TEXT NOT NULL, `notes` TEXT NOT NULL, `status` TEXT NOT NULL, `pdfFilePath` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
            sqlite.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_quotations_quotationNumber` ON `quotations` (`quotationNumber`)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_quotations_customerId` ON `quotations` (`customerId`)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_quotations_createdAt` ON `quotations` (`createdAt`)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `follow_ups` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `quotationId` INTEGER NOT NULL, `customerName` TEXT NOT NULL, `customerMobile` TEXT NOT NULL, `vehicleSummary` TEXT NOT NULL, `quotationAmount` REAL NOT NULL, `scheduledDateMillis` INTEGER NOT NULL, `status` TEXT NOT NULL, `notes` TEXT NOT NULL, `completedAt` INTEGER, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`quotationId`) REFERENCES `quotations`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_follow_ups_quotationId` ON `follow_ups` (`quotationId`)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_follow_ups_scheduledDateMillis` ON `follow_ups` (`scheduledDateMillis`)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `dealer_settings` (`id` INTEGER NOT NULL, `showroomName` TEXT NOT NULL, `logoPath` TEXT NOT NULL, `address` TEXT NOT NULL, `mobile` TEXT NOT NULL, `email` TEXT NOT NULL, `defaultTerms` TEXT NOT NULL, `defaultValidityDays` INTEGER NOT NULL, `defaultLayout` TEXT NOT NULL, `defaultShowFinance` INTEGER NOT NULL, `defaultFollowUpDays` INTEGER NOT NULL, `lastCatalogueUpdateMillis` INTEGER, `lastCatalogueUpdateStatus` TEXT NOT NULL, PRIMARY KEY(`id`))")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `catalogue_update_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestampMillis` INTEGER NOT NULL, `success` INTEGER NOT NULL, `summary` TEXT NOT NULL, `verifiedCount` INTEGER NOT NULL)")

            // Seed v1 records
            sqlite.execSQL("INSERT INTO manufacturers (id, name, country, hasPetrol, hasElectric, officialWebsite, lastVerifiedDate, availabilityStatus, isCustom, sortOrder) VALUES (1, 'Honda', 'India', 1, 1, 'https://www.honda2wheelersindia.com', '2026-01-01', 'AVAILABLE', 0, 2)")
            sqlite.execSQL("INSERT INTO vehicle_models (id, manufacturerId, name, vehicleType, fuelType, officialProductUrl, imageUrl, localImagePath, imageSource, lastVerifiedDate, availabilityStatus, isCustom) VALUES (10, 1, 'Activa 6G', 'Scooter', 'Petrol', 'https://www.honda2wheelersindia.com/activa6g', '', '', 'Official', '2026-01-01', 'AVAILABLE', 0)")
            sqlite.execSQL("INSERT INTO vehicle_variants (id, modelId, name, referenceExShowroomInr, specSummary, lastVerifiedDate, availabilityStatus, isCustom) VALUES (20, 10, 'H-Smart', 82684.0, '109.51 cc', '2026-01-01', 'AVAILABLE', 0)")
            sqlite.execSQL("INSERT INTO vehicle_colours (id, variantId, name, hexCode, imageUrl, localImagePath, availabilityStatus, isCustom) VALUES (30, 20, 'Decent Blue', '#1E40AF', '', '', 'AVAILABLE', 0)")
            sqlite.execSQL("INSERT INTO customers (id, name, mobile, address, isPersonalDataCleared, createdAt, updatedAt) VALUES (1, 'Suresh Kulkarni', '9876543210', 'Vijayapur', 0, 1000, 1000)")
            sqlite.execSQL("INSERT INTO quotations (id, quotationNumber, customerId, snapshotCustomerName, snapshotCustomerMobile, snapshotCustomerAddress, salespersonName, quotationDateMillis, validityDateMillis, snapshotManufacturer, snapshotModel, snapshotVariant, snapshotColour, snapshotColourHex, snapshotVehicleType, snapshotFuelType, snapshotSpecSummary, snapshotVehicleImagePath, snapshotVehicleImageUrl, photoOption, buyerPhotoPath, buyerPhotoPermissionGranted, buyerPhotoPermissionTimestamp, exShowroomPrice, includeRto, rtoCharges, includeInsurance, insuranceCharges, includeAccessories, accessoriesCharges, includeExtendedWarranty, extendedWarrantyCharges, includeOtherCharges, otherChargesLabel, otherCharges, includeAdditionalCharges, additionalChargesLabel, additionalCharges, discountAmount, totalOnRoadPrice, isProvisionalEstimate, includeFinance, downPayment, loanAmount, interestRateAnnual, tenureMonths, processingFee, calculatedMonthlyEmi, termsText, layoutStyle, notes, status, pdfFilePath, createdAt, updatedAt) VALUES (1, 'SVM-202601-0001', 1, 'Suresh Kulkarni', '9876543210', 'Vijayapur', 'Ravi', 1000, 2000, 'Honda', 'Activa 6G', 'H-Smart', 'Decent Blue', '#1E40AF', 'Scooter', 'Petrol', '109.51 cc', '', '', 'NONE', '', 0, NULL, 82684.0, 1, 9000.0, 1, 5500.0, 0, 0.0, 0, 0.0, 0, 'Other', 0.0, 0, 'Additional', 0.0, 0.0, 97184.0, 1, 0, 0.0, 0.0, 9.5, 36, 0.0, 0.0, 'Terms', 'CLASSIC', '', 'SENT', '/tmp/old.pdf', 1000, 1000)")
            sqlite.execSQL("INSERT INTO dealer_settings (id, showroomName, logoPath, address, mobile, email, defaultTerms, defaultValidityDays, defaultLayout, defaultShowFinance, defaultFollowUpDays, lastCatalogueUpdateMillis, lastCatalogueUpdateStatus) VALUES (1, 'SVANAM Vijayapur', '', 'Station Road', '6360953674', '', 'Terms', 7, 'CLASSIC', 0, 3, NULL, 'v1')")
            sqlite.execSQL("PRAGMA user_version = 1")
        }

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        try {
            val mfgs = migratedDb.catalogueDao().getAllManufacturersOnce()
            assertEquals(1, mfgs.size)
            assertEquals("mfg_1", mfgs.first().stableId)
            assertEquals("https://www.honda2wheelersindia.com", mfgs.first().sourceUrl)
            assertEquals(1, mfgs.first().catalogueVersion)

            val models = migratedDb.catalogueDao().getAllModelsOnce()
            assertEquals("mdl_10", models.first().stableId)
            assertEquals("https://www.honda2wheelersindia.com/activa6g", models.first().sourceUrl)

            val variants = migratedDb.catalogueDao().getAllVariantsOnce()
            assertEquals("var_20", variants.first().stableId)

            val colours = migratedDb.catalogueDao().getAllColoursOnce()
            assertEquals("clr_30", colours.first().stableId)

            val quotes = migratedDb.quotationDao().getAllQuotationsOnce()
            assertEquals(1, quotes.size)
            assertEquals("SVM-202601-0001", quotes.first().quotationNumber)
            assertEquals("Suresh Kulkarni", quotes.first().snapshotCustomerName)
            assertEquals("/tmp/old.pdf", quotes.first().pdfFilePath)

            val settings = migratedDb.dealerSettingsDao().getSettingsOnce()!!
            assertEquals("SVANAM Vijayapur", settings.showroomName)
            assertEquals(1, settings.activeCatalogueVersion)
            assertTrue(settings.initialCatalogueDownloaded)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `quotation save pdf generation snapshot immutability and backup restore`() = runTest {
        TestCatalogueFeedHelper.syncDatabaseWithRealRepoFeed(db)
        val qtnNumber = repo.generateUniqueQuotationNumber()
        val draft = QuotationEntity(
            quotationNumber = qtnNumber,
            snapshotCustomerName = "Ramesh Patil",
            snapshotCustomerMobile = "9876543210",
            snapshotCustomerAddress = "Vijayapur",
            snapshotManufacturer = "Honda",
            snapshotModel = "Activa 6G",
            snapshotVariant = "H-Smart",
            snapshotColour = "Decent Blue Metallic",
            snapshotColourHex = "#1E40AF",
            snapshotVehicleType = "Scooter",
            snapshotFuelType = "Petrol",
            photoOption = QuotationPhotoOption.NONE.name,
            exShowroomPrice = 82684.0,
            includeRto = true,
            rtoCharges = 9500.0,
            includeInsurance = true,
            insuranceCharges = 5800.0,
            discountAmount = 1000.0,
            totalOnRoadPrice = 96984.0,
            includeFinance = true,
            downPayment = 20000.0,
            loanAmount = 76984.0,
            interestRateAnnual = 9.5,
            tenureMonths = 36,
            calculatedMonthlyEmi = 2466.0
        )

        val saveResult = repo.saveQuotationAndGeneratePdf(context, draft, scheduleFollowUpDays = 3)
        assertTrue("Save failed: ${saveResult.exceptionOrNull()?.stackTraceToString()}", saveResult.isSuccess)
        val saved = saveResult.getOrThrow()
        assertTrue(saved.id > 0)

        val pdfFile = File(saved.pdfFilePath)
        assertTrue(pdfFile.exists())
        assertTrue("PDF size was ${pdfFile.length()}", pdfFile.length() > 100L)

        // Verify follow-up was scheduled
        val followUps = repo.observePendingFollowUps().first()
        assertEquals(1, followUps.size)
        assertEquals("Ramesh Patil", followUps.first().customerName)

        // Verify backup export & restore round-trip
        val backupFile = File(context.cacheDir, "test_backup.zip")
        val exportRes = BackupRestoreManager.exportBackupToUri(context, db, Uri.fromFile(backupFile))
        assertTrue("Export failed: ${exportRes.exceptionOrNull()?.stackTraceToString()}", exportRes.isSuccess)
        assertEquals(1, exportRes.getOrThrow().quotationsCount)

        val restoreRes = BackupRestoreManager.restoreBackupFromUri(
            context,
            db,
            Uri.fromFile(backupFile),
            RestoreMode.REPLACE_ALL
        )
        assertTrue("Restore failed: ${restoreRes.exceptionOrNull()?.stackTraceToString()}", restoreRes.isSuccess)
        assertEquals(1, repo.observeAllQuotations().first().size)

        // Verify close record & remove personal data keeps anonymized history when requested
        val restoredFollowUp = repo.observeAllFollowUps().first().first()
        repo.closeRecordAndRemovePersonalData(
            restoredFollowUp,
            FollowUpStatus.PURCHASED_ELSEWHERE,
            keepAnonymizedQuotationHistory = true
        )
        val anonymizedQuote = repo.observeAllQuotations().first().first()
        assertEquals("Closed Customer", anonymizedQuote.snapshotCustomerName)
        assertEquals("", anonymizedQuote.snapshotCustomerMobile)
        assertEquals(96984.0, anonymizedQuote.totalOnRoadPrice, 0.01)

        // Verify direct PDF regeneration works cleanly
        val regen = QuotationPdfGenerator.generateQuotationPdf(context, saved, DealerSettingsEntity())
        assertTrue(regen.isSuccess)
        assertNotNull(regen.getOrNull())
    }
}
