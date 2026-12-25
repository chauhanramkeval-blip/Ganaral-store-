package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Persists user-selected or camera-captured product images safely inside
 * internal app storage (`filesDir/product_images/`) as compact JPEGs so they
 * remain readable across restarts without needing broad storage permissions.
 */
object ProductImageHelper {

    private const val DIR_NAME = "product_images"
    private const val CAPTURE_CACHE_DIR = "product_captures"
    private const val MAX_DIM_PX = 800
    private const val JPEG_QUALITY = 85

    fun imagesDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun createTempCameraUri(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, CAPTURE_CACHE_DIR).apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    suspend fun saveFromUri(context: Context, sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            // Decode bounds first to avoid OOM on large camera photos.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext copyRawFallback(context, sourceUri)
            }

            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIM_PX)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return@withContext copyRawFallback(context, sourceUri)

            val rotation = readExifRotation(context, sourceUri)
            val oriented = rotateIfNeeded(decoded, rotation)
            val scaled = scaleDownIfNeeded(oriented, MAX_DIM_PX)
            val savedPath = writeJpeg(context, scaled)

            if (scaled !== oriented && !oriented.isRecycled) oriented.recycle()
            if (oriented !== decoded && !decoded.isRecycled) decoded.recycle()
            if (!scaled.isRecycled) scaled.recycle()

            savedPath
        } catch (_: Exception) {
            copyRawFallback(context, sourceUri)
        }
    }

    suspend fun saveFromCameraFile(context: Context, tempFile: File): String? = withContext(Dispatchers.IO) {
        try {
            if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
            val path = saveFromUri(context, Uri.fromFile(tempFile))
            tempFile.delete()
            path
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveFromBitmap(context: Context, bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        try {
            val scaled = scaleDownIfNeeded(bitmap, MAX_DIM_PX)
            val path = writeJpeg(context, scaled)
            if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
            path
        } catch (_: Exception) {
            null
        }
    }

    fun deleteManagedImage(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val dir = imagesDir(context).canonicalPath
            val file = File(path)
            if (file.canonicalPath.startsWith(dir) && file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {
        }
    }

    private fun copyRawFallback(context: Context, sourceUri: Uri): String? {
        return try {
            val dest = File(imagesDir(context), "prod_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            } ?: return null
            if (dest.length() > 0L) dest.absolutePath else {
                dest.delete()
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun writeJpeg(context: Context, bitmap: Bitmap): String {
        val dest = File(imagesDir(context), "prod_${System.currentTimeMillis()}.jpg")
        FileOutputStream(dest).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        }
        return dest.absolutePath
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        while (largest / inSampleSize > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun readExifRotation(context: Context, uri: Uri): Int {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return 0
            input.use { stream ->
                when (ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            }
        } catch (_: Exception) {
            0
        }
    }

    private fun rotateIfNeeded(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
