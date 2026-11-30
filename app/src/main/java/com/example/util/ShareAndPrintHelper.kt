package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URLEncoder

object ShareAndPrintHelper {

    fun getShareUri(context: Context, pdfFile: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
    }

    fun sharePdf(
        context: Context,
        pdfFile: File,
        customerName: String,
        quotationNumber: String,
        preferWhatsApp: Boolean = false
    ): Result<Unit> {
        return try {
            if (!pdfFile.exists()) {
                return Result.failure(IllegalStateException("Quotation PDF file not found. Please regenerate."))
            }
            val uri = getShareUri(context, pdfFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Price Quotation $quotationNumber")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Dear $customerName, please find attached your Two-Wheeler Price Quotation ($quotationNumber)."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            if (preferWhatsApp) {
                val pm = context.packageManager
                val waPackage = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
                    runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
                }
                if (waPackage != null) {
                    shareIntent.setPackage(waPackage)
                    context.startActivity(shareIntent)
                    return Result.success(Unit)
                }
            }

            val chooser = Intent.createChooser(shareIntent, "Share Quotation PDF")
            context.startActivity(chooser)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openWhatsAppFollowUpMessage(
        context: Context,
        mobile: String,
        message: String
    ): Result<Unit> {
        return try {
            val normalized = IndianCurrencyFormatter.normalizeIndianMobile(mobile)
            if (normalized.length != 10) {
                return Result.failure(IllegalArgumentException("Valid 10-digit mobile number required for WhatsApp."))
            }
            val encodedMsg = URLEncoder.encode(message, "UTF-8")
            val uri = Uri.parse("https://wa.me/91$normalized?text=$encodedMsg")
            val intent = Intent(Intent.ACTION_VIEW, uri)
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun dialNumber(context: Context, mobile: String): Result<Unit> {
        return try {
            val digits = mobile.filter { it.isDigit() || it == '+' }
            if (digits.isBlank()) {
                return Result.failure(IllegalArgumentException("No phone number available."))
            }
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits"))
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun printPdf(activity: Activity?, pdfFile: File, jobName: String): Result<Unit> {
        if (activity == null) {
            return Result.failure(IllegalStateException("Printing requires an active screen context."))
        }
        if (!pdfFile.exists()) {
            return Result.failure(IllegalStateException("Quotation PDF file not found. Please regenerate."))
        }
        return try {
            val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                ?: return Result.failure(IllegalStateException("Print service is unavailable on this device."))

            val adapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes?,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder(pdfFile.name)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor?,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                        return
                    }
                    if (destination == null) {
                        callback.onWriteFailed("Invalid print destination")
                        return
                    }
                    try {
                        FileInputStream(pdfFile).use { input ->
                            FileOutputStream(destination.fileDescriptor).use { output ->
                                input.copyTo(output)
                            }
                        }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.message ?: "Failed to write PDF to printer")
                    }
                }
            }

            val attributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .build()

            printManager.print(jobName, adapter, attributes)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
