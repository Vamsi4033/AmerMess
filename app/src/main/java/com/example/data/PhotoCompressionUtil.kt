package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private const val PHOTO_UTIL_TAG = "PhotoCompressionUtil"
const val MAX_BASE64_PHOTO_DATA_LENGTH = 390_000
const val MAX_HTTPS_PHOTO_URL_LENGTH = 2048

fun resolvePhotoSource(photoData: String?, photoUrl: String?): String {
  val cleanData = photoData?.trim().orEmpty()
  if (cleanData.isNotEmpty()) return cleanData
  return photoUrl?.trim().orEmpty()
}

fun shortHttpsUrlOrEmpty(url: String?): String {
  val trimmed = url?.trim().orEmpty()
  return if (trimmed.startsWith("https://", ignoreCase = true) && trimmed.length <= MAX_HTTPS_PHOTO_URL_LENGTH) {
    trimmed
  } else {
    ""
  }
}

fun toCoilImageModel(photoSource: String): Any? {
  val clean = photoSource.trim()
  if (clean.isEmpty()) return null
  if (!clean.startsWith("data:image/", ignoreCase = true)) {
    return clean
  }
  val base64MarkerIdx = clean.indexOf("base64,", ignoreCase = true)
  if (base64MarkerIdx < 0) return null
  val base64Payload = clean.substring(base64MarkerIdx + 7).trim()
  if (base64Payload.isEmpty()) return null
  return try {
    Base64.decode(base64Payload, Base64.DEFAULT)
  } catch (_: IllegalArgumentException) {
    null
  }
}

suspend fun compressPhotoUriToDataUri(
  context: Context?,
  photoUri: Uri,
  maxDim: Int = 256,
  initialQuality: Int = 70,
  maxBase64DataUriLength: Int = MAX_BASE64_PHOTO_DATA_LENGTH,
): String? = withContext(Dispatchers.IO) {
  val resolver = context?.contentResolver ?: return@withContext null
  var finalBitmap: Bitmap? = null
  try {
    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(photoUri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, boundsOptions)
    }
    val origWidth = boundsOptions.outWidth
    val origHeight = boundsOptions.outHeight
    if (origWidth <= 0 || origHeight <= 0) return@withContext null

    var sampleSize = 1
    while (origWidth / sampleSize > maxDim * 2 || origHeight / sampleSize > maxDim * 2) {
      sampleSize *= 2
    }

    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded = resolver.openInputStream(photoUri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, decodeOptions)
    } ?: return@withContext null

    val rotationDegrees = try {
      resolver.openInputStream(photoUri)?.use { stream ->
        val exif = ExifInterface(stream)
        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
          ExifInterface.ORIENTATION_ROTATE_90 -> 90f
          ExifInterface.ORIENTATION_ROTATE_180 -> 180f
          ExifInterface.ORIENTATION_ROTATE_270 -> 270f
          else -> 0f
        }
      } ?: 0f
    } catch (_: Exception) {
      0f
    }

    val orientedBitmap = if (rotationDegrees != 0f) {
      val matrix = Matrix().apply { postRotate(rotationDegrees) }
      val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
      if (rotated !== decoded) decoded.recycle()
      rotated
    } else {
      decoded
    }

    finalBitmap = if (orientedBitmap.width > maxDim || orientedBitmap.height > maxDim) {
      val ratio = minOf(
        maxDim.toFloat() / orientedBitmap.width,
        maxDim.toFloat() / orientedBitmap.height,
      )
      val targetW = (orientedBitmap.width * ratio).toInt().coerceAtLeast(1)
      val targetH = (orientedBitmap.height * ratio).toInt().coerceAtLeast(1)
      val scaled = Bitmap.createScaledBitmap(orientedBitmap, targetW, targetH, true)
      if (scaled !== orientedBitmap) orientedBitmap.recycle()
      scaled
    } else {
      orientedBitmap
    }

    val qualitySteps = listOf(initialQuality, 55, 40, 25)
      .map { it.coerceIn(10, 100) }
      .distinct()

    for (quality in qualitySteps) {
      val out = ByteArrayOutputStream()
      finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
      val bytes = out.toByteArray()
      if (bytes.isEmpty()) continue
      val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
      val dataUri = "data:image/jpeg;base64,$encoded"
      if (dataUri.length <= maxBase64DataUriLength) {
        return@withContext dataUri
      }
    }
    null
  } catch (e: CancellationException) {
    throw e
  } catch (e: Throwable) {
    Log.w(PHOTO_UTIL_TAG, "Failed to compress image URI to Base64 data URI", e)
    null
  } finally {
    finalBitmap?.recycle()
  }
}
