package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "quotations",
    indices = [
        Index(value = ["quotationNumber"], unique = true),
        Index(value = ["customerId"]),
        Index(value = ["createdAt"])
    ]
)
data class QuotationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quotationNumber: String,
    val customerId: Long? = null,

    // Customer snapshot (preserved independently of future edits)
    val snapshotCustomerName: String,
    val snapshotCustomerMobile: String,
    val snapshotCustomerAddress: String = "",
    val salespersonName: String = "",
    val quotationDateMillis: Long = System.currentTimeMillis(),
    val validityDateMillis: Long? = null,

    // Vehicle snapshot (preserved even if catalogue updates)
    val snapshotManufacturer: String,
    val snapshotModel: String,
    val snapshotVariant: String,
    val snapshotColour: String,
    val snapshotColourHex: String = "#1F2937",
    val snapshotVehicleType: String,
    val snapshotFuelType: String,
    val snapshotSpecSummary: String = "",
    val snapshotVehicleImagePath: String = "",
    val snapshotVehicleImageUrl: String = "",

    // Photograph options & explicit buyer permission
    val photoOption: String = QuotationPhotoOption.NONE.name,
    val buyerPhotoPath: String = "",
    val buyerPhotoPermissionGranted: Boolean = false,
    val buyerPhotoPermissionTimestamp: Long? = null,

    // Editable Price Breakup (Indian Rupees)
    val exShowroomPrice: Double = 0.0,
    // Separate Hubli quotation headings; never merge these statutory charges.
    @ColumnInfo(defaultValue = "0") val roadTax: Double = 0.0,
    @ColumnInfo(defaultValue = "0") val registrationCharges: Double = 0.0,
    @ColumnInfo(defaultValue = "0") val hcrpCharges: Double = 0.0,
    @ColumnInfo(defaultValue = "0") val hypothecationCharges: Double = 0.0,
    // Legacy RTO fields retained for older saved quotations.
    val includeRto: Boolean = true,
    val rtoCharges: Double = 0.0,
    val includeInsurance: Boolean = true,
    val insuranceCharges: Double = 0.0,
    val includeAccessories: Boolean = false,
    val accessoriesCharges: Double = 0.0,
    val includeExtendedWarranty: Boolean = false,
    val extendedWarrantyCharges: Double = 0.0,
    val includeOtherCharges: Boolean = false,
    val otherChargesLabel: String = "Handling / Documentation (if applicable)",
    val otherCharges: Double = 0.0,
    val includeAdditionalCharges: Boolean = false,
    val additionalChargesLabel: String = "Karnataka Welfare Cess (verify applicability and amount)",
    val additionalCharges: Double = 0.0,
    val discountAmount: Double = 0.0,
    val totalOnRoadPrice: Double = 0.0,
    val isProvisionalEstimate: Boolean = true,

    // Optional Indicative Finance / EMI
    val includeFinance: Boolean = false,
    val downPayment: Double = 0.0,
    val loanAmount: Double = 0.0,
    val interestRateAnnual: Double = 9.5,
    val tenureMonths: Int = 36,
    val processingFee: Double = 0.0,
    val calculatedMonthlyEmi: Double = 0.0,

    // Terms, Layout, Status & Local PDF Path
    val termsText: String = "",
    val layoutStyle: String = QuotationLayoutStyle.CLASSIC.name,
    val notes: String = "",
    val status: String = QuotationStatus.SENT.name,
    val pdfFilePath: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
