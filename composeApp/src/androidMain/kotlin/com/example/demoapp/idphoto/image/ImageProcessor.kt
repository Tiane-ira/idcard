package com.example.demoapp.idphoto.image

import android.graphics.Bitmap
import android.graphics.Color
import com.example.demoapp.idphoto.model.PhotoSize

object ImageProcessor {

    fun applyBackground(foreground: Bitmap, bgColor: Int): Bitmap {
        val width = foreground.width
        val height = foreground.height
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        val fgPixels = IntArray(width * height)
        val outPixels = IntArray(width * height)
        foreground.getPixels(fgPixels, 0, width, 0, 0, width, height)

        val bgR = Color.red(bgColor)
        val bgG = Color.green(bgColor)
        val bgB = Color.blue(bgColor)

        for (i in fgPixels.indices) {
            val alpha = (fgPixels[i] ushr 24) and 0xFF
            if (alpha > 128) {
                // 前景像素：保留原色，设为不透明
                outPixels[i] = fgPixels[i] or 0xFF000000.toInt()
            } else {
                // 背景像素：使用背景色
                outPixels[i] = bgColor
            }
        }

        result.setPixels(outPixels, 0, width, 0, 0, width, height)
        return result
    }

    fun cropToSize(source: Bitmap, targetSize: PhotoSize): Bitmap {
        val targetRatio = targetSize.aspectRatio
        val srcWidth = source.width
        val srcHeight = source.height
        val srcRatio = srcWidth.toFloat() / srcHeight.toFloat()

        val cropWidth: Int
        val cropHeight: Int
        val offsetX: Int
        val offsetY: Int

        if (srcRatio > targetRatio) {
            cropHeight = srcHeight
            cropWidth = (srcHeight * targetRatio).toInt()
            offsetX = (srcWidth - cropWidth) / 2
            offsetY = 0
        } else {
            cropWidth = srcWidth
            cropHeight = (srcWidth / targetRatio).toInt()
            offsetX = 0
            offsetY = (srcHeight - cropHeight) / 2
        }

        val cropped = Bitmap.createBitmap(source, offsetX, offsetY, cropWidth, cropHeight)
        return Bitmap.createScaledBitmap(cropped, targetSize.widthPx, targetSize.heightPx, true)
    }
}
