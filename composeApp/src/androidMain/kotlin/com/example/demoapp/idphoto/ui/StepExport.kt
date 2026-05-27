package com.example.demoapp.idphoto.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.demoapp.idphoto.model.PhotoSize

@Composable
fun StepExport(
    previewBitmap: Bitmap?,
    selectedSize: PhotoSize,
    isProcessing: Boolean,
    savedSuccess: Boolean,
    onSaveSingle: () -> Unit,
    onSaveLayout: () -> Unit,
    onDismissSaved: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (savedSuccess) {
        LaunchedEffect(Unit) {
            onDismissSaved()
        }
    }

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
                    contentDescription = "最终证件照",
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
            }
            if (isProcessing) {
                CircularProgressIndicator()
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (savedSuccess) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("已保存到相册", color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
        ) {
            Button(
                onClick = onSaveSingle,
                enabled = !isProcessing,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("保存到相册")
            }
            Button(
                onClick = onSaveLayout,
                enabled = !isProcessing,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("排版打印（6寸照片纸）")
            }
            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("重新开始")
            }
        }
    }
}
