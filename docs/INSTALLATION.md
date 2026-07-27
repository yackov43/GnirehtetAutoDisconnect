# Detailed installation guide

This guide covers a clean Windows installation from zero. The process does not require root access on Android.

## 1. Download the required files

### This project

Download the repository ZIP from GitHub and extract it to a permanent folder. Keep these items together:

```text
GnirehtetAutoDisconnect\
├── Reverse-Tethering.exe
├── CompiledAssets\
│   └── GnirehtetAutoDisconnect_app-debug.apk
└── ...source and documentation
```

The executable contains the menu script, icon, PowerShell watcher, and silent VBS launchers. It extracts the helper scripts into the Gnirehtet runtime directory when launched.

### Official Gnirehtet

1. Open the official [Genymobile Gnirehtet releases](https://github.com/Genymobile/gnirehtet/releases).
2. Download the Windows Rust archive.
3. Create `%USERPROFILE%\gnirehtet`.
4. Extract or rename the Rust folder so this path exists:

```text
%USERPROFILE%\gnirehtet\gnirehtet-rust-win64\gnirehtet.exe
```

Gnirehtet's Rust build is preferred because it uses fewer resources and does not require a Java runtime.

### Android Platform-Tools

Download the latest Windows Platform-Tools from [Android Developers](https://developer.android.com/tools/releases/platform-tools). Use one of these methods:

- Add the extracted `platform-tools` directory to Windows `PATH`; or
- copy `adb.exe`, `AdbWinApi.dll`, and `AdbWinUsbApi.dll` into `%USERPROFILE%\gnirehtet`.

Verify in a new terminal:

```powershell
adb version
```

## 2. Install PowerShell 7

The silent watcher invokes `pwsh.exe`. Verify it is installed:

```powershell
pwsh --version
```

If the command is missing, install PowerShell 7 from Microsoft's official distribution and reopen the terminal.

## 3. Enable Android developer options

The menu names vary slightly between manufacturers.

1. Open **Settings**.
2. Open **About phone**.
3. On Samsung, open **Software information**.
4. Tap **Build number** seven times.
5. Return to Settings and open **Developer options**.
6. Enable **USB debugging**.

Reference: [Google's developer-options guide](https://developer.android.com/studio/debug/dev-options).

## 4. Authorize the computer

1. Connect the phone with a USB data cable.
2. Unlock the phone.
3. Accept **Allow USB debugging?** and optionally select **Always allow from this computer**.
4. Accept the USB-debugging authorization prompt on the phone.
5. If ADB remains unavailable, open **USB settings** and set **USB controlled by** to **This device**.
6. File transfer mode is optional; the watcher uses the authorized USB ADB transport directly.

![English USB settings reference](images/android-usb-file-transfer-guide.png)

> **Important:** USB debugging must be enabled, the computer must be authorized, and the cable must have data lines. The watcher deliberately does not force **File transfer / Android Auto**, because switching USB functions can reset enumeration and delay connection.

7. Verify:

```powershell
adb devices
```

Expected output:

```text
List of devices attached
SERIAL_NUMBER    device
```

`unauthorized` means the phone still needs to approve the RSA prompt. An empty list normally means a cable, driver, USB mode, or ADB problem.

## 5. Run the launcher

![Windows launcher](images/windows-launcher-guide.svg)

1. Double-click `Reverse-Tethering.exe`.
2. Choose `1` for **Connection Settings**.
3. Choose `1` for **Connect Phone to Internet**.

On the first run the launcher performs these operations:

1. Clears a previous manual-disconnect flag.
2. Confirms that ADB and Gnirehtet exist.
3. Confirms that an authorized Android device is connected.
4. Runs `gnirehtet install` for the official client.
5. Installs the Auto Disconnect APK when missing.
6. Leaves the phone's USB mode unchanged and starts monitoring from Android's early computer USB-host signal.
7. Waits for ADB to recover if package installation temporarily resets USB.
8. Grants and verifies protected settings and notification permissions through ADB.
9. Allows overlay behavior and Gnirehtet VPN activation through Android AppOps.
10. Adds the two Android packages to the idle whitelist and active standby bucket.
11. Registers the silent watcher to start automatically with the current Windows user.
12. Starts the Gnirehtet relay and the single-instance PC watcher.
13. Broadcasts `START_MONITOR` to the companion app and verifies the foreground service.

## 6. Verify Android permissions

![Android companion application](images/android-monitor-guide.svg)

The launcher grants these automatically. Open **Gnirehtet Auto Disconnect** only to verify:

- **Display over other apps** — Approved.
- **Notifications** — Approved on Android 13 and newer.
- **Monitor Status** — Active while USB is connected.

The launcher also authorizes Gnirehtet's VPN AppOp through the already authorized USB ADB connection. The key/VPN indicator should appear while reverse tethering is active without an extra prompt.

## 7. Test the complete recovery flow

1. Disable Wi-Fi and mobile data temporarily, or open a web page that confirms traffic is using the wired connection.
2. Connect through the Windows launcher.
3. Verify the phone can reach the internet.
4. Re-enable normal Wi-Fi/mobile service if disabled for the test.
5. Unplug the USB cable.
6. Verify the Gnirehtet VPN indicator disappears.
7. Verify Wi-Fi or mobile data works without opening Android settings.

## 8. Optional custom runtime directory

The default runtime is `%USERPROFILE%\gnirehtet`. To use another directory, set `GNIREHTET_HOME` before launching the executable:

```powershell
$env:GNIREHTET_HOME = "D:\Tools\gnirehtet"
.\Reverse-Tethering.exe
```

The directory must contain `gnirehtet-rust-win64\gnirehtet.exe`. Helper scripts are deployed into the chosen runtime automatically.

## 9. Updating

When updating this project:

1. Replace `Reverse-Tethering.exe` and the `CompiledAssets` directory.
2. Run the launcher once. It refreshes the embedded helper scripts.
3. The launcher uses `adb install -r` when installation is needed, preserving compatible app data.

When updating Gnirehtet, replace only the official `gnirehtet-rust-win64` directory and retain this project's helper and state files in the runtime root.
