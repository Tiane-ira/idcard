package com.example.demoapp.idphoto.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import com.example.demoapp.idphoto.model.PhotoSize

object ImageProcessor {

    fun applyBackground(foreground: Bitmap, bgColor: Int): Bitmap {
        val result = Bitmap.createBitmap(foreground.width, foreground.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(bgColor)
        canvas.drawBitmap(foreground, 0f, 0f, null)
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

    fun createPrintLayout(
        idPhoto: Bitmap,
        paperWidthPx: Int,
        paperHeightPx: Int,
        paddingPx: Int = 10
    ): Bitmap {
        val layout = Bitmap.createBitmap(paperWidthPx, paperHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(layout)
        canvas.drawColor(Color.WHITE)

        val photoW = idPhoto.width
        val photoH = idPhoto.height

        val cols = (paperWidthPx + paddingPx) / (photoW + paddingPx)
        val rows = (paperHeightPx + paddingPx) / (photoH + paddingPx)

        val totalW = cols * photoW + (cols - 1) * paddingPx
        val totalH = rows * photoH + (rows - 1) * paddingPx
        val startX = (paperWidthPx - totalW) / 2
        val startY = (paperHeightPx - totalH) / 2

        for (row in 0 until rows) {
            for (col in 0 until cols) {
                val x = startX + col * (photoW + paddingPx)
                val y = startY + row * (photoH + paddingPx)
                canvas.drawBitmap(idPhoto, x.toFloat(), y.toFloat(), null)
            }
        }
        return layout
    }
}
