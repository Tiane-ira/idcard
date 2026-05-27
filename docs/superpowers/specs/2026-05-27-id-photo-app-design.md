# 证件照 APP 设计文档

## 概述

单页面证件照制作 Android 应用，支持本地照片选择、人像抠图、背景替换、尺寸裁剪和导出保存。所有处理均在设备本地完成，不依赖云端 API。

## 技术栈

- **UI 框架:** Compose Multiplatform（保持 KMP 结构，仅实现 Android）
- **人像分割:** Google ML Kit Selfie Segmentation
- **图片处理:** Android Bitmap + Canvas
- **状态管理:** ViewModel + StateFlow
- **保存:** MediaStore API

## 核心功能

### 1. 选择照片
- 从系统相册选取照片（ActivityResultContracts.GetContent）
- 支持拍照（可选，后续扩展）
- 选取后显示预览

### 2. 人像抠图
- 使用 ML Kit Selfie Segmentation API 处理原始照片
- 生成 alpha 通道 mask，提取人像区域
- 输出透明背景的人像 Bitmap
- 处理过程中显示加载状态

### 3. 背景替换
- 预设背景色：蓝色（#438EDB）、白色（#FFFFFF）、红色（#FF0000）
- 支持自定义颜色选择（颜色选择器）
- Canvas 绘制纯色背景 + 叠加抠出的人像

### 4. 尺寸选择
预设证件照尺寸（宽×高，单位 mm）：

| 名称 | 尺寸(mm) | 比例 | 常见用途 |
|------|----------|------|----------|
| 一寸 | 25×35 | 5:7 | 身份证、简历 |
| 小一寸 | 22×32 | 11:16 | 驾照 |
| 大一寸 | 33×48 | 11:16 | 护照、签证 |
| 二寸 | 35×49 | 5:7 | 毕业证 |
| 小二寸 | 35×45 | 7:9 | 签证 |
| 美国签证 | 51×51 | 1:1 | 美签 |
| 日本签证 | 45×45 | 1:1 | 日签 |
| 结婚照 | 40×60 | 2:3 | 结婚证 |

选择尺寸后实时预览裁剪效果。

### 5. 导出保存
- **单张保存:** 生成标准证件照图片，保存到系统相册
- **排版打印:** 将多张证件照排版到标准照片纸上
  - 6 寸照片纸（152×102mm）
  - 自动计算最佳排列（一寸约 9 张，二寸约 4 张）
  - 输出高分辨率图片供打印

## UI 设计

### 页面布局

单页面，从上到下分为四个区域：

```
┌─────────────────────────────┐
│         顶部标题栏           │
│      "证件照制作"            │
├─────────────────────────────┤
│                             │
│       预览区域（居中）        │
│    显示当前证件照效果         │
│                             │
├─────────────────────────────┤
│     步骤指示器（1-4圆点）     │
├─────────────────────────────┤
│       操作区域（底部）        │
│  根据当前步骤显示不同控件     │
│  - 步骤1: 选择照片按钮       │
│  - 步骤2: 重新抠图/确认      │
│  - 步骤3: 背景色+尺寸选择    │
│  - 步骤4: 保存/排版打印      │
├─────────────────────────────┤
│    底部导航：上一步 / 下一步  │
└─────────────────────────────┘
```

### 步骤流程

1. **步骤1 - 选择照片:** 显示"选择照片"按钮，点击打开系统相册
2. **步骤2 - 抠图预览:** 显示抠图结果（透明棋盘格背景），提供"重新抠图"和"确认"按钮
3. **步骤3 - 背景 & 尺寸:** 上方显示颜色选择（蓝/白/红/自定义），下方显示尺寸 Chip 列表，实时预览
4. **步骤4 - 导出:** 显示最终预览，提供"保存到相册"和"排版打印"两个操作按钮

### 颜色选择组件
- 横向排列的圆形色块按钮
- 蓝、白、红三个预设 + 一个"自定义"按钮（打开颜色选择对话框）
- 选中状态有边框高亮

### 尺寸选择组件
- 横向滚动的 Chip 列表
- 显示尺寸名称（如"一寸 25×35mm"）
- 选中状态高亮

## 数据模型

### PhotoSize
```kotlin
data class PhotoSize(
    val name: String,        // 显示名称
    val widthMm: Int,        // 宽度(mm)
    val heightMm: Int,       // 高度(mm)
    val widthPx: Int,        // 宽度(px) - 300dpi
    val heightPx: Int        // 高度(px) - 300dpi
)
```

### BackgroundType
```kotlin
sealed class BackgroundType {
    object Blue : BackgroundType()
    object White : BackgroundType()
    object Red : BackgroundType()
    data class Custom(val color: Color) : BackgroundType()
}
```

### IdPhotoState
```kotlin
data class IdPhotoState(
    val currentStep: Int = 1,
    val originalBitmap: Bitmap? = null,
    val segmentedBitmap: Bitmap? = null,
    val backgroundType: BackgroundType = BackgroundType.Blue,
    val selectedSize: PhotoSize = PhotoSizePresets.ONE_INCH,
    val isProcessing: Boolean = false,
    val error: String? = null
)
```

## 文件结构

```
composeApp/src/androidMain/kotlin/com/example/demoapp/
├── MainActivity.kt              # 入口（已有）
├── idphoto/
│   ├── IdPhotoScreen.kt         # 主页面 Composable
│   ├── IdPhotoViewModel.kt      # 状态管理
│   ├── model/
│   │   ├── PhotoSize.kt         # 证件照尺寸枚举
│   │   └── BackgroundType.kt    # 背景类型
│   ├── segmentation/
│   │   └── SelfieSegmenter.kt   # ML Kit 封装
│   ├── image/
│   │   └── ImageProcessor.kt    # Bitmap 处理（合成、裁剪）
│   ├── ui/
│   │   ├── StepSelector.kt      # 步骤1: 选择照片
│   │   ├── StepPreview.kt       # 步骤2: 抠图预览
│   │   ├── StepBackground.kt    # 步骤3: 背景+尺寸
│   │   ├── StepExport.kt        # 步骤4: 导出
│   │   └── components/
│   │       ├── ColorPicker.kt   # 颜色选择组件
│   │       └── SizeChip.kt      # 尺寸选择组件
│   └── util/
│       └── PhotoExporter.kt     # 保存/排版逻辑
```

## 依赖

在 `gradle/libs.versions.toml` 中添加：

```toml
[versions]
mlkit-segmentation = "16.0.0-beta6"

[libraries]
mlkit-segmentation-selfie = { module = "com.google.mlkit:segmentation-selfie", version.ref = "mlkit-segmentation" }
```

在 `composeApp/build.gradle.kts` 中添加：

```kotlin
androidMain.dependencies {
    implementation(libs.mlkit.segmentation.selfie)
}
```

## 错误处理

- 照片选择失败：显示提示，允许重试
- ML Kit 处理失败：显示错误信息，提供"重新抠图"选项
- 保存失败：显示具体错误原因（如权限不足）

## 后续扩展（不在本次范围内）

- 拍照功能
- 人像美颜
- 照片打印直连
- 历史记录
