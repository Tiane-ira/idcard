# 证件照 APP 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现一个单页面 Android 证件照制作 APP，支持本地照片选择、ML Kit 人像抠图、背景颜色替换、常用尺寸裁剪和导出保存（含排版打印）。

**Architecture:** 单页面四步骤流程（选择照片 → 抠图预览 → 背景&尺寸 → 导出），使用 ViewModel + StateFlow 管理状态，ML Kit Selfie Segmentation 处理人像分割，Bitmap + Canvas 进行图片合成和裁剪。

**Tech Stack:** Kotlin, Jetpack Compose, ML Kit Selfie Segmentation, Android Bitmap/Canvas, MediaStore API

---

## 文件结构

```
composeApp/src/androidMain/kotlin/com/example/demoapp/
├── MainActivity.kt                    # 已有，无需修改
├── idphoto/
│   ├── IdPhotoScreen.kt               # 主页面 Composable（步骤容器）
│   ├── IdPhotoViewModel.kt            # 状态管理 ViewModel
│   ├── model/
│   │   ├── PhotoSize.kt               # 证件照尺寸数据类 + 预设
│   │   └── BackgroundType.kt          # 背景类型密封类
│   ├── segmentation/
│   │   └── SelfieSegmenter.kt         # ML Kit 封装
│   ├── image/
│   │   └── ImageProcessor.kt          # Bitmap 合成/裁剪/排版
│   ├── ui/
│   │   ├── StepSelector.kt            # 步骤1: 选择照片
│   │   ├── StepPreview.kt             # 步骤2: 抠图预览
│   │   ├── StepBackground.kt          # 步骤3: 背景+尺寸
│   │   ├── StepExport.kt              # 步骤4: 导出
│   │   └── components/
│   │       ├── ColorPicker.kt         # 颜色选择组件
│   │       └── SizeChip.kt            # 尺寸选择组件
│   └── util/
│       └── PhotoExporter.kt           # 保存到相册/排版输出

composeApp/src/androidMain/AndroidManifest.xml  # 添加存储权限
gradle/libs.versions.toml                        # 添加 ML Kit 依赖
composeApp/build.gradle.kts                      # 引用 ML Kit 依赖
```

---

## Task 1: 添加 ML Kit 依赖

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `composeApp/build.gradle.kts`

- [ ] **Step 1: 在 libs.versions.toml 中添加 ML Kit 版本和库**

在 `[versions]` 段末尾添加：
```toml
mlkit-segmentation = "16.0.0-beta6"
```

在 `[libraries]` 段末尾添加：
```toml
mlkit-segmentation-selfie = { module = "com.google.mlkit:segmentation-selfie", version.ref = "mlkit-segmentation" }
```

- [ ] **Step 2: 在 composeApp/build.gradle.kts 中引用依赖**

在 `androidMain.dependencies` 块中添加：
```kotlin
implementation(libs.mlkit.segmentation.selfie)
```

- [ ] **Step 3: 同步 Gradle 验证依赖解析**

Run: `./gradlew.bat :composeApp:dependencies --configuration androidRuntimeClasspath | findstr mlkit`
Expected: 看到 `com.google.mlkit:segmentation-selfie` 依赖

- [ ] **Step 4: Commit**

```bash
git add gradle/libs.versions.toml composeApp/build.gradle.kts
git commit -m "deps: add ML Kit Selfie Segmentation dependency"
```

---

## Task 2: 数据模型（PhotoSize + BackgroundType）

**Files:**
- Create: `composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/model/PhotoSize.kt`
- Create: `composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/model/BackgroundType.kt`

- [ ] **Step 1: 创建 PhotoSize 数据类和预设**

```kotlin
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
```

- [ ] **Step 2: 创建 BackgroundType 密封类**

```kotlin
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
```

- [ ] **Step 3: Commit**

```bash
git add composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/model/
git commit -m "feat: add PhotoSize and BackgroundType data models"
```

---

## Task 3: 图片处理（ImageProcessor）

**Files:**
- Create: `composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/image/ImageProcessor.kt`

- [ ] **Step 1: 实现 ImageProcessor**

```kotlin
package com.example.demoapp.idphoto.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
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
```

- [ ] **Step 2: Commit**

```bash
git add composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/image/
git commit -m "feat: add ImageProcessor for background, crop, and layout"
```

---

## Task 4: ML Kit 人像分割封装（SelfieSegmenter）

**Files:**
- Create: `composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/segmentation/SelfieSegmenter.kt`

- [ ] **Step 1: 实现 SelfieSegmenter**

```kotlin
package com.example.demoapp.idphoto.segmentation

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.SelfieSegmenterOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class SelfieSegmenter {

    private val segmenter = Segmentation.getClient(
        SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .enableRawSizeMask()
            .build()
    )

    suspend fun segment(bitmap: Bitmap): Bitmap {
        val inputImage = InputImage.fromBitmap(bitmap, 0)

        val mask = suspendCancellableCoroutine<java.nio.ByteBuffer> { cont ->
            segmenter.process(inputImage)
                .addOnSuccessListener { result ->
                    cont.resume(result.buffer)
                }
                .addOnFailureListener { e ->
                    cont.resumeWithException(e)
                }
        }

        return applyMask(bitmap, mask)
    }

    private fun applyMask(original: Bitmap, mask: java.nio.ByteBuffer): Bitmap {
        val width = original.width
        val height = original.height
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        val pixels = IntArray(width * height)
        original.getPixels(pixels, 0, width, 0, 0, width, height)

        mask.rewind()
        for (i in pixels.indices) {
            val confidence = mask.float
            val alpha = (confidence * 255).toInt().coerceIn(0, 255)
            pixels[i] = (pixels[i] and 0x00FFFFFF) or (alpha shl 24)
        }

        result.setPixels(pixels, 0, width, 0, 0, width, height)
        return result
    }

    fun close() {
        segmenter.close()
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/segmentation/
git commit -m "feat: add SelfieSegmenter ML Kit wrapper"
```

---

## Task 5: 保存到相册（PhotoExporter）

**Files:**
- Create: `composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/util/PhotoExporter.kt`

- [ ] **Step 1: 实现 PhotoExporter**

```kotlin
package com.example.demoapp.idphoto.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.OutputStream

object PhotoExporter {

    fun saveToGallery(context: Context, bitmap: Bitmap, filename: String): Boolean {
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/IDPhoto")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val uri = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ) ?: return false

        return try {
            val outputStream: OutputStream? = context.contentResolver.openOutputStream(uri)
            outputStream?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, contentValues, null, null)
            }
            true
        } catch (e: Exception) {
            context.contentResolver.delete(uri, null, null)
            false
        }
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/util/
git commit -m "feat: add PhotoExporter for saving images to gallery"
```

---

## Task 6: ViewModel 状态管理

**Files:**
- Create: `composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/IdPhotoViewModel.kt`

- [ ] **Step 1: 实现 IdPhotoViewModel**

```kotlin
package com.example.demoapp.idphoto

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.demoapp.idphoto.image.ImageProcessor
import com.example.demoapp.idphoto.model.BackgroundType
import com.example.demoapp.idphoto.model.PhotoSize
import com.example.demoapp.idphoto.model.PhotoSizePresets
import com.example.demoapp.idphoto.segmentation.SelfieSegmenter
import com.example.demoapp.idphoto.util.PhotoExporter
import androidx.compose.ui.graphics.toArgb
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
                        android.graphics.BitmapFactory.decodeStream(stream)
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
        performSegmentation(original)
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
        val bgColor = _state.value.backgroundType.toColor()
        val size = _state.value.selectedSize

        val withBg = ImageProcessor.applyBackground(segmented, bgColor.toArgb())
        return ImageProcessor.cropToSize(withBg, size)
    }

    fun getLayoutBitmap(): Bitmap? {
        val final = getFinalBitmap() ?: return null
        val size = _state.value.selectedSize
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

    override fun onCleared() {
        super.onCleared()
        segmenter.close()
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/IdPhotoViewModel.kt
git commit -m "feat: add IdPhotoViewModel with state management"
```

---

## Task 7: UI 组件（ColorPicker + SizeChip）

**Files:**
- Create: `composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/ui/components/ColorPicker.kt`
- Create: `composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/ui/components/SizeChip.kt`

- [ ] **Step 1: 实现 ColorPicker 组件**

```kotlin
package com.example.demoapp.idphoto.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
```

- [ ] **Step 2: 实现 SizeChip 组件**

```kotlin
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
```

- [ ] **Step 3: Commit**

```bash
git add composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/ui/components/
git commit -m "feat: add ColorPicker and SizeChip UI components"
```

---

## Task 8: 步骤 UI（StepSelector + StepPreview）

**Files:**
- Create: `composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/ui/StepSelector.kt`
- Create: `composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/ui/StepPreview.kt`

- [ ] **Step 1: 实现 StepSelector（步骤1: 选择照片）**

```kotlin
package com.example.demoapp.idphoto.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun StepSelector(
    onPhotoSelected: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { onPhotoSelected(it) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "选择照片",
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text("选择一张照片制作证件照")
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = { launcher.launch("image/*") }) {
            Text("从相册选择")
        }
    }
}
```

- [ ] **Step 2: 实现 StepPreview（步骤2: 抠图预览）**

```kotlin
package com.example.demoapp.idphoto.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

@Composable
fun StepPreview(
    originalBitmap: Bitmap?,
    segmentedBitmap: Bitmap?,
    isProcessing: Boolean,
    error: String?,
    onReSegment: () -> Unit,
    onConfirm: () -> Unit,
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
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (isProcessing) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("正在处理...")
                }
            } else if (segmentedBitmap != null) {
                Image(
                    bitmap = segmentedBitmap.asImageBitmap(),
                    contentDescription = "抠图结果",
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Fit
                )
            } else if (originalBitmap != null) {
                Image(
                    bitmap = originalBitmap.asImageBitmap(),
                    contentDescription = "原始照片",
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }

        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(error, color = MaterialTheme.colorScheme.error)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedButton(onClick = onReSegment, enabled = !isProcessing) {
                Text("重新抠图")
            }
            Button(onClick = onConfirm, enabled = segmentedBitmap != null && !isProcessing) {
                Text("确认")
            }
        }
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/ui/StepSelector.kt
git add composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/ui/StepPreview.kt
git commit -m "feat: add StepSelector and StepPreview UI"
```

---

## Task 9: 步骤 UI（StepBackground + StepExport）

**Files:**
- Create: `composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/ui/StepBackground.kt`
- Create: `composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/ui/StepExport.kt`

- [ ] **Step 1: 实现 StepBackground（步骤3: 背景+尺寸）**

```kotlin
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
        // 预览区域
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
```

- [ ] **Step 2: 实现 StepExport（步骤4: 导出）**

```kotlin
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
import androidx.compose.material3.Snackbar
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp)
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
        }
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/ui/StepBackground.kt
git add composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/ui/StepExport.kt
git commit -m "feat: add StepBackground and StepExport UI"
```

---

## Task 10: 主页面（IdPhotoScreen）

**Files:**
- Create: `composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/IdPhotoScreen.kt`

- [ ] **Step 1: 实现 IdPhotoScreen 主页面**

```kotlin
package com.example.demoapp.idphoto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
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
            // 步骤指示器
            StepIndicator(currentStep = state.currentStep)

            if (state.isProcessing && state.currentStep == 1) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // 内容区域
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

            // 底部导航按钮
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
```

- [ ] **Step 2: Commit**

```bash
git add composeApp/src/androidMain/kotlin/com/example/demoapp/idphoto/IdPhotoScreen.kt
git commit -m "feat: add IdPhotoScreen main page with step navigation"
```

---

## Task 11: 集成到 MainActivity

**Files:**
- Modify: `composeApp/src/androidMain/kotlin/com/example/demoapp/MainActivity.kt`
- Modify: `composeApp/src/androidMain/AndroidManifest.xml`

- [ ] **Step 1: 更新 MainActivity 使用 IdPhotoScreen**

将 `MainActivity.kt` 中的 `setContent { App() }` 改为：

```kotlin
setContent {
    IdPhotoScreen()
}
```

添加 import：
```kotlin
import com.example.demoapp.idphoto.IdPhotoScreen
```

- [ ] **Step 2: 在 AndroidManifest.xml 中添加存储权限**

在 `<manifest>` 标签内、`<application>` 标签前添加：

```xml
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
```

- [ ] **Step 3: 构建验证**

Run: `./gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add composeApp/src/androidMain/kotlin/com/example/demoapp/MainActivity.kt
git add composeApp/src/androidMain/AndroidManifest.xml
git commit -m "feat: integrate IdPhotoScreen into MainActivity"
```

---

## Task 12: 构建与测试验证

- [ ] **Step 1: 完整构建**

Run: `./gradlew.bat :composeApp:assembleDebug`
Expected: BUILD SUCCESSFUL，无编译错误

- [ ] **Step 2: 安装到设备/模拟器测试**

Run: `./gradlew.bat :composeApp:installDebug`
Expected: 安装成功，APP 可正常启动

- [ ] **Step 3: 功能验证清单**

手动验证以下功能：
- [ ] 点击"从相册选择"可打开系统相册
- [ ] 选择照片后自动进行抠图处理
- [ ] 抠图结果正确显示（人像透明背景）
- [ ] 可切换背景颜色（蓝/白/红）
- [ ] 可选择不同证件照尺寸
- [ ] 实时预览效果正确
- [ ] 保存到相册成功
- [ ] 排版打印保存成功

- [ ] **Step 4: 最终 Commit**

```bash
git add -A
git commit -m "feat: complete ID photo app implementation"
```
