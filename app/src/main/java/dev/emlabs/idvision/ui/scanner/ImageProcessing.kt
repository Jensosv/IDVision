package dev.emlabs.idvision.ui.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import androidx.annotation.WorkerThread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import androidx.core.graphics.scale

private const val ID_CARD_ASPECT_RATIO = 1.586f
private const val MAX_IMAGE_DIMENSION = 2048

suspend fun rotateBitmapClockwise(source: Bitmap): Bitmap =
    withContext(Dispatchers.Default) {
        rotateBitmap(source, 90f)
    }

suspend fun compressBitmapToJpeg(bitmap: Bitmap, quality: Int = 90): ByteArray =
    withContext(Dispatchers.Default) {
        compressToJpegBytes(bitmap, quality)
    }

suspend fun loadBitmapFromGalleryUri(context: Context, uri: Uri): Bitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val largest = max(info.size.width, info.size.height)
                    if (largest > MAX_IMAGE_DIMENSION) {
                        val scale = MAX_IMAGE_DIMENSION.toFloat() / largest.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).roundToInt().coerceAtLeast(1),
                            (info.size.height * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }?.let { downscaleIfNeeded(it, MAX_IMAGE_DIMENSION) }
            }
            decoded
        }.getOrNull()
    }

@WorkerThread
internal fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
    if (degrees == 0f) return source
    val matrix = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}

@WorkerThread
internal fun cropToViewfinderCutout(
    source: Bitmap,
    previewAspectRatio: Float?,
    normalizedCutout: RectF?
): Bitmap {
    // 1. Center-crop the sensor frame to match PreviewView's FILL_CENTER visible area
    val visibleFrame = if (previewAspectRatio != null && previewAspectRatio > 0f) {
        centerCropToAspectRatio(source, previewAspectRatio)
    } else {
        source
    }

    // 2. Crop to the exact normalized cutout rectangle drawn by DocumentFrameOverlay
    val cropped = if (normalizedCutout != null && normalizedCutout.width() > 0f && normalizedCutout.height() > 0f) {
        val left = (normalizedCutout.left.coerceIn(0f, 1f) * visibleFrame.width).roundToInt()
            .coerceIn(0, (visibleFrame.width - 1).coerceAtLeast(0))
        val top = (normalizedCutout.top.coerceIn(0f, 1f) * visibleFrame.height).roundToInt()
            .coerceIn(0, (visibleFrame.height - 1).coerceAtLeast(0))
        val width = (normalizedCutout.width() * visibleFrame.width).roundToInt()
            .coerceIn(1, visibleFrame.width - left)
        val height = (normalizedCutout.height() * visibleFrame.height).roundToInt()
            .coerceIn(1, visibleFrame.height - top)

        Bitmap.createBitmap(visibleFrame, left, top, width, height)
    } else {
        centerCropToAspectRatio(visibleFrame, ID_CARD_ASPECT_RATIO)
    }

    return downscaleIfNeeded(cropped, MAX_IMAGE_DIMENSION)
}

@WorkerThread
private fun centerCropToAspectRatio(source: Bitmap, targetAspectRatio: Float): Bitmap {
    val srcRatio = source.width.toFloat() / source.height.toFloat()
    return if (srcRatio > targetAspectRatio) {
        val targetWidth = (source.height * targetAspectRatio).roundToInt().coerceIn(1, source.width)
        val x = ((source.width - targetWidth) / 2).coerceAtLeast(0)
        Bitmap.createBitmap(source, x, 0, targetWidth, source.height)
    } else {
        val targetHeight = (source.width / targetAspectRatio).roundToInt().coerceIn(1, source.height)
        val y = ((source.height - targetHeight) / 2).coerceAtLeast(0)
        Bitmap.createBitmap(source, 0, y, source.width, targetHeight)
    }
}

@WorkerThread
internal fun downscaleIfNeeded(source: Bitmap, maxDimension: Int): Bitmap {
    val largest = max(source.width, source.height)
    if (largest <= maxDimension) return source
    val scale = maxDimension.toFloat() / largest.toFloat()
    val targetWidth = (source.width * scale).roundToInt().coerceAtLeast(1)
    val targetHeight = (source.height * scale).roundToInt().coerceAtLeast(1)
    return source.scale(targetWidth, targetHeight)
}

@WorkerThread
private fun compressToJpegBytes(bitmap: Bitmap, quality: Int): ByteArray =
    ByteArrayOutputStream().use { stream ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
        stream.toByteArray()
    }
