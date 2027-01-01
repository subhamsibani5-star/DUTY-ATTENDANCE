package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import kotlin.math.max
import kotlin.math.roundToInt

object PhotoManager {
    private const val MAX_PHOTO_PX = 256
    private const val JPEG_QUALITY = 68
    private const val MAX_BASE64_LENGTH = 150_000

    // In-memory LRU cache so scrolling 1,000+ employee rows stays silky smooth
    private val bitmapCache = LruCache<String, ImageBitmap>(180)

    fun createCameraCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
        val file = File(dir, "emp_capture_${System.currentTimeMillis()}.jpg")
        val authority = "${context.packageName}.fileprovider"
        return FileProvider.getUriForFile(context, authority, file)
    }

    suspend fun encodeUriToBase64Thumbnail(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                // First pass: decode bounds only
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected image."))

                val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
                var sampleSize = 1
                while (maxDim / sampleSize > MAX_PHOTO_PX * 2) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext Result.failure(IllegalStateException("Image could not be decoded."))

                val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                    readExifOrientation(stream)
                } ?: ExifInterface.ORIENTATION_NORMAL

                val rotated = applyExifRotation(rawBitmap, orientation)
                val scaled = scaleDownKeepingRatio(rotated, MAX_PHOTO_PX)

                // Center-crop square thumbnail for crisp circular avatars
                val size = minOf(scaled.width, scaled.height)
                val x = (scaled.width - size) / 2
                val y = (scaled.height - size) / 2
                val square = Bitmap.createBitmap(scaled, x, y, size, size)

                val out = ByteArrayOutputStream()
                var quality = JPEG_QUALITY
                square.compress(Bitmap.CompressFormat.JPEG, quality, out)
                var bytes = out.toByteArray()
                var encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)

                while (encoded.length > MAX_BASE64_LENGTH && quality > 35) {
                    quality -= 10
                    out.reset()
                    square.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    bytes = out.toByteArray()
                    encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                }

                if (square !== scaled) scaled.recycle()
                if (rotated !== rawBitmap && rotated !== scaled) rotated.recycle()
                if (rawBitmap !== rotated) rawBitmap.recycle()

                if (encoded.length > MAX_BASE64_LENGTH) {
                    return@withContext Result.failure(
                        IllegalStateException("Photo is still too large after compression. Please pick another image.")
                    )
                }

                Result.success(encoded)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun getCachedBitmap(cacheKey: String): ImageBitmap? = bitmapCache.get(cacheKey)

    suspend fun decodeBase64ToBitmap(cacheKey: String, base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        bitmapCache.get(cacheKey)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
                val imageBitmap = bmp.asImageBitmap()
                bitmapCache.put(cacheKey, imageBitmap)
                imageBitmap
            } catch (_: Exception) {
                null
            }
        }
    }

    fun invalidateCache(cacheKey: String) {
        bitmapCache.remove(cacheKey)
    }

    private fun readExifOrientation(stream: InputStream): Int = try {
        ExifInterface(stream).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
    } catch (_: Exception) {
        ExifInterface.ORIENTATION_NORMAL
    }

    private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownKeepingRatio(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val w = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }
}
