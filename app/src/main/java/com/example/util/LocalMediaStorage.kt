package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object LocalMediaStorage {

    private fun photosDir(context: Context): File {
        return File(context.filesDir, "photos").apply { mkdirs() }
    }

    private fun quotationsDir(context: Context): File {
        return File(context.filesDir, "quotations").apply { mkdirs() }
    }

    fun createTempCameraUri(context: Context): Pair<Uri, File> {
        val tempDir = File(context.cacheDir, "camera_temp").apply { mkdirs() }
        val file = File(tempDir, "cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to file
    }

    fun getQuotationPdfFile(context: Context, quotationNumber: String): File {
        val sanitized = quotationNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return File(quotationsDir(context), "${sanitized}.pdf")
    }

    /**
     * Copies and downscales an image from a content URI or temporary file into internal app storage
     * so it remains available offline and consumes modest memory on ordinary phones.
     */
    fun saveOptimizedImageFromUri(
        context: Context,
        sourceUri: Uri,
        prefix: String,
        maxDimensionPx: Int = 1280
    ): String? {
        return try {
            val bytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: return null
            saveOptimizedBytes(context, bytes, prefix, maxDimensionPx)
        } catch (_: Exception) {
            null
        }
    }

    fun saveOptimizedImageFromFile(
        context: Context,
        sourceFile: File,
        prefix: String,
        maxDimensionPx: Int = 1280
    ): String? {
        return try {
            if (!sourceFile.exists()) return null
            val bytes = sourceFile.readBytes()
            saveOptimizedBytes(context, bytes, prefix, maxDimensionPx)
        } catch (_: Exception) {
            null
        }
    }

    private fun saveOptimizedBytes(
        context: Context,
        bytes: ByteArray,
        prefix: String,
        maxDimensionPx: Int
    ): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var inSampleSize = 1
        while (bounds.outWidth / inSampleSize > maxDimensionPx * 2 ||
            bounds.outHeight / inSampleSize > maxDimensionPx * 2
        ) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null

        val scale = minOf(
            1f,
            maxDimensionPx.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
        )
        val finalBitmap = if (scale < 1f) {
            val matrix = Matrix().apply { postScale(scale, scale) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it != decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val destFile = File(photosDir(context), "${prefix}_${UUID.randomUUID().toString().take(8)}.jpg")
        FileOutputStream(destFile).use { out ->
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        finalBitmap.recycle()
        return destFile.absolutePath
    }

    fun deleteLocalFileIfInternal(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            if (file.exists() && file.absolutePath.startsWith(context.filesDir.absolutePath)) {
                file.delete()
            }
        } catch (_: Exception) {
        }
    }

    fun listAllInternalMediaFiles(context: Context): List<File> {
        return photosDir(context).listFiles()?.filter { it.isFile } ?: emptyList()
    }
}
