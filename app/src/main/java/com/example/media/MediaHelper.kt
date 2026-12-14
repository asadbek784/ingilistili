package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.camera.core.ImageProxy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class LoadedPdfInfo(
    val materialId: String,
    val title: String,
    val localPath: String,
    val pageCount: Int
)

object MediaHelper {

    private const val MAX_DIM = 1280
    private const val MAX_PDF_INLINE_BYTES = 15 * 1024 * 1024 // Stay well under 20MB Gemini limit

    suspend fun loadScaledBitmapFromUri(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
            decodeScaledBitmap(bytes)
        } catch (_: Exception) {
            null
        }
    }

    fun decodeScaledBitmap(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_DIM || bounds.outHeight / sampleSize > MAX_DIM) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        return scaleDownIfNeeded(decoded)
    }

    fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
        return try {
            val bitmap = image.toBitmap()
            val rotation = image.imageInfo.rotationDegrees
            val rotated = if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            } else {
                bitmap
            }
            scaleDownIfNeeded(rotated)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= MAX_DIM) return bitmap
        val ratio = MAX_DIM.toFloat() / maxSide
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    fun bitmapToJpegBytes(bitmap: Bitmap, quality: Int = 82): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }

    suspend fun copyPdfToAppStorage(context: Context, uri: Uri): LoadedPdfInfo? = withContext(Dispatchers.IO) {
        try {
            val materialsDir = File(context.filesDir, "materials").apply { mkdirs() }
            val materialId = "pdf_${UUID.randomUUID().toString().take(8)}"
            val destFile = File(materialsDir, "$materialId.pdf")
            val title = queryDisplayName(context, uri) ?: "Darslik.pdf"

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            val pages = getPdfPageCount(destFile)
            LoadedPdfInfo(
                materialId = materialId,
                title = title,
                localPath = destFile.absolutePath,
                pageCount = pages.coerceAtLeast(1)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }

    fun getPdfPageCount(file: File): Int {
        if (!file.exists()) return 0
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        } catch (_: Exception) {
            1
        }
    }

    suspend fun renderPdfPageBitmap(filePath: String, pageIndexZeroBased: Int): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount == 0) return@withContext null
                    val safeIdx = pageIndexZeroBased.coerceIn(0, renderer.pageCount - 1)
                    renderer.openPage(safeIdx).use { page ->
                        val targetWidth = 1080
                        val ratio = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                        val targetHeight = (page.height * ratio).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun readPdfBytesIfWithinLimit(filePath: String): ByteArray? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists() || file.length() > MAX_PDF_INLINE_BYTES) return@withContext null
        try {
            file.readBytes()
        } catch (_: Exception) {
            null
        }
    }
}
