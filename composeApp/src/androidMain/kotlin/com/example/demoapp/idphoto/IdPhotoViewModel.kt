package com.example.demoapp.idphoto

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.demoapp.idphoto.image.ImageProcessor
import com.example.demoapp.idphoto.model.BackgroundType
import com.example.demoapp.idphoto.model.PhotoSize
import com.example.demoapp.idphoto.model.PhotoSizePresets
import com.example.demoapp.idphoto.segmentation.SelfieSegmenter
import com.example.demoapp.idphoto.util.PhotoExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class IdPhotoState(
    val currentStep: Int = 1,
    val originalBitmap: Bitmap? = null,
    val segmentedBitmap: Bitmap? = null,
    val backgroundType: BackgroundType = BackgroundType.Blue,
    val selectedSize: PhotoSize = PhotoSizePresets.ONE_INCH,
    val isProcessing: Boolean = false,
    val error: String? = null,
    val savedSuccess: Boolean = false
)

class IdPhotoViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(IdPhotoState())
    val state: StateFlow<IdPhotoState> = _state.asStateFlow()

    private val segmenter = SelfieSegmenter()

    fun loadPhoto(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true, error = null) }
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                } ?: throw Exception("无法读取照片")

                _state.update { it.copy(originalBitmap = bitmap, currentStep = 2, isProcessing = false) }
                performSegmentation(bitmap)
            } catch (e: Exception) {
                _state.update { it.copy(isProcessing = false, error = e.message) }
            }
        }
    }

    private suspend fun performSegmentation(bitmap: Bitmap) {
        _state.update { it.copy(isProcessing = true, error = null) }
        try {
            val segmented = withContext(Dispatchers.Default) {
                segmenter.segment(bitmap)
            }
            _state.update { it.copy(segmentedBitmap = segmented, isProcessing = false) }
        } catch (e: Exception) {
            _state.update { it.copy(isProcessing = false, error = "抠图失败: ${e.message}") }
        }
    }

    fun reSegment() {
        val original = _state.value.originalBitmap ?: return
        viewModelScope.launch {
            performSegmentation(original)
        }
    }

    fun setBackground(type: BackgroundType) {
        _state.update { it.copy(backgroundType = type) }
    }

    fun setSize(size: PhotoSize) {
        _state.update { it.copy(selectedSize = size) }
    }

    fun nextStep() {
        _state.update { it.copy(currentStep = (it.currentStep + 1).coerceIn(1, 4)) }
    }

    fun prevStep() {
        _state.update { it.copy(currentStep = (it.currentStep - 1).coerceIn(1, 4)) }
    }

    fun getFinalBitmap(): Bitmap? {
        val segmented = _state.value.segmentedBitmap ?: return null
        val bgColor = _state.value.backgroundType.toColor().toArgb()
        val size = _state.value.selectedSize

        val withBg = ImageProcessor.applyBackground(segmented, bgColor)
        return ImageProcessor.cropToSize(withBg, size)
    }

    fun getLayoutBitmap(): Bitmap? {
        val final = getFinalBitmap() ?: return null
        // 6寸照片纸: 152x102mm at 300dpi
        val paperWidth = (152 / 25.4 * 300).toInt()
        val paperHeight = (102 / 25.4 * 300).toInt()
        return ImageProcessor.createPrintLayout(final, paperWidth, paperHeight)
    }

    fun saveSingle() {
        val bitmap = getFinalBitmap() ?: return
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            val success = withContext(Dispatchers.IO) {
                PhotoExporter.saveToGallery(
                    getApplication(),
                    bitmap,
                    "id_photo_${System.currentTimeMillis()}.png"
                )
            }
            _state.update { it.copy(isProcessing = false, savedSuccess = success) }
        }
    }

    fun saveLayout() {
        val bitmap = getLayoutBitmap() ?: return
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            val success = withContext(Dispatchers.IO) {
                PhotoExporter.saveToGallery(
                    getApplication(),
                    bitmap,
                    "id_photo_layout_${System.currentTimeMillis()}.png"
                )
            }
            _state.update { it.copy(isProcessing = false, savedSuccess = success) }
        }
    }

    fun clearSavedSuccess() {
        _state.update { it.copy(savedSuccess = false) }
    }

    fun restart() {
        _state.value = IdPhotoState()
    }

    override fun onCleared() {
        super.onCleared()
        segmenter.close()
    }
}
