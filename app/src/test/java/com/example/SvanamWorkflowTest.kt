package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AvailabilityStatus
import com.example.data.local.entity.DealerSettingsEntity
import com.example.data.local.entity.FollowUpStatus
import com.example.data.local.entity.QuotationEntity
import com.example.data.local.entity.QuotationPhotoOption
import com.example.data.repository.SvanamRepository
import com.example.util.BackupRestoreManager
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
        // Standard EMI for 1,00,000 @ 12% for 12m = ~8884.88
        assertTrue(abs(result.monthlyEmi - 8884.88) < 1.0)
    }

    @Test
    fun `catalogue seeds petrol and electric oems and separates upcoming or discontinued`() = runTest {
        db.ensureSeeded()
        val manufacturers = repo.observeManufacturers().first()
        assertTrue(manufacturers.size >= 25)
        assertTrue(manufacturers.any { it.name == "Hero MotoCorp" && it.hasPetrol })
        assertTrue(manufacturers.any { it.name == "Ather" && it.hasElectric })
        assertTrue(manufacturers.any { it.name == "Royal Enfield" })
        assertTrue(manufacturers.any { it.name == "Ultraviolette" })

        val re = manufacturers.first { it.name == "Royal Enfield" }
        val reModels = repo.observeModels(re.id).first()
        assertTrue(reModels.any { it.name == "Classic 350" && it.availabilityStatus == AvailabilityStatus.AVAILABLE.name })
        assertTrue(reModels.any { it.name == "Classic 500" && it.availabilityStatus == AvailabilityStatus.DISCONTINUED.name })
    }

    @Test
    fun `quotation save pdf generation snapshot immutability and backup restore`() = runTest {
        db.ensureSeeded()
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
