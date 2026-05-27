package com.example.demoapp.idphoto.model

import androidx.compose.ui.graphics.Color

sealed class BackgroundType {
    data object Blue : BackgroundType()
    data object White : BackgroundType()
    data object Red : BackgroundType()
    data class Custom(val color: Color) : BackgroundType()

    fun toColor(): Color = when (this) {
        is Blue -> Color(0xFF438EDB)
        is White -> Color.White
        is Red -> Color(0xFFFF0000)
        is Custom -> color
    }
}
