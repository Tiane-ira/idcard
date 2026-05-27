package com.example.demoapp.idphoto.model

data class PhotoSize(
    val name: String,
    val widthMm: Int,
    val heightMm: Int,
    val dpi: Int = 300
) {
    val widthPx: Int get() = (widthMm / 25.4 * dpi).toInt()
    val heightPx: Int get() = (heightMm / 25.4 * dpi).toInt()
    val aspectRatio: Float get() = widthPx.toFloat() / heightPx.toFloat()
}

object PhotoSizePresets {
    val ONE_INCH = PhotoSize("一寸", 25, 35)
    val SMALL_ONE_INCH = PhotoSize("小一寸", 22, 32)
    val LARGE_ONE_INCH = PhotoSize("大一寸", 33, 48)
    val TWO_INCH = PhotoSize("二寸", 35, 49)
    val SMALL_TWO_INCH = PhotoSize("小二寸", 35, 45)
    val US_VISA = PhotoSize("美国签证", 51, 51)
    val JAPAN_VISA = PhotoSize("日本签证", 45, 45)
    val MARRIAGE = PhotoSize("结婚照", 40, 60)

    val ALL = listOf(
        ONE_INCH, SMALL_ONE_INCH, LARGE_ONE_INCH,
        TWO_INCH, SMALL_TWO_INCH, US_VISA, JAPAN_VISA, MARRIAGE
    )
}
