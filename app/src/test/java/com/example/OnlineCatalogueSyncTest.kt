package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.data.local.AppDatabase
import com.example.data.local.DatabaseMigrations
import com.example.data.local.entity.AvailabilityStatus
import com.example.data.local.entity.DealerSettingsEntity
import com.example.data.local.entity.QuotationEntity
import com.example.data.remote.CatalogueFeedConfig
import com.example.data.remote.CatalogueSyncManager
import com.example.data.remote.CatalogueSyncOutcome
import com.example.data.remote.CatalogueSyncScheduler
import com.example.data.remote.CatalogueUpdateWorker
import com.example.data.remote.NetworkConnectivityChecker
import com.example.data.remote.OkHttpCatalogueRemoteDataSource
import com.example.data.remote.SyncErrorType
import com.example.data.repository.SvanamRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.net.SocketTimeoutException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnlineCatalogueSyncTest {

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
        CatalogueUpdateWorker.customSyncManagerForTest = null
        db.close()
    }

    @Test
    fun `first catalogue download stores authoritative GitHub JSON feed into Room`() = runTest {
        db.ensureSettingsInitialized()
        assertEquals(0, db.catalogueDao().getManufacturerCount())
        assertFalse(repo.getSettingsOnce().initialCatalogueDownloaded)

        var progressCalls = 0
        val dataSource = TestCatalogueFeedHelper.buildMockOkHttpDataSource(
            onCatalogueRequested = { progressCalls++ }
        )
        val syncManager = CatalogueSyncManager(
            db = db,
            remoteDataSource = dataSource,
            connectivityChecker = object : NetworkConnectivityChecker {
                override fun isInternetAvailable() = true
            },
            clockMillis = { 1_700_000_000_000L }
        )

        val outcome = syncManager.syncCatalogue(isInitialSetup = true)
        assertTrue(outcome is CatalogueSyncOutcome.Updated)
        val updated = outcome as CatalogueSyncOutcome.Updated
        assertEquals(2, updated.appliedVersion)
        assertEquals(25, updated.manufacturerCount)
        assertEquals(73, updated.modelCount)
        assertEquals(121, updated.variantCount)
        assertEquals(319, updated.colourCount)
        assertEquals(1, progressCalls)

        val settings = repo.getSettingsOnce()
        assertTrue(settings.initialCatalogueDownloaded)
        assertEquals(2, settings.activeCatalogueVersion)
        assertEquals(2, settings.latestRemoteCatalogueVersion)
        assertEquals(1_700_000_000_000L, settings.lastSuccessfulUpdateMillis)
        assertEquals("", settings.lastCatalogueErrorMessage)
    }

    @Test
    fun `no-update response skips full catalogue download and reports exact message`() = runTest {
        TestCatalogueFeedHelper.syncDatabaseWithRealRepoFeed(db)
        var fullDownloads = 0

        val syncManager = CatalogueSyncManager(
            db = db,
            remoteDataSource = TestCatalogueFeedHelper.buildMockOkHttpDataSource(
                onCatalogueRequested = { fullDownloads++ }
            ),
            connectivityChecker = object : NetworkConnectivityChecker {
                override fun isInternetAvailable() = true
            },
            clockMillis = { 1_700_000_500_000L }
        )

        val outcome = syncManager.syncCatalogue(isInitialSetup = false)
        assertTrue(outcome is CatalogueSyncOutcome.AlreadyUpToDate)
        assertEquals(0, fullDownloads)
        assertEquals(CatalogueSyncManager.MSG_ALREADY_UP_TO_DATE, repo.getSettingsOnce().lastCatalogueUpdateStatus)
    }

    @Test
    fun `successful version update adds new online models and preserves dealer entries and quotations`() = runTest {
        TestCatalogueFeedHelper.syncDatabaseWithRealRepoFeed(db)

        // Dealer adds a custom manufacturer, custom model under Honda, custom pricing/quotation, and customer
        val customMfg = repo.addCustomManufacturer("Showroom Custom Cycles", true, false, "").getOrThrow()
        val honda = db.catalogueDao().findManufacturerByStableId("mfg_honda")!!
        val customHondaModel = repo.addCustomModel(honda.id, "Honda Showroom Special", "Scooter", "Petrol").getOrThrow()
        repo.updateManufacturerLocalLogo(honda, "/data/local/honda_dealer_logo.png")

        val savedQuotation = repo.saveQuotationAndGeneratePdf(
            context = context,
            draftQuotation = QuotationEntity(
                quotationNumber = "SVM-TEST-001",
                snapshotCustomerName = "Anita Kulkarni",
                snapshotCustomerMobile = "9876543210",
                snapshotCustomerAddress = "Vijayapur",
                snapshotManufacturer = "Honda",
                snapshotModel = "Activa 6G",
                snapshotVariant = "Standard",
                snapshotColour = "Decent Blue",
                snapshotVehicleType = "Scooter",
                snapshotFuelType = "Petrol",
                exShowroomPrice = 81000.0,
                includeRto = true,
                rtoCharges = 9000.0,
                includeInsurance = true,
                insuranceCharges = 5500.0,
                totalOnRoadPrice = 95500.0
            ),
            scheduleFollowUpDays = 3
        ).getOrThrow()

        // Newer v3 online catalogue introduces a new model under Honda with launchYear 2026
        val v3Manifest = """
            {
              "schemaVersion": 1,
              "catalogueVersion": 3,
              "publishedDate": "2026-12-15",
              "lastVerifiedDate": "2026-12-15",
              "catalogueUrl": "${CatalogueFeedConfig.CATALOGUE_URL}"
            }
        """.trimIndent()

        val v3Catalogue = """
            {
              "schemaVersion": 1,
              "catalogueVersion": 3,
              "publishedDate": "2026-12-15",
              "lastVerifiedDate": "2026-12-15",
              "manufacturers": [
                {
                  "id": "mfg_honda",
                  "name": "Honda",
                  "country": "Japan / India",
                  "hasPetrol": true,
                  "hasElectric": true,
                  "officialWebsite": "https://www.honda2wheelersindia.com",
                  "sourceUrl": "https://www.honda2wheelersindia.com",
                  "availabilityStatus": "available",
                  "sortOrder": 2,
                  "models": [
                    {
                      "id": "mdl_honda_activa_e",
                      "manufacturerId": "mfg_honda",
                      "name": "Activa e:",
                      "vehicleCategory": "electric scooter",
                      "fuelType": "Electric",
                      "launchYear": 2025,
                      "officialSourceUrl": "https://www.honda2wheelersindia.com/activa-e",
                      "availabilityStatus": "available",
                      "variants": [
                        {
                          "id": "var_honda_activa_e_std",
                          "name": "Standard Swappable",
                          "referenceExShowroomInr": 117000.0,
                          "specSummary": "Dual 1.5 kWh Swappable Battery • 102 km range",
                          "availabilityStatus": "available",
                          "colours": [
                            {
                              "id": "clr_honda_activa_e_std_blue",
                              "name": "Pearl Serenity Blue",
                              "hexCode": "#2563EB",
                              "availabilityStatus": "available"
                            }
                          ]
                        }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val syncManager = CatalogueSyncManager(
            db = db,
            remoteDataSource = TestCatalogueFeedHelper.buildMockOkHttpDataSource(
                manifestProvider = { v3Manifest },
                catalogueProvider = { v3Catalogue }
            ),
            connectivityChecker = object : NetworkConnectivityChecker {
                override fun isInternetAvailable() = true
            },
            clockMillis = { 1_701_500_000_000L }
        )

        val outcome = syncManager.syncCatalogue(isInitialSetup = false)
        assertTrue(outcome is CatalogueSyncOutcome.Updated)
        assertEquals(3, (outcome as CatalogueSyncOutcome.Updated).appliedVersion)
        assertEquals(3, repo.getSettingsOnce().activeCatalogueVersion)
        assertEquals(1_701_500_000_000L, repo.getSettingsOnce().lastSuccessfulUpdateMillis)

        // New online model is available with launchYear 2025
        val activaE = db.catalogueDao().findModelByStableId("mdl_honda_activa_e")
        assertNotNull(activaE)
        assertEquals(2025, activaE!!.launchYear)
        assertEquals("Electric Scooter", activaE.vehicleType)
        assertFalse(activaE.isCustom)

        // Dealer custom manufacturer, custom model, and local logo are 100% preserved
        assertNotNull(db.catalogueDao().findManufacturerByStableId(customMfg.stableId))
        assertNotNull(db.catalogueDao().findModelByStableId(customHondaModel.stableId))
        assertEquals("/data/local/honda_dealer_logo.png", db.catalogueDao().findManufacturerByStableId("mfg_honda")!!.localLogoPath)

        // Saved historical quotation and customer record are completely preserved untouched
        val persistedQuote = repo.getQuotationById(savedQuotation.id)
        assertNotNull(persistedQuote)
        assertEquals("Anita Kulkarni", persistedQuote!!.snapshotCustomerName)
        assertEquals("Activa 6G", persistedQuote.snapshotModel)
        assertEquals(95500.0, persistedQuote.totalOnRoadPrice, 0.01)
    }

    @Test
    fun `offline download failure, server error, timeout, invalid json, and interrupted stream preserve existing catalogue`() = runTest {
        TestCatalogueFeedHelper.syncDatabaseWithRealRepoFeed(db)
        val initialMfgCount = db.catalogueDao().getManufacturerCount()

        // 1. Offline / No Internet
        val offlineSync = CatalogueSyncManager(
            db = db,
            remoteDataSource = TestCatalogueFeedHelper.buildMockOkHttpDataSource(),
            connectivityChecker = object : NetworkConnectivityChecker {
                override fun isInternetAvailable() = false
            }
        )
        val offlineOutcome = offlineSync.syncCatalogue()
        assertTrue(offlineOutcome is CatalogueSyncOutcome.NoInternet)
        assertEquals(
            CatalogueSyncManager.MSG_OFFLINE_SAVED_AVAILABLE,
            (offlineOutcome as CatalogueSyncOutcome.NoInternet).userMessage
        )
        assertEquals(initialMfgCount, db.catalogueDao().getManufacturerCount())

        // 2. HTTP 500 server failure
        val error500Client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(500)
                    .message("Server Error")
                    .body("error".toResponseBody("text/plain".toMediaType()))
                    .build()
            })
            .build()
        val serverErrSync = CatalogueSyncManager(
            db = db,
            remoteDataSource = OkHttpCatalogueRemoteDataSource(error500Client),
            connectivityChecker = object : NetworkConnectivityChecker { override fun isInternetAvailable() = true }
        )
        val serverOutcome = serverErrSync.syncCatalogue()
        assertTrue(serverOutcome is CatalogueSyncOutcome.Failed)
        assertEquals(SyncErrorType.SERVER_ERROR, (serverOutcome as CatalogueSyncOutcome.Failed).errorType)
        assertTrue(serverOutcome.retryable)
        assertEquals(initialMfgCount, db.catalogueDao().getManufacturerCount())

        // 3. SocketTimeoutException
        val timeoutClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { throw SocketTimeoutException("Read timed out") })
            .build()
        val timeoutOutcome = CatalogueSyncManager(
            db = db,
            remoteDataSource = OkHttpCatalogueRemoteDataSource(timeoutClient),
            connectivityChecker = object : NetworkConnectivityChecker { override fun isInternetAvailable() = true }
        ).syncCatalogue()
        assertTrue(timeoutOutcome is CatalogueSyncOutcome.Failed)
        assertEquals(SyncErrorType.TIMEOUT, (timeoutOutcome as CatalogueSyncOutcome.Failed).errorType)
        assertTrue(timeoutOutcome.retryable)

        // 4. Invalid / non-HTTPS JSON catalogue
        val badManifest = """{"schemaVersion":1,"catalogueVersion":99,"publishedDate":"2026-12-01","lastVerifiedDate":"2026-12-01","catalogueUrl":"http://insecure.example.com/cat.json"}"""
        val insecureOutcome = CatalogueSyncManager(
            db = db,
            remoteDataSource = TestCatalogueFeedHelper.buildMockOkHttpDataSource(manifestProvider = { badManifest }),
            connectivityChecker = object : NetworkConnectivityChecker { override fun isInternetAvailable() = true }
        ).syncCatalogue()
        assertTrue(insecureOutcome is CatalogueSyncOutcome.Failed)
        assertEquals(SyncErrorType.SECURITY_HTTPS_REQUIRED, (insecureOutcome as CatalogueSyncOutcome.Failed).errorType)
        assertEquals(2, repo.getSettingsOnce().activeCatalogueVersion)

        // 5. Malformed catalogue JSON
        val validNewManifest = """{"schemaVersion":1,"catalogueVersion":4,"publishedDate":"2026-12-01","lastVerifiedDate":"2026-12-01","catalogueUrl":"${CatalogueFeedConfig.CATALOGUE_URL}"}"""
        val invalidJsonOutcome = CatalogueSyncManager(
            db = db,
            remoteDataSource = TestCatalogueFeedHelper.buildMockOkHttpDataSource(
                manifestProvider = { validNewManifest },
                catalogueProvider = { "{ truncated_broken_json: " }
            ),
            connectivityChecker = object : NetworkConnectivityChecker { override fun isInternetAvailable() = true }
        ).syncCatalogue()
        assertTrue(invalidJsonOutcome is CatalogueSyncOutcome.Failed)
        assertEquals(SyncErrorType.INVALID_DATA, (invalidJsonOutcome as CatalogueSyncOutcome.Failed).errorType)
        assertEquals(initialMfgCount, db.catalogueDao().getManufacturerCount())
        assertEquals(2, repo.getSettingsOnce().activeCatalogueVersion)

        // 6. Interrupted stream mid-download
        val interruptedClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val url = req.url.toString()
                if (url == CatalogueFeedConfig.MANIFEST_URL) {
                    return@Interceptor Response.Builder()
                        .request(req).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                        .body(validNewManifest.toResponseBody("application/json".toMediaType())).build()
                }
                val failingBody = object : ResponseBody() {
                    override fun contentType() = "application/json".toMediaType()
                    override fun contentLength() = 5000L
                    override fun source(): BufferedSource {
                        val partial = Buffer().writeUtf8("{\"schemaVersion\":1,")
                        return object : ForwardingSource(partial) {
                            override fun read(sink: Buffer, byteCount: Long): Long {
                                val r = super.read(sink, byteCount)
                                if (r == -1L) throw IOException("Connection reset by peer mid-stream")
                                return r
                            }
                        }.buffer()
                    }
                }
                Response.Builder()
                    .request(req).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                    .body(failingBody).build()
            })
            .build()
        val interruptedOutcome = CatalogueSyncManager(
            db = db,
            remoteDataSource = OkHttpCatalogueRemoteDataSource(interruptedClient),
            connectivityChecker = object : NetworkConnectivityChecker { override fun isInternetAvailable() = true }
        ).syncCatalogue()
        assertTrue(interruptedOutcome is CatalogueSyncOutcome.Failed)
        assertEquals(SyncErrorType.INTERRUPTED_DOWNLOAD, (interruptedOutcome as CatalogueSyncOutcome.Failed).errorType)
        assertTrue(interruptedOutcome.retryable)
        assertEquals(initialMfgCount, db.catalogueDao().getManufacturerCount())
    }

    @Test
    fun `workmanager 15 day periodic work is scheduled uniquely with connected network constraint and executes sync`() = runTest {
        val config = Configuration.Builder()
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        val wm = WorkManager.getInstance(context)

        // Scheduling repeatedly keeps exactly 1 unique periodic work without duplicates
        CatalogueSyncScheduler.ensurePeriodicSyncScheduled(context)
        CatalogueSyncScheduler.ensurePeriodicSyncScheduled(context)

        val workInfos = wm.getWorkInfosForUniqueWork(CatalogueFeedConfig.UNIQUE_PERIODIC_WORK_NAME).get()
        assertEquals(1, workInfos.size)
        val info = workInfos.first()
        assertEquals(WorkInfo.State.ENQUEUED, info.state)
        assertEquals(NetworkType.CONNECTED, info.constraints.requiredNetworkType)
        assertEquals(CatalogueFeedConfig.FIFTEEN_DAYS_MILLIS, info.periodicityInfo?.repeatIntervalMillis)

        // Startup 15-day check helper verification
        val now = 2_000_000_000_000L
        assertFalse(
            CatalogueSyncScheduler.isStartupUpdateCheckDue(
                DealerSettingsEntity(
                    initialCatalogueDownloaded = true,
                    lastCatalogueCheckMillis = now - 5L * 86_400_000L,
                    lastSuccessfulUpdateMillis = now - 5L * 86_400_000L
                ),
                nowMillis = now,
                isInternetAvailable = true
            )
        )
        assertTrue(
            CatalogueSyncScheduler.isStartupUpdateCheckDue(
                DealerSettingsEntity(
                    initialCatalogueDownloaded = true,
                    lastCatalogueCheckMillis = now - CatalogueFeedConfig.FIFTEEN_DAYS_MILLIS,
                    lastSuccessfulUpdateMillis = now - CatalogueFeedConfig.FIFTEEN_DAYS_MILLIS
                ),
                nowMillis = now,
                isInternetAvailable = true
            )
        )

        // Execute CatalogueUpdateWorker directly via TestListenableWorkerBuilder
        CatalogueUpdateWorker.customSyncManagerForTest = CatalogueSyncManager(
            db = db,
            remoteDataSource = TestCatalogueFeedHelper.buildMockOkHttpDataSource(),
            connectivityChecker = object : NetworkConnectivityChecker { override fun isInternetAvailable() = true }
        )
        val worker = TestListenableWorkerBuilder<CatalogueUpdateWorker>(context).build()
        val workerResult = worker.doWork()
        assertTrue(workerResult is androidx.work.ListenableWorker.Result.Success)
        assertEquals(25, db.catalogueDao().getManufacturerCount())

        // Retry behavior when offline
        CatalogueUpdateWorker.customSyncManagerForTest = CatalogueSyncManager(
            db = db,
            remoteDataSource = TestCatalogueFeedHelper.buildMockOkHttpDataSource(),
            connectivityChecker = object : NetworkConnectivityChecker { override fun isInternetAvailable() = false }
        )
        val offlineWorker = TestListenableWorkerBuilder<CatalogueUpdateWorker>(context).build()
        val retryResult = offlineWorker.doWork()
        assertTrue(retryResult is androidx.work.ListenableWorker.Result.Retry)
    }

    @Test
    fun `room migration 1 to 2 to 3 preserves all v1 and v2 records cleanly without destructive reset`() = runTest {
        val dbName = "svanam_migration_v1_v2_v3.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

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

            sqlite.execSQL("INSERT INTO manufacturers (id, name, country, hasPetrol, hasElectric, officialWebsite, lastVerifiedDate, availabilityStatus, isCustom, sortOrder) VALUES (1, 'Honda', 'India', 1, 1, 'https://www.honda2wheelersindia.com', '2026-01-01', 'AVAILABLE', 0, 2)")
            sqlite.execSQL("INSERT INTO vehicle_models (id, manufacturerId, name, vehicleType, fuelType, officialProductUrl, imageUrl, localImagePath, imageSource, lastVerifiedDate, availabilityStatus, isCustom) VALUES (10, 1, 'Activa 6G', 'Scooter', 'Petrol', 'https://www.honda2wheelersindia.com/activa6g', '', '', 'Official', '2026-01-01', 'AVAILABLE', 0)")
            sqlite.execSQL("INSERT INTO vehicle_variants (id, modelId, name, referenceExShowroomInr, specSummary, lastVerifiedDate, availabilityStatus, isCustom) VALUES (20, 10, 'H-Smart', 82684.0, '109.51 cc', '2026-01-01', 'AVAILABLE', 0)")
            sqlite.execSQL("INSERT INTO vehicle_colours (id, variantId, name, hexCode, imageUrl, localImagePath, availabilityStatus, isCustom) VALUES (30, 20, 'Decent Blue', '#1E40AF', '', '', 'AVAILABLE', 0)")
            sqlite.execSQL("INSERT INTO customers (id, name, mobile, address, isPersonalDataCleared, createdAt, updatedAt) VALUES (1, 'Suresh Kulkarni', '9876543210', 'Vijayapur', 0, 1000, 1000)")
            sqlite.execSQL("INSERT INTO quotations (id, quotationNumber, customerId, snapshotCustomerName, snapshotCustomerMobile, snapshotCustomerAddress, salespersonName, quotationDateMillis, validityDateMillis, snapshotManufacturer, snapshotModel, snapshotVariant, snapshotColour, snapshotColourHex, snapshotVehicleType, snapshotFuelType, snapshotSpecSummary, snapshotVehicleImagePath, snapshotVehicleImageUrl, photoOption, buyerPhotoPath, buyerPhotoPermissionGranted, buyerPhotoPermissionTimestamp, exShowroomPrice, includeRto, rtoCharges, includeInsurance, insuranceCharges, includeAccessories, accessoriesCharges, includeExtendedWarranty, extendedWarrantyCharges, includeOtherCharges, otherChargesLabel, otherCharges, includeAdditionalCharges, additionalChargesLabel, additionalCharges, discountAmount, totalOnRoadPrice, isProvisionalEstimate, includeFinance, downPayment, loanAmount, interestRateAnnual, tenureMonths, processingFee, calculatedMonthlyEmi, termsText, layoutStyle, notes, status, pdfFilePath, createdAt, updatedAt) VALUES (1, 'SVM-202601-0001', 1, 'Suresh Kulkarni', '9876543210', 'Vijayapur', 'Ravi', 1000, 2000, 'Honda', 'Activa 6G', 'H-Smart', 'Decent Blue', '#1E40AF', 'Scooter', 'Petrol', '109.51 cc', '', '', 'NONE', '', 0, NULL, 82684.0, 1, 9000.0, 1, 5500.0, 0, 0.0, 0, 0.0, 0, 'Other', 0.0, 0, 'Additional', 0.0, 0.0, 97184.0, 1, 0, 0.0, 0.0, 9.5, 36, 0.0, 0.0, 'Terms', 'CLASSIC', '', 'SENT', '/tmp/old.pdf', 1000, 1000)")
            sqlite.execSQL("INSERT INTO dealer_settings (id, showroomName, logoPath, address, mobile, email, defaultTerms, defaultValidityDays, defaultLayout, defaultShowFinance, defaultFollowUpDays, lastCatalogueUpdateMillis, lastCatalogueUpdateStatus) VALUES (1, 'SVANAM Vijayapur', '', 'Station Road', '6360953674', '', 'Terms', 7, 'CLASSIC', 0, 3, 55555, 'v1')")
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

            val settings = migratedDb.dealerSettingsDao().getSettingsOnce()!!
            assertTrue(settings.initialCatalogueDownloaded)
            assertEquals(55555L, settings.lastSuccessfulUpdateMillis)
            assertEquals(CatalogueFeedConfig.MANIFEST_URL, settings.activeFeedUrl)

            val quotes = migratedDb.quotationDao().getAllQuotationsOnce()
            assertEquals(1, quotes.size)
            assertEquals("SVM-202601-0001", quotes.first().quotationNumber)
            assertEquals("/tmp/old.pdf", quotes.first().pdfFilePath)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
