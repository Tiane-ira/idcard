package com.example.demoapp.idphoto.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.demoapp.idphoto.model.PhotoSize

@Composable
fun SizeChipRow(
    sizes: List<PhotoSize>,
    selected: PhotoSize,
    onSizeSelected: (PhotoSize) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        items(sizes) { size ->
            FilterChip(
                selected = size == selected,
                onClick = { onSizeSelected(size) },
                label = { Text("${size.name} ${size.widthMm}×${size.heightMm}mm") }
            )
        }
    }
}
