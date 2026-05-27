package com.example.demoapp.idphoto.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.demoapp.idphoto.model.BackgroundType

@Composable
fun ColorPicker(
    selected: BackgroundType,
    onColorSelected: (BackgroundType) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = listOf(
        BackgroundType.Blue to Color(0xFF438EDB),
        BackgroundType.White to Color.White,
        BackgroundType.Red to Color(0xFFFF0000)
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        colors.forEach { (type, color) ->
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(color)
                    .then(
                        if (selected == type) Modifier.border(3.dp, Color.Gray, CircleShape)
                        else Modifier.border(1.dp, Color.LightGray, CircleShape)
                    )
                    .clickable { onColorSelected(type) }
            )
        }
    }
}
