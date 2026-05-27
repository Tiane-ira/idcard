# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Kotlin Multiplatform (KMP) project targeting Android and iOS, with shared UI built using Compose Multiplatform. Single Gradle module: `:composeApp`. Application ID / namespace: `com.xrj4j.idcard`.

## Build & Run

This is a Windows environment — use `gradlew.bat` (the README's `./gradlew` examples are for macOS/Linux).

- Android debug APK: `./gradlew.bat :composeApp:assembleDebug`
- Install on connected Android device/emulator: `./gradlew.bat :composeApp:installDebug`
- Common tests (commonMain): `./gradlew.bat :composeApp:allTests` (or `:composeApp:testDebugUnitTest` for the Android JVM test variant)
- Run a single test: `./gradlew.bat :composeApp:testDebugUnitTest --tests "com.xrj4j.idcard.SomeTest.someMethod"`
- Clean: `./gradlew.bat clean`

iOS builds are driven from Xcode — open `iosApp/iosApp.xcodeproj` and run. There is no Gradle task that produces a runnable iOS app; Gradle only produces the `ComposeApp` framework that Xcode embeds. iOS targets configured: `iosArm64`, `iosSimulatorArm64` (no x64 simulator — Apple Silicon only).

Gradle config cache and build cache are both enabled (`gradle.properties`). If you see odd "configuration cache" errors after editing build scripts, run with `--no-configuration-cache` once to bypass, or delete `.gradle/configuration-cache/`.

## Architecture

### `expect`/`actual` platform abstraction
The `Platform` interface in `commonMain/.../Platform.kt` is declared with `expect fun getPlatform()`. Each target supplies an `actual` implementation:
- `androidMain/.../Platform.android.kt` — uses `android.os.Build`
- `iosMain/.../Platform.ios.kt` — uses `platform.UIKit.UIDevice`

When adding any API that needs platform-specific behavior, follow this same pattern: declare `expect` in `commonMain`, then add `actual` implementations in **every** target source set, otherwise the build fails for the missing target.

### Entry points
- Shared UI root: `commonMain/.../App.kt` — single `@Composable fun App()` that both platforms call.
- Android: `MainActivity.kt` calls `setContent { App() }`.
- iOS: `MainViewController.kt` exposes `fun MainViewController()` which is invoked from Swift in `iosApp/`.

### Dependencies
Versions are centralized in `gradle/libs.versions.toml` (Gradle version catalog). Always add new dependencies there and reference them as `libs.xxx` in `composeApp/build.gradle.kts` rather than hardcoding versions. Compose libraries use the JetBrains Compose Multiplatform artifacts (`org.jetbrains.compose.*`), not the AndroidX Compose artifacts — this matters when copying snippets from Android-only docs.

### Resources
Compose Multiplatform resources live under `composeApp/src/commonMain/composeResources/` and are accessed via the generated `demoapp.composeapp.generated.resources.Res` object (see `App.kt`). The generated symbols only appear after a Gradle sync/build.

## Notes

- Kotlin code style: `official` (`gradle.properties`).
- JVM target: 11 for Android compilation.
- Android: `minSdk 24`, `compileSdk 36`, `targetSdk 36`.
- `TYPESAFE_PROJECT_ACCESSORS` feature preview is enabled in `settings.gradle.kts` — reference subprojects as `projects.composeApp` rather than `project(":composeApp")` in build scripts.