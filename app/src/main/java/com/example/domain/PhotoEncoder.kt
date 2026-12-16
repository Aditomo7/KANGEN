package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Zero-permission image compression helper paired with Android Photo Picker.
 * Produces compact JPEG data URIs (~25-75 KB, max 150,000 chars) safe for Firestore documents,
 * and decodes them with an in-memory LruCache for butter-smooth LazyColumn scrolling.
 */
object PhotoEncoder {

    const val MAX_DATA_URI_CHARS = 155_000
    private const val MAX_EDGE_PX = 540

    private val decodedCache = LruCache<Int, ImageBitmap>(40)

    suspend fun encodeUriToDataUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.applicationContext.contentResolver

            // 1. Measure dimensions first without allocating full bitmap
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return@withContext null

            var sampleSize = 1
            val longest = max(srcW, srcH)
            while (longest / (sampleSize * 2) >= MAX_EDGE_PX) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val scale = (MAX_EDGE_PX.toFloat() / max(rawBitmap.width, rawBitmap.height).toFloat())
                .coerceAtMost(1f)
            val scaled = if (scale < 0.98f) {
                val w = (rawBitmap.width * scale).roundToInt().coerceAtLeast(1)
                val h = (rawBitmap.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(rawBitmap, w, h, true).also {
                    if (it !== rawBitmap) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            val out = ByteArrayOutputStream()
            var quality = 70
            var result: String? = null
            while (quality >= 38) {
                out.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                val candidate = "data:image/jpeg;base64,$b64"
                if (candidate.length <= MAX_DATA_URI_CHARS) {
                    result = candidate
                    break
                }
                quality -= 8
            }
            scaled.recycle()
            result
        } catch (_: Exception) {
            null
        }
    }

    fun decodeDataUri(dataUri: String?): ImageBitmap? {
        if (dataUri.isNullOrBlank()) return null
        val key = dataUri.hashCode()
        decodedCache.get(key)?.let { return it }
        return try {
            val base64Part = dataUri.substringAfter("base64,", dataUri)
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val img = bmp.asImageBitmap()
            decodedCache.put(key, img)
            img
        } catch (_: Exception) {
            null
        }
    }
}
