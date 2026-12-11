package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import java.io.ByteArrayOutputStream

object ImageBrandingHelper {
  private val ALLOWED_MIME_PREFIXES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")

  fun processPickedImageToBase64(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int,
    maxBase64Chars: Int,
  ): Result<String> {
    return runCatching {
      val mime = context.contentResolver.getType(uri)?.lowercase()
      if (mime != null && !ALLOWED_MIME_PREFIXES.contains(mime)) {
        throw IllegalArgumentException("Unsupported image format ($mime). Use JPG, PNG, or WebP.")
      }

      val bytes =
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
          ?: throw IllegalArgumentException("Unable to read selected image.")
      if (bytes.isEmpty()) throw IllegalArgumentException("Selected image file is empty.")

      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        throw IllegalArgumentException("Invalid image file.")
      }

      var sampleSize = 1
      while (bounds.outWidth / sampleSize > maxDimensionPx * 2 ||
        bounds.outHeight / sampleSize > maxDimensionPx * 2
      ) {
        sampleSize *= 2
      }

      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded =
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
          ?: throw IllegalArgumentException("Could not decode image.")

      val ratio =
        minOf(
          maxDimensionPx.toFloat() / decoded.width.toFloat(),
          maxDimensionPx.toFloat() / decoded.height.toFloat(),
          1f,
        )
      val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
      val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
      val scaled =
        if (targetW != decoded.width || targetH != decoded.height) {
          Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        } else {
          decoded
        }

      var encoded: String? = null
      for (quality in listOf(84, 72, 58, 44, 32)) {
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        if (b64.length <= maxBase64Chars) {
          encoded = b64
          break
        }
      }
      if (scaled !== decoded) scaled.recycle()
      decoded.recycle()

      encoded
        ?: throw IllegalArgumentException(
          "Image is too complex even after compression. Please pick a smaller image."
        )
    }
  }

  fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
    if (base64.isNullOrBlank()) return null
    return runCatching {
      val clean = base64.substringAfter("base64,", base64)
      val raw = Base64.decode(clean, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(raw, 0, raw.size)?.asImageBitmap()
    }.getOrNull()
  }
}

@Composable
fun AcademyLogoImage(
  logoBase64: String?,
  contentDescription: String,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
) {
  val customBitmap = remember(logoBase64) { ImageBrandingHelper.decodeBase64ToImageBitmap(logoBase64) }
  if (customBitmap != null) {
    Image(
      bitmap = customBitmap,
      contentDescription = contentDescription,
      modifier = modifier,
      contentScale = contentScale,
    )
  } else {
    Image(
      painter = painterResource(id = R.drawable.img_academy_crest_1796964216689),
      contentDescription = contentDescription,
      modifier = modifier,
      contentScale = contentScale,
    )
  }
}

@Composable
fun AcademySplashBackgroundImage(
  splashBgBase64: String?,
  contentDescription: String,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
) {
  val customBitmap = remember(splashBgBase64) { ImageBrandingHelper.decodeBase64ToImageBitmap(splashBgBase64) }
  if (customBitmap != null) {
    Image(
      bitmap = customBitmap,
      contentDescription = contentDescription,
      modifier = modifier,
      contentScale = contentScale,
    )
  } else {
    Image(
      painter = painterResource(id = R.drawable.img_dojo_hero_1796964217862),
      contentDescription = contentDescription,
      modifier = modifier,
      contentScale = contentScale,
    )
  }
}
