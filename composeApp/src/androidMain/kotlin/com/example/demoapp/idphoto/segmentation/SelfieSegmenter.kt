package com.example.demoapp.idphoto.segmentation

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.SelfieSegmenterOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.nio.ByteBuffer
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class SelfieSegmenter {

    private val segmenter = Segmentation.getClient(
        SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .enableRawSizeMask()
            .build()
    )

    suspend fun segment(bitmap: Bitmap): Bitmap {
        val inputImage = InputImage.fromBitmap(bitmap, 0)

        val mask = suspendCancellableCoroutine<ByteBuffer> { cont ->
            segmenter.process(inputImage)
                .addOnSuccessListener { result ->
                    cont.resume(result.buffer)
                }
                .addOnFailureListener { e ->
                    cont.resumeWithException(e)
                }
        }

        return applyMask(bitmap, mask)
    }

    private fun applyMask(original: Bitmap, mask: ByteBuffer): Bitmap {
        val width = original.width
        val height = original.height
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        val pixels = IntArray(width * height)
        original.getPixels(pixels, 0, width, 0, 0, width, height)

        mask.rewind()
        for (i in pixels.indices) {
            val confidence = mask.float
            val alpha = (confidence * 255).toInt().coerceIn(0, 255)
            pixels[i] = (pixels[i] and 0x00FFFFFF) or (alpha shl 24)
        }

        result.setPixels(pixels, 0, width, 0, 0, width, height)
        return result
    }

    fun close() {
        segmenter.close()
    }
}
