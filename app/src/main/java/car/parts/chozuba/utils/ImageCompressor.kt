
package car.parts.chozuba.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import java.io.ByteArrayOutputStream
import androidx.core.graphics.scale
import java.io.ByteArrayInputStream

// uses webp format compression to reduce file size
object ImageCompressor {


    fun compress(
        context: Context,
        uri: Uri,
        maxSizeBytes: Int = 200 * 1024,
        maxDimension: Int = 1200
    ): ByteArray {

        // Read the selected image only once.
        val imageData = context.contentResolver
            .openInputStream(uri)
            ?.use { it.readBytes() }
            ?: throw Exception("Unable to read selected image.")

        // Read image dimensions.
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        BitmapFactory.decodeStream(
            ByteArrayInputStream(imageData),
            null,
            bounds
        )

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw Exception("Invalid or unsupported image.")
        }

        // Decode large images efficiently.
        var sampleSize = 1

        while (
            bounds.outWidth / sampleSize > maxDimension * 2 ||
            bounds.outHeight / sampleSize > maxDimension * 2
        ) {
            sampleSize *= 2
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }

        var bitmap = BitmapFactory.decodeStream(
            ByteArrayInputStream(imageData),
            null,
            options
        ) ?: throw Exception("Unable to decode selected image.")

        // Resize while preserving aspect ratio.
        val scale = minOf(
            1f,
            maxDimension.toFloat() /
                    maxOf(bitmap.width, bitmap.height)
        )

        if (scale < 1f) {
            val resized = bitmap.scale(
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1)
            )

            bitmap.recycle()
            bitmap = resized
        }

        // Choose WebP encoding.
        val format = if (Build.VERSION.SDK_INT >= 30) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

        var quality = 85

        while (true) {
            val output = ByteArrayOutputStream()

            bitmap.compress(format, quality, output)

            val compressedBytes = output.toByteArray()

            if (compressedBytes.size <= maxSizeBytes) {
                bitmap.recycle()
                return compressedBytes
            }

            if (quality > 40) {
                quality -= 5
                continue
            }

            if (maxOf(bitmap.width, bitmap.height) <= 320) {
                bitmap.recycle()
                return compressedBytes
            }

            val smaller = bitmap.scale(
                (bitmap.width * 0.85f).toInt().coerceAtLeast(1),
                (bitmap.height * 0.85f).toInt().coerceAtLeast(1)
            )

            bitmap.recycle()
            bitmap = smaller
            quality = 80
        }
    }
}
