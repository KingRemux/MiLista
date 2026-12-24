package com.milista.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Caché liviana en memoria para miniaturas locales de productos sin librerías externas.
 */
private object ThumbnailCache {
    private const val MAX_CACHE_BYTES = 16 * 1024 * 1024 // 16 MB
    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }
}

/**
 * Muestra la miniatura de un producto desde una ruta interna o una URI temporal.
 * Si no hay imagen, muestra un ícono minimalista acorde al tema.
 */
@Composable
fun ItemThumbnail(
    imagePath: String? = null,
    imageUri: Uri? = null,
    contentDescription: String?,
    size: Dp = 54.dp,
    shape: Shape = RoundedCornerShape(16.dp),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cacheKey = imageUri?.toString() ?: imagePath

    val bitmap by produceState<ImageBitmap?>(initialValue = null, cacheKey) {
        if (cacheKey.isNullOrBlank()) {
            value = null
            return@produceState
        }
        ThumbnailCache.get(cacheKey)?.let {
            value = it.asImageBitmap()
            return@produceState
        }
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                if (imageUri != null) {
                    decodeSampledFromUri(context.contentResolver, imageUri, 256)
                } else {
                    val file = File(imagePath!!)
                    if (file.exists()) decodeSampledFromFile(file, 256) else null
                }
            }.getOrNull()
        }
        if (decoded != null) {
            ThumbnailCache.put(cacheKey, decoded)
            value = decoded.asImageBitmap()
        } else {
            value = null
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        val current = bitmap
        if (current != null) {
            Image(
                bitmap = current,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.ShoppingBag,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(size * 0.45f)
            )
        }
    }
}

private fun decodeSampledFromFile(file: File, reqSize: Int): Bitmap? {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, opts)
    opts.inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, reqSize)
    opts.inJustDecodeBounds = false
    return BitmapFactory.decodeFile(file.absolutePath, opts)
}

private fun decodeSampledFromUri(
    resolver: android.content.ContentResolver,
    uri: Uri,
    reqSize: Int
): Bitmap? {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    opts.inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, reqSize)
    opts.inJustDecodeBounds = false
    return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
}

private fun calculateInSampleSize(width: Int, height: Int, reqSize: Int): Int {
    var sampleSize = 1
    if (width > reqSize || height > reqSize) {
        val halfW = width / 2
        val halfH = height / 2
        while ((halfW / sampleSize) >= reqSize && (halfH / sampleSize) >= reqSize) {
            sampleSize *= 2
        }
    }
    return sampleSize.coerceAtLeast(1)
}
