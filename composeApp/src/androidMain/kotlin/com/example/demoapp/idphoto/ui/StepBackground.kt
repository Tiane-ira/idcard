package com.example.demoapp.idphoto.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.demoapp.idphoto.model.BackgroundType
import com.example.demoapp.idphoto.model.PhotoSize
import com.example.demoapp.idphoto.model.PhotoSizePresets
import com.example.demoapp.idphoto.ui.components.ColorPicker
import com.example.demoapp.idphoto.ui.components.SizeChipRow

@Composable
fun StepBackground(
    previewBitmap: Bitmap?,
    selectedBackground: BackgroundType,
    selectedSize: PhotoSize,
    onBackgroundSelected: (BackgroundType) -> Unit,
    onSizeSelected: (PhotoSize) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .aspectRatio(selectedSize.aspectRatio)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "证件照预览",
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text("背景颜色", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        ColorPicker(
            selected = selectedBackground,
            onColorSelected = onBackgroundSelected
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text("证件尺寸", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        SizeChipRow(
            sizes = PhotoSizePresets.ALL,
            selected = selectedSize,
            onSizeSelected = onSizeSelected
        )
    }
}
