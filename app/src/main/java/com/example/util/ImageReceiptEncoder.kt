package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream

data class EncodedReceipt(
    val base64: String,
    val mimeType: String,
    val sizeBytes: Long,
    val previewBitmap: ImageBitmap
)

object ImageReceiptEncoder {

    private const val MAX_DIMENSION = 960
    private const val MAX_BYTES = 180_000 // safely below 260 KB rule cap & 1 MB Firestore doc limit

    fun encodeUri(context: Context, uri: Uri): Result<EncodedReceipt> = runCatching {
        val resolver = context.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: error("Unable to open selected image.")

        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > MAX_DIMENSION * 2 ||
            boundsOpts.outHeight / sampleSize > MAX_DIMENSION * 2
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: error("Unable to decode payment screenshot.")

        val scaled = scaleDown(decoded, MAX_DIMENSION)
        val out = ByteArrayOutputStream()
        var quality = 78
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        while (out.size() > MAX_BYTES && quality > 28) {
            out.reset()
            quality -= 10
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
        val bytes = out.toByteArray()
        require(bytes.isNotEmpty() && bytes.size <= 250_000) {
            "Selected image is too large. Please pick a smaller screenshot."
        }
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        EncodedReceipt(
            base64 = b64,
            mimeType = "image/jpeg",
            sizeBytes = bytes.size.toLong(),
            previewBitmap = scaled.asImageBitmap()
        )
    }

    fun decodeToImageBitmap(base64: String): ImageBitmap? = try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = maxOf(width, height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
