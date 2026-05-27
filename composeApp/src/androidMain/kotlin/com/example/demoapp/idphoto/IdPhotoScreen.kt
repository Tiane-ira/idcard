package com.example.demoapp.idphoto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.demoapp.idphoto.image.ImageProcessor
import com.example.demoapp.idphoto.ui.StepBackground
import com.example.demoapp.idphoto.ui.StepExport
import com.example.demoapp.idphoto.ui.StepPreview
import com.example.demoapp.idphoto.ui.StepSelector

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdPhotoScreen(
    viewModel: IdPhotoViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("证件照制作") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StepIndicator(currentStep = state.currentStep)

            when (state.currentStep) {
                1 -> StepSelector(
                    onPhotoSelected = { viewModel.loadPhoto(it) },
                    modifier = Modifier.weight(1f)
                )
                2 -> StepPreview(
                    originalBitmap = state.originalBitmap,
                    segmentedBitmap = state.segmentedBitmap,
                    isProcessing = state.isProcessing,
                    error = state.error,
                    onReSegment = { viewModel.reSegment() },
                    onConfirm = { viewModel.nextStep() },
                    modifier = Modifier.weight(1f)
                )
                3 -> StepBackground(
                    previewBitmap = state.segmentedBitmap?.let { seg ->
                        ImageProcessor.applyBackground(seg, state.backgroundType.toColor().toArgb())
                    },
                    selectedBackground = state.backgroundType,
                    selectedSize = state.selectedSize,
                    onBackgroundSelected = { viewModel.setBackground(it) },
                    onSizeSelected = { viewModel.setSize(it) },
                    modifier = Modifier.weight(1f)
                )
                4 -> StepExport(
                    previewBitmap = viewModel.getFinalBitmap(),
                    selectedSize = state.selectedSize,
                    isProcessing = state.isProcessing,
                    savedSuccess = state.savedSuccess,
                    onSaveSingle = { viewModel.saveSingle() },
                    onSaveLayout = { viewModel.saveLayout() },
                    onDismissSaved = { viewModel.clearSavedSuccess() },
                    modifier = Modifier.weight(1f)
                )
            }

            if (state.currentStep > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(onClick = { viewModel.prevStep() }) {
                        Text("上一步")
                    }
                    if (state.currentStep < 4) {
                        Button(
                            onClick = { viewModel.nextStep() },
                            enabled = state.segmentedBitmap != null
                        ) {
                            Text("下一步")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepIndicator(currentStep: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(4) { index ->
            val step = index + 1
            val isActive = step == currentStep
            val isCompleted = step < currentStep
            Text(
                text = step.toString(),
                color = when {
                    isActive -> MaterialTheme.colorScheme.primary
                    isCompleted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                },
                style = if (isActive) MaterialTheme.typography.titleLarge
                else MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}
