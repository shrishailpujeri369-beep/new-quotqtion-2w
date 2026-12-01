package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.local.entity.DealerSettingsEntity
import com.example.data.local.entity.QuotationEntity
import com.example.data.local.entity.QuotationPhotoOption
import java.io.File
import java.io.FileOutputStream
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle

object QuotationPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 28f

    private val COLOR_NAVY = Color.parseColor("#0F2744")
    private val COLOR_AMBER = Color.parseColor("#B45309")
    private val COLOR_AMBER_BG = Color.parseColor("#FEF3C7")
    private val COLOR_LIGHT_BG = Color.parseColor("#F4F6F9")
    private val COLOR_BORDER = Color.parseColor("#CBD5E1")
    private val COLOR_INK = Color.parseColor("#111827")
    private val COLOR_MUTED = Color.parseColor("#4B5563")
    private val COLOR_GREEN = Color.parseColor("#065F46")

    fun generateQuotationPdf(
        context: Context,
        quotation: QuotationEntity,
        dealer: DealerSettingsEntity
    ): Result<File> {
        var document: PdfDocument? = null
        val loadedBitmaps = mutableListOf<Bitmap>()
        return try {
            document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val contentWidth = PAGE_WIDTH - (MARGIN * 2)
            var y = MARGIN

            // 1. Top Navy Header Banner
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY }
            val headerHeight = 76f
            canvas.drawRoundRect(
                RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + headerHeight),
                6f, 6f, headerPaint
            )

            // Dealer Logo or Monogram
            val logoBox = RectF(MARGIN + 10f, y + 10f, MARGIN + 64f, y + 64f)
            val logoBitmap = loadScaledBitmap(dealer.logoPath, 160)?.also { loadedBitmaps.add(it) }
            if (logoBitmap != null) {
                val bgWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                canvas.drawRoundRect(logoBox, 4f, 4f, bgWhite)
                drawBitmapFitCenter(canvas, logoBitmap, RectF(logoBox.left + 3, logoBox.top + 3, logoBox.right - 3, logoBox.bottom - 3))
            } else {
                val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_AMBER }
                canvas.drawRoundRect(logoBox, 6f, 6f, badgePaint)
                val initials = dealer.showroomName
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }
                    .ifEmpty { "SM" }
                val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 20f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(initials, logoBox.centerX(), logoBox.centerY() + 7f, monoPaint)
            }

            // Showroom Name & Contact
            val dealerNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val dealerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E2E8F0")
                textSize = 8.5f
            }
            val textStartX = MARGIN + 74f
            canvas.drawText(dealer.showroomName.take(36), textStartX, y + 24f, dealerNamePaint)
            if (dealer.address.isNotBlank()) {
                canvas.drawText(dealer.address.take(54), textStartX, y + 38f, dealerSubPaint)
            }
            val contactLine = buildString {
                if (dealer.mobile.isNotBlank()) append("Mob: ${dealer.mobile}")
                if (dealer.email.isNotBlank()) {
                    if (isNotEmpty()) append("  |  ")
                    append(dealer.email.take(34))
                }
            }
            if (contactLine.isNotBlank()) {
                canvas.drawText(contactLine, textStartX, y + 51f, dealerSubPaint)
            }

            // Right side: PRICE QUOTATION heading & Quote Number
            val qtnTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FCD34D")
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val qtnMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.5f
                textAlign = Paint.Align.RIGHT
            }
            val rightEdge = PAGE_WIDTH - MARGIN - 12f
            canvas.drawText("PRICE QUOTATION", rightEdge, y + 23f, qtnTitlePaint)
            canvas.drawText("No: ${quotation.quotationNumber}", rightEdge, y + 37f, qtnMetaPaint)
            canvas.drawText("Date: ${IndianCurrencyFormatter.formatDate(quotation.quotationDateMillis)}", rightEdge, y + 49f, qtnMetaPaint)
            quotation.validityDateMillis?.let { validUntil ->
                canvas.drawText("Valid Till: ${IndianCurrencyFormatter.formatDate(validUntil)}", rightEdge, y + 61f, qtnMetaPaint)
            }

            y += headerHeight + 10f

            // Subtle Notice Strip: Price Quotation Only (Never Tax Invoice)
            val noticeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_AMBER_BG }
            val noticeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#78350F")
                textSize = 8f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 18f), 4f, 4f, noticeBg)
            val provisionalNote = if (quotation.isProvisionalEstimate) {
                "INDICATIVE PRICE QUOTATION (NOT A TAX INVOICE) • Figures marked are provisional estimates."
            } else {
                "OFFICIAL PRICE QUOTATION (NOT A TAX INVOICE) • Subject to booking confirmation."
            }
            canvas.drawText(provisionalNote, MARGIN + 8f, y + 12f, noticeText)
            y += 26f

            // 2. Customer Details & Vehicle Details Two-Column Cards
            val colGap = 10f
            val leftColWidth = contentWidth * 0.44f
            val rightColWidth = contentWidth - leftColWidth - colGap

            val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_LIGHT_BG }
            val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_BORDER
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
            val sectionHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_NAVY
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_MUTED
                textSize = 8.5f
            }
            val valueBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_INK
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_INK
                textSize = 8.8f
            }

            val infoCardHeight = 88f
            val custRect = RectF(MARGIN, y, MARGIN + leftColWidth, y + infoCardHeight)
            val vehRect = RectF(MARGIN + leftColWidth + colGap, y, PAGE_WIDTH - MARGIN, y + infoCardHeight)
            canvas.drawRoundRect(custRect, 5f, 5f, cardFill)
            canvas.drawRoundRect(custRect, 5f, 5f, cardStroke)
            canvas.drawRoundRect(vehRect, 5f, 5f, cardFill)
            canvas.drawRoundRect(vehRect, 5f, 5f, cardStroke)

            // Customer Card Content
            var cy = y + 15f
            canvas.drawText("CUSTOMER DETAILS", custRect.left + 10f, cy, sectionHeaderPaint)
            cy += 15f
            canvas.drawText(quotation.snapshotCustomerName.take(30), custRect.left + 10f, cy, valueBoldPaint)
            cy += 13f
            if (quotation.snapshotCustomerMobile.isNotBlank()) {
                canvas.drawText("Mobile: ${quotation.snapshotCustomerMobile}", custRect.left + 10f, cy, valuePaint)
                cy += 13f
            }
            if (quotation.snapshotCustomerAddress.isNotBlank()) {
                val addrLines = wrapText(quotation.snapshotCustomerAddress, valuePaint, leftColWidth - 20f).take(2)
                addrLines.forEach { line ->
                    canvas.drawText(line, custRect.left + 10f, cy, labelPaint)
                    cy += 11f
                }
            }
            if (quotation.salespersonName.isNotBlank()) {
                canvas.drawText("Salesperson: ${quotation.salespersonName.take(24)}", custRect.left + 10f, custRect.bottom - 8f, labelPaint)
            }

            // Vehicle Card Content
            var vy = y + 15f
            canvas.drawText("VEHICLE SELECTED", vehRect.left + 10f, vy, sectionHeaderPaint)
            vy += 15f
            canvas.drawText("${quotation.snapshotManufacturer} ${quotation.snapshotModel}".take(34), vehRect.left + 10f, vy, valueBoldPaint)
            vy += 13f
            canvas.drawText("Variant: ${quotation.snapshotVariant}".take(38), vehRect.left + 10f, vy, valuePaint)
            vy += 13f

            // Colour swatch dot + Colour name
            val swatchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = try { Color.parseColor(quotation.snapshotColourHex) } catch (_: Exception) { Color.DKGRAY }
            }
            canvas.drawCircle(vehRect.left + 14f, vy - 3f, 4.5f, swatchPaint)
            canvas.drawCircle(vehRect.left + 14f, vy - 3f, 4.5f, cardStroke)
            canvas.drawText("Colour: ${quotation.snapshotColour}".take(32), vehRect.left + 23f, vy, valuePaint)
            vy += 13f
            val typeFuel = "${quotation.snapshotVehicleType} • ${quotation.snapshotFuelType}"
            canvas.drawText(typeFuel, vehRect.left + 10f, vy, labelPaint)
            if (quotation.snapshotSpecSummary.isNotBlank()) {
                canvas.drawText(quotation.snapshotSpecSummary.take(40), vehRect.left + 10f, vehRect.bottom - 8f, labelPaint)
            }

            y += infoCardHeight + 10f

            // 3. Optional Photograph Section (Option A: Vehicle Only, Option B: Vehicle + Buyer with Permission)
            val photoOption = runCatching { QuotationPhotoOption.valueOf(quotation.photoOption) }
                .getOrDefault(QuotationPhotoOption.NONE)

            val vehicleBitmap = if (photoOption != QuotationPhotoOption.NONE) {
                loadScaledBitmap(quotation.snapshotVehicleImagePath, 420)?.also { loadedBitmaps.add(it) }
            } else null

            val buyerBitmap = if (photoOption == QuotationPhotoOption.VEHICLE_AND_BUYER && quotation.buyerPhotoPermissionGranted) {
                loadScaledBitmap(quotation.buyerPhotoPath, 420)?.also { loadedBitmaps.add(it) }
            } else null

            if (vehicleBitmap != null || buyerBitmap != null) {
                val photoBoxHeight = 104f
                val photoBoxRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + photoBoxHeight)
                val whiteBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                canvas.drawRoundRect(photoBoxRect, 5f, 5f, whiteBg)
                canvas.drawRoundRect(photoBoxRect, 5f, 5f, cardStroke)

                if (vehicleBitmap != null && buyerBitmap != null) {
                    val halfW = (contentWidth - 24f) / 2f
                    val vehImgRect = RectF(MARGIN + 8f, y + 8f, MARGIN + 8f + halfW, y + photoBoxHeight - 18f)
                    val buyImgRect = RectF(MARGIN + 16f + halfW, y + 8f, PAGE_WIDTH - MARGIN - 8f, y + photoBoxHeight - 18f)
                    drawBitmapFitCenter(canvas, vehicleBitmap, vehImgRect)
                    drawBitmapFitCenter(canvas, buyerBitmap, buyImgRect)
                    canvas.drawText("Selected Vehicle (${quotation.snapshotColour})", vehImgRect.left, y + photoBoxHeight - 5f, labelPaint)
                    canvas.drawText("Buyer with Vehicle (Permission Granted)", buyImgRect.left, y + photoBoxHeight - 5f, labelPaint)
                } else if (vehicleBitmap != null) {
                    val vehImgRect = RectF(MARGIN + 10f, y + 8f, PAGE_WIDTH - MARGIN - 10f, y + photoBoxHeight - 18f)
                    drawBitmapFitCenter(canvas, vehicleBitmap, vehImgRect)
                    canvas.drawText("Vehicle Photograph • ${quotation.snapshotManufacturer} ${quotation.snapshotModel} (${quotation.snapshotColour})", MARGIN + 10f, y + photoBoxHeight - 5f, labelPaint)
                } else if (buyerBitmap != null) {
                    val buyImgRect = RectF(MARGIN + 10f, y + 8f, PAGE_WIDTH - MARGIN - 10f, y + photoBoxHeight - 18f)
                    drawBitmapFitCenter(canvas, buyerBitmap, buyImgRect)
                    canvas.drawText("Buyer Photograph (Included with Explicit Customer Permission)", MARGIN + 10f, y + photoBoxHeight - 5f, labelPaint)
                }

                y += photoBoxHeight + 10f
            }

            // 4. Price Breakup Table
            canvas.drawText("PRICE BREAKUP (INR)", MARGIN, y + 10f, sectionHeaderPaint)
            y += 16f

            val priceRows = buildList {
                add(PriceRow("Ex-Showroom Price", IndianCurrencyFormatter.formatInr(quotation.exShowroomPrice), isDiscount = false))
                if (quotation.roadTax > 0.0) add(PriceRow("Road Tax", IndianCurrencyFormatter.formatInr(quotation.roadTax), isDiscount = false))
                if (quotation.registrationCharges > 0.0) add(PriceRow("Registration Charges", IndianCurrencyFormatter.formatInr(quotation.registrationCharges), isDiscount = false))
                if (quotation.hcrpCharges > 0.0) add(PriceRow("HCRP Charges", IndianCurrencyFormatter.formatInr(quotation.hcrpCharges), isDiscount = false))
                if (quotation.hypothecationCharges > 0.0) add(PriceRow("Hypothecation Charge", IndianCurrencyFormatter.formatInr(quotation.hypothecationCharges), isDiscount = false))
                if (quotation.includeRto && quotation.rtoCharges > 0.0) {
                    add(PriceRow("Previously Saved RTO Charge", IndianCurrencyFormatter.formatInr(quotation.rtoCharges), isDiscount = false))
                }
                if (quotation.includeInsurance) {
                    add(PriceRow("Insurance", IndianCurrencyFormatter.formatInr(quotation.insuranceCharges), isDiscount = false))
                }
                if (quotation.includeAccessories && quotation.accessoriesCharges > 0.0) {
                    add(PriceRow("Accessories", IndianCurrencyFormatter.formatInr(quotation.accessoriesCharges), isDiscount = false))
                }
                if (quotation.includeExtendedWarranty && quotation.extendedWarrantyCharges > 0.0) {
                    add(PriceRow("Extended Warranty", IndianCurrencyFormatter.formatInr(quotation.extendedWarrantyCharges), isDiscount = false))
                }
                if (quotation.includeOtherCharges && quotation.otherCharges > 0.0) {
                    add(PriceRow(quotation.otherChargesLabel.ifBlank { "Other Charges" }, IndianCurrencyFormatter.formatInr(quotation.otherCharges), isDiscount = false))
                }
                if (quotation.includeAdditionalCharges && quotation.additionalCharges > 0.0) {
                    add(PriceRow(quotation.additionalChargesLabel.ifBlank { "Additional Charges" }, IndianCurrencyFormatter.formatInr(quotation.additionalCharges), isDiscount = false))
                }
                if (quotation.discountAmount > 0.0) {
                    add(PriceRow("Less: Dealership Discount", "- ${IndianCurrencyFormatter.formatInr(quotation.discountAmount)}", isDiscount = true))
                }
            }

            val rowHeight = 20f
            val tableTop = y
            val altRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
            val rightValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_INK
                textSize = 9.2f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val discountPaint = Paint(rightValuePaint).apply { color = COLOR_GREEN }

            priceRows.forEachIndexed { idx, row ->
                val rTop = y
                val rBottom = y + rowHeight
                if (idx % 2 == 0) {
                    canvas.drawRect(MARGIN, rTop, PAGE_WIDTH - MARGIN, rBottom, altRowPaint)
                }
                canvas.drawText(row.label, MARGIN + 10f, rTop + 13.5f, valuePaint)
                canvas.drawText(row.amount, PAGE_WIDTH - MARGIN - 10f, rTop + 13.5f, if (row.isDiscount) discountPaint else rightValuePaint)
                y = rBottom
            }

            // Final On-Road Quotation Amount Row
            val totalHeight = 28f
            val totalBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY }
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + totalHeight, totalBg)
            val totalLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val totalAmountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FCD34D")
                textSize = 12.5f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("GRAND TOTAL", MARGIN + 10f, y + 18f, totalLabelPaint)
            canvas.drawText(
                IndianCurrencyFormatter.formatInr(quotation.totalOnRoadPrice),
                PAGE_WIDTH - MARGIN - 10f,
                y + 18f,
                totalAmountPaint
            )
            y += totalHeight
            canvas.drawRect(MARGIN, tableTop, PAGE_WIDTH - MARGIN, y, cardStroke)
            y += 12f

            // 5. Optional Finance / Indicative EMI Section (Completely hidden when disabled)
            if (quotation.includeFinance) {
                val emiBoxHeight = 92f
                val emiRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + emiBoxHeight)
                val emiBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EFF6FF") }
                val emiBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#93C5FD")
                    style = Paint.Style.STROKE
                    strokeWidth = 0.9f
                }
                canvas.drawRoundRect(emiRect, 5f, 5f, emiBg)
                canvas.drawRoundRect(emiRect, 5f, 5f, emiBorder)

                canvas.drawText("INDICATIVE FINANCE / EMI SUMMARY", emiRect.left + 10f, y + 15f, sectionHeaderPaint)
                val emiHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_NAVY
                    textSize = 12f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText(
                    "Indicative EMI: ${IndianCurrencyFormatter.formatInr(quotation.calculatedMonthlyEmi)} / mo",
                    emiRect.right - 10f,
                    y + 16f,
                    emiHighlightPaint
                )

                canvas.drawText("Down Payment: ${IndianCurrencyFormatter.formatInr(quotation.downPayment)}", emiRect.left + 10f, y + 32f, valuePaint)
                canvas.drawText("Loan Amount: ${IndianCurrencyFormatter.formatInr(quotation.loanAmount)}", emiRect.left + 220f, y + 32f, valuePaint)
                canvas.drawText("Finance Tenure: ${quotation.tenureMonths} Months", emiRect.left + 10f, y + 46f, valuePaint)
                canvas.drawText("Finance Processing Fee: ${IndianCurrencyFormatter.formatInr(quotation.processingFee)}", emiRect.left + 220f, y + 46f, valuePaint)
                canvas.drawText(
                    "Interest Rate: ${IndianCurrencyFormatter.formatPercent(quotation.interestRateAnnual)} p.a. (Reducing Balance)",
                    emiRect.left + 10f,
                    y + 61f,
                    labelPaint
                )
                canvas.drawText(
                    "* Indicative EMI only. Not a confirmed loan approval or financier offer.",
                    emiRect.left + 10f,
                    y + 76f,
                    noticeText
                )
                y += emiBoxHeight + 12f
            }

            // 6. Terms & Conditions
            val terms = quotation.termsText.ifBlank { dealer.defaultTerms }
            if (terms.isNotBlank() && y < PAGE_HEIGHT - 130f) {
                canvas.drawText("TERMS & CONDITIONS", MARGIN, y + 10f, sectionHeaderPaint)
                y += 16f
                val termLines = terms.lines().flatMap { wrapText(it, labelPaint, contentWidth - 8f) }
                val maxTermsY = PAGE_HEIGHT - 88f
                for (line in termLines) {
                    if (y > maxTermsY) break
                    canvas.drawText(line, MARGIN + 4f, y + 8f, labelPaint)
                    y += 11f
                }
            }

            // 7. Signature & Footer at bottom of A4 page
            val sigY = PAGE_HEIGHT - 56f
            canvas.drawLine(MARGIN, sigY, MARGIN + 165f, sigY, cardStroke)
            canvas.drawLine(PAGE_WIDTH - MARGIN - 165f, sigY, PAGE_WIDTH - MARGIN, sigY, cardStroke)
            canvas.drawText("Customer Acknowledgement", MARGIN, sigY + 11f, labelPaint)
            val sigRightPaint = Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT }
            val authLabel = if (quotation.salespersonName.isNotBlank()) {
                "For ${dealer.showroomName.take(22)} (${quotation.salespersonName.take(16)})"
            } else {
                "For ${dealer.showroomName.take(30)}"
            }
            canvas.drawText(authLabel, PAGE_WIDTH - MARGIN, sigY + 11f, sigRightPaint)

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 7.5f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "SVANAM Motors Quotation • Developer: www.svanamsofts.com • Not a Tax Invoice",
                PAGE_WIDTH / 2f,
                PAGE_HEIGHT - 16f,
                footerPaint
            )

            document.finishPage(page)

            val outFile = LocalMediaStorage.getQuotationPdfFile(context, quotation.quotationNumber)
            outFile.parentFile?.mkdirs()
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
            addDeveloperWebsiteLink(context, outFile)
            Result.success(outFile)
        } catch (e: Exception) {
            // Fallback to pure-Kotlin A4 PDF writer if native PdfDocument is unavailable (e.g., JVM test or OEM issue)
            writePureA4FallbackPdf(context, quotation, dealer)
        } finally {
            loadedBitmaps.forEach { if (!it.isRecycled) it.recycle() }
            try {
                document?.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun writePureA4FallbackPdf(
        context: Context,
        quotation: QuotationEntity,
        dealer: DealerSettingsEntity
    ): Result<File> {
        return try {
            val outFile = LocalMediaStorage.getQuotationPdfFile(context, quotation.quotationNumber)
            outFile.parentFile?.mkdirs()
            val lines = buildList {
                add("${dealer.showroomName} - PRICE QUOTATION (NOT A TAX INVOICE)")
                if (dealer.address.isNotBlank()) add(dealer.address)
                if (dealer.mobile.isNotBlank()) add("Contact: ${dealer.mobile}")
                add("Quotation No: ${quotation.quotationNumber} | Date: ${IndianCurrencyFormatter.formatDate(quotation.quotationDateMillis)}")
                add("----------------------------------------------------------------------")
                add("Customer: ${quotation.snapshotCustomerName} (${quotation.snapshotCustomerMobile})")
                if (quotation.snapshotCustomerAddress.isNotBlank()) add("Address: ${quotation.snapshotCustomerAddress}")
                add("Vehicle: ${quotation.snapshotManufacturer} ${quotation.snapshotModel} - ${quotation.snapshotVariant}")
                add("Colour: ${quotation.snapshotColour} | Type: ${quotation.snapshotVehicleType} (${quotation.snapshotFuelType})")
                add("----------------------------------------------------------------------")
                add("Ex-Showroom Price: Rs. ${quotation.exShowroomPrice.toLong()}")
                if (quotation.roadTax > 0) add("Road Tax: Rs. ${quotation.roadTax.toLong()}")
                if (quotation.registrationCharges > 0) add("Registration Charges: Rs. ${quotation.registrationCharges.toLong()}")
                if (quotation.hcrpCharges > 0) add("HCRP Charges: Rs. ${quotation.hcrpCharges.toLong()}")
                if (quotation.hypothecationCharges > 0) add("Hypothecation Charge: Rs. ${quotation.hypothecationCharges.toLong()}")
                if (quotation.includeRto && quotation.rtoCharges > 0) add("Previously Saved RTO Charge: Rs. ${quotation.rtoCharges.toLong()}")
                if (quotation.includeInsurance) add("Insurance: Rs. ${quotation.insuranceCharges.toLong()}")
                if (quotation.includeAccessories && quotation.accessoriesCharges > 0) add("Accessories: Rs. ${quotation.accessoriesCharges.toLong()}")
                if (quotation.includeExtendedWarranty && quotation.extendedWarrantyCharges > 0) add("Extended Warranty: Rs. ${quotation.extendedWarrantyCharges.toLong()}")
                if (quotation.includeOtherCharges && quotation.otherCharges > 0) add("${quotation.otherChargesLabel}: Rs. ${quotation.otherCharges.toLong()}")
                if (quotation.includeAdditionalCharges && quotation.additionalCharges > 0) add("${quotation.additionalChargesLabel}: Rs. ${quotation.additionalCharges.toLong()}")
                if (quotation.discountAmount > 0) add("Discount: - Rs. ${quotation.discountAmount.toLong()}")
                add("GRAND TOTAL: Rs. ${quotation.totalOnRoadPrice.toLong()}")
                if (quotation.includeFinance) {
                    add("Down Payment: Rs. ${quotation.downPayment.toLong()}")
                    add("Loan Amount: Rs. ${quotation.loanAmount.toLong()}")
                    add("Finance Tenure: ${quotation.tenureMonths} Months")
                    add("Finance Processing Fee: Rs. ${quotation.processingFee.toLong()}")
                    add("Interest Rate: ${quotation.interestRateAnnual}% p.a.")
                    add("Indicative Monthly EMI: Rs. ${quotation.calculatedMonthlyEmi.toLong()}")
                }
                add("----------------------------------------------------------------------")
                add("Developer: www.svanamsofts.com")
            }

            fun pdfEscape(s: String): String = s
                .replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)")
                .replace(Regex("[^\\x20-\\x7E]"), " ")

            val streamBuilder = StringBuilder("BT\n/F1 10 Tf\n")
            var yPos = 795
            lines.forEachIndexed { idx, line ->
                if (idx == 0) {
                    streamBuilder.append("/F2 13 Tf\n1 0 0 1 36 $yPos Tm (${pdfEscape(line)}) Tj\n/F1 10 Tf\n")
                } else {
                    streamBuilder.append("1 0 0 1 36 $yPos Tm (${pdfEscape(line)}) Tj\n")
                }
                yPos -= 18
            }
            streamBuilder.append("ET\n")
            val streamBytes = streamBuilder.toString().toByteArray(Charsets.US_ASCII)

            val objects = listOf(
                "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
                "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
                "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>\nendobj\n",
                "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
                "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n",
                "6 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n${streamBuilder}endstream\nendobj\n"
            )

            val pdf = StringBuilder("%PDF-1.4\n")
            val offsets = mutableListOf<Int>()
            objects.forEach { obj ->
                offsets.add(pdf.length)
                pdf.append(obj)
            }
            val xrefPos = pdf.length
            pdf.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
            offsets.forEach { off ->
                pdf.append(String.format("%010d 00000 n \n", off))
            }
            pdf.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n")

            FileOutputStream(outFile).use { it.write(pdf.toString().toByteArray(Charsets.US_ASCII)) }
            addDeveloperWebsiteLink(context, outFile)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun addDeveloperWebsiteLink(context: Context, pdfFile: File) {
        runCatching {
            PDFBoxResourceLoader.init(context)
            PDDocument.load(pdfFile).use { pdf ->
                val page = pdf.getPage(0)
                val link = PDAnnotationLink().apply {
                    rectangle = PDRectangle(190f, 8f, 215f, 20f)
                    action = PDActionURI().apply { uri = "https://www.svanamsofts.com" }
                    isPrinted = true
                }
                page.annotations = page.annotations.apply { add(link) }
                pdf.save(pdfFile)
            }
        }
    }

    private data class PriceRow(val label: String, val amount: String, val isDiscount: Boolean)

    private fun loadScaledBitmap(path: String, maxSize: Int): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > maxSize * 2 || bounds.outHeight / sample > maxSize * 2) {
                sample *= 2
            }
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (_: Exception) {
            null
        }
    }

    private fun drawBitmapFitCenter(canvas: Canvas, bitmap: Bitmap, target: RectF) {
        val bw = bitmap.width.toFloat()
        val bh = bitmap.height.toFloat()
        if (bw <= 0f || bh <= 0f) return
        val scale = minOf(target.width() / bw, target.height() / bh)
        val drawW = bw * scale
        val drawH = bh * scale
        val left = target.centerX() - drawW / 2f
        val top = target.centerY() - drawH / 2f
        val dest = RectF(left, top, left + drawW, top + drawH)
        canvas.drawBitmap(bitmap, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
