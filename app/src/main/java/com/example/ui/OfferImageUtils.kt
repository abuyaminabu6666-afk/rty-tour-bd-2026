package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object OfferImageUtils {
  private val bitmapCache = LruCache<Int, ImageBitmap>(24)

  suspend fun encodeUriToCompactBase64(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, bounds)
        }
        val maxSide = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxSide / sample > 960) {
          sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        val targetMax = 440f
        val scale = (targetMax / max(decoded.width, decoded.height).coerceAtLeast(1)).coerceAtMost(1f)
        val scaled =
          if (scale < 0.99f) {
            Bitmap.createScaledBitmap(
              decoded,
              (decoded.width * scale).roundToInt().coerceAtLeast(1),
              (decoded.height * scale).roundToInt().coerceAtLeast(1),
              true,
            ).also {
              if (it !== decoded) decoded.recycle()
            }
          } else {
            decoded
          }

        val baos = ByteArrayOutputStream()
        var quality = 78
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        while (baos.size() > 85_000 && quality > 42) {
          baos.reset()
          quality -= 10
          scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        }
        scaled.recycle()

        val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        if (encoded.length <= 145_000) encoded else null
      }.getOrNull()
    }

  fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
    if (base64.isNullOrBlank()) return null
    val key = base64.hashCode()
    bitmapCache.get(key)?.let { return it }
    return runCatching {
      val clean = base64.substringAfter("base64,", base64)
      val bytes = Base64.decode(clean, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()?.also { img ->
        bitmapCache.put(key, img)
      }
    }.getOrNull()
  }
}

@Composable
fun rememberOfferImageBitmap(imageBase64: String?): ImageBitmap? {
  return remember(imageBase64) {
    OfferImageUtils.decodeBase64ToImageBitmap(imageBase64)
  }
}
