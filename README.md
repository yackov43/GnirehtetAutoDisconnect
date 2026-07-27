# Gnirehtet Auto Disconnect

<p align="center">
  <img src="docs/images/reverse-tethering-overview.png" alt="Windows-to-Android reverse tethering and automatic recovery overview" width="100%">
</p>

<p align="center">
  <strong>Reliable Android reverse tethering that cleans up the VPN automatically when USB disconnects.</strong>
</p>

<p align="center">
  Created and open-sourced by <strong>Yaakov Mosseri (יעקב מוסרי)</strong> ·
  <a href="https://github.com/yackov43">@yackov43</a>
</p>

<p align="center">
  <a href="README.he.md">עברית</a> ·
  <a href="docs/INSTALLATION.md">Detailed installation</a> ·
  <a href="docs/HOW_IT_WORKS.md">How it works</a> ·
  <a href="docs/TROUBLESHOOTING.md">Troubleshooting</a>
</p>

## Watch the 60-second project video

<p align="center">
  <a href="https://yackov43.github.io/GnirehtetAutoDisconnect/player.html">
    <img src="docs/images/project-demo.gif" alt="Animated preview of the Gnirehtet Auto Disconnect presentation" width="90%">
  </a>
</p>

<p align="center">
  <strong>▶ The complete animated preview plays automatically above.</strong><br>
  <a href="https://yackov43.github.io/GnirehtetAutoDisconnect/player.html"><strong>Open the full video player with sound</strong></a>
  · <a href="https://github.com/yackov43/GnirehtetAutoDisconnect/releases/download/v1.0.0/GnirehtetAutoDisconnect_Presentation.mp4">MP4 fallback</a>
</p>

## Why this project exists

[Gnirehtet](https://github.com/Genymobile/gnirehtet) shares a computer's internet connection with an Android device through USB. It is extremely useful where cellular reception is unavailable but a wired computer still has connectivity—for example, a protected room, basement, workshop, lab, or emergency shelter.

The problem appears when the USB cable is unplugged unexpectedly:

1. Gnirehtet's Android VPN can remain active.
2. Android continues routing traffic through a tunnel that no longer reaches the computer.
3. Wi-Fi and mobile data appear available, but the phone remains offline.
4. The user must manually stop the VPN before normal connectivity returns.

Gnirehtet Auto Disconnect starts from Android's earliest computer USB-host signal, without waiting for slow ADB enumeration, and stops the tunnel immediately on unplug. It never changes the phone to MTP/File Transfer mode; a wall charger or power-only cable cannot expose the ADB USB function and is ignored.

## What is included

| Component | Purpose |
|---|---|
| `Reverse-Tethering.exe` | Self-contained Windows console launcher with the script, helper files, and icon embedded inside the executable. |
| `AndroidSourceCode/` | Kotlin and Jetpack Compose companion application source. |
| `CompiledAssets/GnirehtetAutoDisconnect_app-debug.apk` | Tested companion APK installed by the launcher when required. |
| `auto_connect_watcher.ps1` | Single-instance background watcher that keeps the PC side synchronized. |
| `VideoSourceCode/` | HyperFrames source, narration, music, and assets used for the presentation video. |
| `CompiledAssets/GnirehtetAutoDisconnect_Presentation.mp4` | Rendered presentation video. |
| `docs/` | Installation, architecture, build, troubleshooting, and visual guides. |

This repository does **not** redistribute Gnirehtet itself. Download the official Rust build from the [Genymobile Gnirehtet releases](https://github.com/Genymobile/gnirehtet/releases).

## Visual setup overview

### Windows

![Windows launcher illustrated guide](docs/images/windows-launcher-guide.svg)

### Android

![Android companion app illustrated guide](docs/images/android-monitor-guide.svg)

## Quick start

### Requirements

- Windows 10 or Windows 11.
- Android 7.0 or newer (`minSdk 24`).
- A USB data cable—not a charge-only cable.
- [Gnirehtet Rust for Windows](https://github.com/Genymobile/gnirehtet/releases).
- A recent `adb` from [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools).
- USB debugging enabled on the phone.
- PowerShell 7 (`pwsh.exe`) for the silent background watcher.

### Expected Gnirehtet folder

Place the official Gnirehtet files under your Windows user profile:

```text
%USERPROFILE%\gnirehtet\
├── gnirehtet-rust-win64\
│   ├── gnirehtet.exe
│   └── gnirehtet.apk
├── adb.exe                 # optional when adb is already in PATH
├── AdbWinApi.dll           # required beside a local adb.exe
└── AdbWinUsbApi.dll        # required beside a local adb.exe
```

The launcher also supports a custom runtime folder through the `GNIREHTET_HOME` environment variable.

### Phone preparation

1. Open **Settings → About phone → Software information**.
2. Tap **Build number** seven times.
3. Open **Developer options** and enable **USB debugging**.
4. Connect the phone with a USB data cable and accept the computer's RSA authorization prompt.
5. If ADB does not appear, open the phone's **USB settings** notification and set **USB controlled by → This device**.
6. Accept the computer's USB-debugging authorization prompt. File transfer mode is optional; an authorized ADB connection is sufficient.

![Android USB settings reference](docs/images/android-usb-file-transfer-guide.png)

> **Important:** the cable must carry data and the computer must be authorized for USB debugging. The launcher no longer forces **File transfer / Android Auto**, because changing USB functions can reset the connection and delay detection.

Google's current instructions are available in [Configure on-device developer options](https://developer.android.com/studio/debug/dev-options).

### Connect

1. Download or clone this repository.
2. Connect the Android phone by USB.
3. Double-click **`Reverse-Tethering.exe`**.
4. Choose **1 — Connection Settings**.
5. Choose **1 — Connect Phone to Internet**.
6. Accept Gnirehtet's VPN confirmation on the phone if Android displays it.
7. Open the companion app and verify both permissions show **Approved**.
8. Confirm the status is **Monitor Status: Active (USB Connected)**.

The launcher automatically:

- verifies that ADB can see an authorized device;
- installs the official Gnirehtet client;
- installs this project's companion APK if missing;
- grants `WRITE_SECURE_SETTINGS` and notification permission;
- allows display-over-other-apps behavior;
- exempts both apps from Android idle restrictions;
- starts the reverse-tethering relay;
- starts exactly one PC watcher instance; and
- synchronizes the Android monitor state.

### Disconnect

Normally, just unplug the USB cable. The Android service sends Gnirehtet's STOP intent and releases the stale VPN.

For an intentional disconnect while leaving USB attached:

1. Open `Reverse-Tethering.exe`.
2. Choose **1 — Connection Settings**.
3. Choose **2 — Disconnect Phone from Internet**.

The manual-disconnect flag prevents the background watcher from immediately reconnecting during the current cable session. Selecting **Connect**, or physically unplugging and reconnecting the USB data cable, clears that state.

## System flow

```mermaid
flowchart LR
    Internet[Wired PC internet] --> Relay[Gnirehtet relay on Windows]
    Relay -->|ADB reverse over USB| VPN[Gnirehtet VPN on Android]
    VPN --> Phone[Android apps]
    USB[Configured USB + ADB event] --> Companion[Auto Disconnect foreground service]
    Companion -->|USB data disconnect| Stop[Gnirehtet STOP intent]
    Stop --> Recovery[Wi-Fi and mobile data recover]
    Watcher[Single-instance PC watcher] --> Relay
    Watcher --> Companion
```

Read [How it works](docs/HOW_IT_WORKS.md) for the complete event sequence, permissions, state files, and failure handling.

## Security and privacy

- No root access is required.
- No analytics, account, cloud service, or remote server is used by the companion app.
- The service requires an enumerated, authorized USB ADB transport; charging power alone never starts it.
- The Windows launcher uses ADB only for installation, permissions, app state, and Gnirehtet control.
- `WRITE_SECURE_SETTINGS` is a protected Android permission and is granted through ADB. Review the source before installing if this permission is unsuitable for your environment.
- The command receiver is intended for local ADB-driven control. Do not install modified builds from untrusted sources.

See [SECURITY.md](SECURITY.md) for reporting guidance and the current trust model.

## Build from source

Android, Windows launcher, and video build instructions are documented in [docs/BUILDING.md](docs/BUILDING.md).

Validated in this repository:

- Android debug APK compilation: passed.
- Android unit tests: passed.
- Android Lint: 0 errors.
- HyperFrames runtime, layout, motion, and contrast checks: passed.
- Windows launcher standalone extraction test: passed.
- Single-instance watcher test: passed.

## Troubleshooting

Start with [docs/TROUBLESHOOTING.md](docs/TROUBLESHOOTING.md). The most common causes are:

- the cable supports charging but not data;
- the phone has not trusted the computer's RSA key;
- `adb` is missing from `PATH` and is not beside the Gnirehtet runtime;
- Gnirehtet was extracted to a different directory;
- the Android overlay or notification permission is missing; or
- an OEM battery manager has restricted the foreground service.

## Project status and compatibility

This project currently targets Android SDK 36 and supports Android 7.0+. Gnirehtet itself is an independent third-party project licensed by Genymobile under Apache-2.0. The official Gnirehtet repository states that it is no longer actively maintained except for major blockers, so test carefully on new Android versions.

## Author

**Yaakov Mosseri (יעקב מוסרי)**  
GitHub: [@yackov43](https://github.com/yackov43)

## License

The original code in this repository is licensed under the [MIT License](LICENSE).

Gnirehtet is a separate project by Genymobile and is licensed under Apache-2.0. This repository does not claim ownership of Gnirehtet and does not include its binaries.
