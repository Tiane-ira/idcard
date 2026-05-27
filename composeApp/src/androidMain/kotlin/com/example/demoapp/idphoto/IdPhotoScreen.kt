package com.example.demoapp.idphoto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    var showApiKeyDialog by remember { mutableStateOf(false) }

    if (showApiKeyDialog) {
        ApiKeyDialog(
            currentKey = state.removeBgApiKey,
            onConfirm = { key ->
                viewModel.setApiKey(key)
                showApiKeyDialog = false
            },
            onDismiss = { showApiKeyDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("证件照制作") },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = if (state.useRemoteApi) "API" else "本地",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Switch(
                            checked = state.useRemoteApi,
                            onCheckedChange = {
                                if (!state.useRemoteApi && state.removeBgApiKey.isBlank()) {
                                    showApiKeyDialog = true
                                } else {
                                    viewModel.toggleApiMode()
                                }
                            }
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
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
                    onRestart = { viewModel.restart() },
                    modifier = Modifier.weight(1f)
                )
            }

            if (state.currentStep in 2..3) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(onClick = { viewModel.prevStep() }) {
                        Text("上一步")
                    }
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

@Composable
private fun ApiKeyDialog(
    currentKey: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var key by remember { mutableStateOf(currentKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置 remove.bg API Key") },
        text = {
            Column {
                Text(
                    "前往 remove.bg 注册获取免费 API Key（每月 50 次）",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.padding(8.dp))
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("API Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(key) },
                enabled = key.isNotBlank()
            ) {
                Text("确认")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
