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
            .enableRawSizeMask()
            .build()
    )

    suspend fun segment(bitmap: Bitmap): Bitmap {
        // 缩小图片加速处理，mask 结果映射回原图尺寸
        val maxSide = 1024
        val scale = maxSide.toFloat() / maxOf(bitmap.width, bitmap.height)
        val smallBitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt(),
                (bitmap.height * scale).toInt(),
                true
            )
        } else {
            bitmap
        }

        val inputImage = InputImage.fromBitmap(smallBitmap, 0)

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

        // 读取 mask 数据到浮点数组
        val maskData = FloatArray(maskWidth * maskHeight)
        for (i in maskData.indices) {
            maskData[i] = buffer.float
        }

        // 预处理：阈值去噪 + 多次模糊平滑毛刺
        for (i in maskData.indices) {
            maskData[i] = if (maskData[i] < 0.1f) 0f else maskData[i]
        }
        val blurred = blurMask(maskData, maskWidth, maskHeight, radius = 3, passes = 3)

        // 双线性插值采样 mask，平滑边缘
        for (y in 0 until height) {
            for (x in 0 until width) {
                val fx = x.toFloat() / width * (maskWidth - 1)
                val fy = y.toFloat() / height * (maskHeight - 1)

                val x0 = fx.toInt().coerceIn(0, maskWidth - 1)
                val y0 = fy.toInt().coerceIn(0, maskHeight - 1)
                val x1 = (x0 + 1).coerceIn(0, maskWidth - 1)
                val y1 = (y0 + 1).coerceIn(0, maskHeight - 1)

                val dx = fx - x0
                val dy = fy - y0

                val v00 = blurred[y0 * maskWidth + x0]
                val v10 = blurred[y0 * maskWidth + x1]
                val v01 = blurred[y1 * maskWidth + x0]
                val v11 = blurred[y1 * maskWidth + x1]

                val confidence = v00 * (1 - dx) * (1 - dy) +
                        v10 * dx * (1 - dy) +
                        v01 * (1 - dx) * dy +
                        v11 * dx * dy

                // 边缘平滑：使用 smoothstep 函数柔化过渡
                val smoothConfidence = smoothstep(confidence)
                val alpha = (smoothConfidence * 255).toInt().coerceIn(0, 255)
                val pixelIndex = y * width + x
                pixels[pixelIndex] = (pixels[pixelIndex] and 0x00FFFFFF) or (alpha shl 24)
            }
        }

        result.setPixels(pixels, 0, width, 0, 0, width, height)
        return result
    }

    private fun blurMask(data: FloatArray, w: Int, h: Int, radius: Int, passes: Int): FloatArray {
        var src = data
        var dst = FloatArray(data.size)
        repeat(passes) {
            for (y in 0 until h) {
                for (x in 0 until w) {
                    var sum = 0f
                    var count = 0
                    for (dy in -radius..radius) {
                        for (dx in -radius..radius) {
                            val nx = (x + dx).coerceIn(0, w - 1)
                            val ny = (y + dy).coerceIn(0, h - 1)
                            sum += src[ny * w + nx]
                            count++
                        }
                    }
                    dst[y * w + x] = sum / count
                }
            }
            val tmp = src
            src = dst
            dst = tmp
        }
        return src
    }

    private fun smoothstep(edge: Float): Float {
        val x = edge.coerceIn(0f, 1f)
        return x * x * (3 - 2 * x)
    }

    fun close() {
        segmenter.close()
    }
}
