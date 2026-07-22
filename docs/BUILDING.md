# Building from source

## Android application

### Prerequisites

- JDK 17 or newer supported by the included Android Gradle Plugin.
- Android SDK with API 36.
- An internet connection for the first Gradle dependency resolution.

### Build and test

```powershell
cd AndroidSourceCode
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
.\gradlew.bat lintDebug --no-daemon
```

Output:

```text
AndroidSourceCode\app\build\outputs\apk\debug\app-debug.apk
```

If `JAVA_HOME` is stale, point it to an installed JDK before invoking Gradle:

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot"
```

Use your installed JDK path; the example above is not a required location.

### Install a local build

```powershell
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
```

The release launcher intentionally ships the tested APK under `CompiledAssets`. Replacing that artifact should be an explicit release decision after device testing.

## Windows launcher

The launcher is a .NET Framework console executable. It embeds:

- `WindowsLauncher/Reverse-Tethering.source.bat`;
- `auto_connect_watcher.ps1`;
- `run_silent.vbs`;
- `run_watcher_silent.vbs`; and
- `CompiledAssets/tether.ico` as the executable icon.

Build it with the included script:

```powershell
.\WindowsLauncher\build-launcher.ps1
```

Output:

```text
Reverse-Tethering.exe
```

The build uses the C# compiler included with .NET Framework on Windows. The resulting executable deploys its helper scripts to `%USERPROFILE%\gnirehtet` or `GNIREHTET_HOME`, extracts the embedded batch script to a temporary file, executes it, and removes the temporary file afterward.

### Safe standalone test

Choose menu option 3 to verify startup without connecting or disconnecting a device:

```powershell
'3' | .\Reverse-Tethering.exe
```

## Presentation video

The composition is under `VideoSourceCode` and pins HyperFrames for reproducible builds.

### Prerequisites

- Node.js 22 or newer.
- FFmpeg and FFprobe in `PATH`.
- Chromium-compatible browser support used by HyperFrames.

### Validate

```powershell
cd VideoSourceCode
npm run check
```

The full gate checks lint, runtime, layout, motion, and WCAG contrast.

### Preview

```powershell
npm run dev
```

Preview is a long-running local Studio server. Review the complete timeline before rendering.

### Regenerate offline narration

```powershell
npx --yes hyperframes@0.7.67 tts assets\voiceover_script.txt `
  --voice am_michael `
  --speed 1.20 `
  -o assets\voiceover-yaakov.wav
```

Verify the duration:

```powershell
ffprobe -v error -show_entries format=duration -of default=nw=1 assets\voiceover-yaakov.wav
```

### Render

After preview approval:

```powershell
npx --yes hyperframes@0.7.67 render `
  --quality high `
  --output ..\CompiledAssets\GnirehtetAutoDisconnect_Presentation.mp4
```

Verify the output with FFprobe and watch the beginning, every transition, and the closing credit.

## Documentation images

- `reverse-tethering-overview.png` is an AI-generated conceptual illustration; it is not an application screenshot.
- The two `.svg` guides are deterministic illustrated mockups based on the actual menu and Compose UI labels.
- Video frame previews are exported from the HyperFrames composition.

## Release checklist

- [ ] Android tests pass.
- [ ] Android APK assembles.
- [ ] Android Lint has no errors.
- [ ] Windows launcher builds.
- [ ] Launcher embeds all four script resources and the icon.
- [ ] One watcher remains after repeated launch attempts.
- [ ] HyperFrames check passes with no errors or warnings.
- [ ] Video duration and codecs are verified.
- [ ] Opening and closing credits show Yaakov Mosseri and `yackov43`.
- [ ] README video link points to the public repository.
- [ ] No credentials, local logs, caches, or machine-specific paths are tracked.
