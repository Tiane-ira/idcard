package com.example.demoapp.idphoto.segmentation

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class SelfieSegmenter {

    private val segmenter = Segmentation.getClient(
        SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .build()
    )

    suspend fun segment(bitmap: Bitmap): Bitmap {
        val inputImage = InputImage.fromBitmap(bitmap, 0)

        val segmentationMask = suspendCancellableCoroutine<com.google.mlkit.vision.segmentation.SegmentationMask> { cont ->
            segmenter.process(inputImage)
                .addOnSuccessListener { result ->
                    cont.resume(result)
                }
                .addOnFailureListener { e ->
                    cont.resumeWithException(e)
                }
        }

        return applyMask(bitmap, segmentationMask)
    }

    private fun applyMask(original: Bitmap, mask: com.google.mlkit.vision.segmentation.SegmentationMask): Bitmap {
        val width = original.width
        val height = original.height
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        val pixels = IntArray(width * height)
        original.getPixels(pixels, 0, width, 0, 0, width, height)

        val buffer = mask.buffer
        buffer.rewind()
        buffer.order(ByteOrder.LITTLE_ENDIAN)

        val maskWidth = mask.width
        val maskHeight = mask.height

        for (y in 0 until height) {
            for (x in 0 until width) {
                val maskX = (x.toFloat() / width * maskWidth).toInt().coerceIn(0, maskWidth - 1)
                val maskY = (y.toFloat() / height * maskHeight).toInt().coerceIn(0, maskHeight - 1)
                val maskIndex = maskY * maskWidth + maskX
                buffer.position(maskIndex * 4)
                val confidence = buffer.float
                val alpha = (confidence * 255).toInt().coerceIn(0, 255)
                val pixelIndex = y * width + x
                pixels[pixelIndex] = (pixels[pixelIndex] and 0x00FFFFFF) or (alpha shl 24)
            }
        }

        result.setPixels(pixels, 0, width, 0, 0, width, height)
        return result
    }

    fun close() {
        segmenter.close()
    }
}
