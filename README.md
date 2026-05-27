# 证件照助手

一款 Android 证件照制作应用，支持本地人像抠图、背景颜色替换、常用证件照尺寸裁剪，一键保存到相册。

## 功能特性

- **人像抠图** — 基于 Google ML Kit Selfie Segmentation，本地离线处理
- **背景替换** — 支持蓝色、白色、红色常用证件照背景
- **多尺寸支持** — 一寸、小一寸、大一寸、二寸、小二寸、美国签证、日本签证、结婚照
- **remove.bg API** — 可选接入 remove.bg 云端抠图，效果更精细
- **一键保存** — 生成标准证件照保存到系统相册

## 技术栈

- Kotlin Multiplatform + Compose Multiplatform
- Google ML Kit Selfie Segmentation
- Jetpack Compose Material3
- ViewModel + StateFlow

## 构建运行

```shell
# Windows
.\gradlew.bat :composeApp:assembleDebug

# macOS/Linux
./gradlew :composeApp:assembleDebug
```

安装到设备：

```shell
.\gradlew.bat :composeApp:installDebug
```

## 项目结构

```
composeApp/src/androidMain/kotlin/com/xrj4j/idcard/
├── MainActivity.kt              # 入口
├── idphoto/
│   ├── IdPhotoScreen.kt         # 主页面
│   ├── IdPhotoViewModel.kt      # 状态管理
│   ├── api/
│   │   └── RemoveBgClient.kt    # remove.bg API
│   ├── image/
│   │   └── ImageProcessor.kt    # 图片合成/裁剪
│   ├── model/
│   │   ├── PhotoSize.kt         # 证件照尺寸
│   │   └── BackgroundType.kt    # 背景类型
│   ├── segmentation/
│   │   └── SelfieSegmenter.kt   # ML Kit 抠图
│   ├── ui/
│   │   ├── StepSelector.kt      # 选择照片
│   │   ├── StepPreview.kt       # 抠图预览
│   │   ├── StepBackground.kt    # 背景/尺寸
│   │   ├── StepExport.kt        # 导出保存
│   │   └── components/          # 通用组件
│   └── util/
│       └── PhotoExporter.kt     # 保存到相册
```

## 包名

- Application ID: `com.xrj4j.idcard`
- 命名空间: `com.xrj4j.idcard`

## 许可证

MIT
