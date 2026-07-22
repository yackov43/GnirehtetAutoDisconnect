# Android companion application

This directory contains the Kotlin and Jetpack Compose source for **Gnirehtet Auto Disconnect**.

Created and open-sourced by **Yaakov Mosseri (יעקב מוסרי)** — [@yackov43](https://github.com/yackov43).

For the complete project, installation guide, video, and Windows launcher, return to the [repository README](../README.md).

## Requirements

- JDK 17 or newer supported by the included Android Gradle Plugin.
- Android SDK 36.
- Android 7.0+ device or emulator.

## Build and test

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
.\gradlew.bat lintDebug --no-daemon
```

Debug APK output:

```text
app\build\outputs\apk\debug\app-debug.apk
```

See [Building from source](../docs/BUILDING.md) for the complete release workflow.
