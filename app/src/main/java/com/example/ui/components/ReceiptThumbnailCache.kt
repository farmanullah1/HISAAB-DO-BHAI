package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Memory-bounded in-process cache for receipt thumbnails decoded off the main thread.
 * Uses bounds-first downsampling so small images stay crisp and large photos consume minimal RAM.
 */
object ReceiptThumbnailCache {
    private const val MAX_CACHE_BYTES = 4 * 1024 * 1024 // 4 MiB ceiling

    private val cache = object : LruCache<String, ImageBitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return (value.width * value.height * 2).coerceAtLeast(1024)
        }
    }

    /**
     * Loads and caches a downsampled [ImageBitmap] for [file] on [Dispatchers.IO].
     * Cache keys include file length and lastModified so replaced receipts invalidate cleanly.
     */
    suspend fun loadThumbnail(file: File, targetPx: Int = 160): ImageBitmap? {
        if (!file.exists() || !file.isFile) return null
        val key = "${file.absolutePath}:${file.length()}:${file.lastModified()}:$targetPx"
        cache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

                val sampleSize = calculateInSampleSize(
                    rawWidth = bounds.outWidth,
                    rawHeight = bounds.outHeight,
                    reqSize = targetPx.coerceAtLeast(32)
                )
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                    ?.asImageBitmap()
                    ?.also { decoded -> cache.put(key, decoded) }
            }.getOrNull()
        }
    }

    internal fun calculateInSampleSize(rawWidth: Int, rawHeight: Int, reqSize: Int): Int {
        var inSampleSize = 1
        if (rawHeight > reqSize || rawWidth > reqSize) {
            val halfHeight = rawHeight / 2
            val halfWidth = rawWidth / 2
            while ((halfHeight / inSampleSize) >= reqSize && (halfWidth / inSampleSize) >= reqSize) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    fun clear() {
        cache.evictAll()
    }
}
