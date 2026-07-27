# Troubleshooting

## `ERROR: ADB was not found in PATH`

Install the latest [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools), then either:

- add its directory to Windows `PATH`; or
- copy `adb.exe`, `AdbWinApi.dll`, and `AdbWinUsbApi.dll` into `%USERPROFILE%\gnirehtet`.

Close and reopen the launcher after changing `PATH`.

## No Android device is detected

Run:

```powershell
adb devices -l
```

Possible results:

| Result | Meaning | Action |
|---|---|---|
| No device row | USB data connection is absent | Try another data cable, USB port, driver, or phone USB mode. |
| `unauthorized` | Computer is not trusted | Unlock the phone and accept the USB-debugging RSA prompt. |
| `offline` | ADB transport is stale | Reconnect USB, then run `adb kill-server` and `adb start-server` if needed. |
| `device` | ADB is ready | Continue with the launcher. |

Before retrying, unlock the phone and accept the USB-debugging authorization prompt. The launcher requires a data-capable cable and an authorized USB ADB transport. **File transfer / Android Auto** can help on devices that do not expose ADB in their default mode, but the launcher does not force it because doing so resets USB enumeration.

## Gnirehtet is not found

The default expected path is:

```text
%USERPROFILE%\gnirehtet\gnirehtet-rust-win64\gnirehtet.exe
```

Move/rename the extracted official Gnirehtet folder, or define another runtime:

```powershell
$env:GNIREHTET_HOME = "D:\Tools\gnirehtet"
```

## Companion APK is not found

Keep this structure beside the launcher:

```text
Reverse-Tethering.exe
CompiledAssets\GnirehtetAutoDisconnect_app-debug.apk
```

Do not move only the executable out of the repository unless the companion app is already installed.

## Phone connects, but there is no internet

1. Confirm the PC itself has working internet.
2. Check that only one phone is connected; Gnirehtet requires a serial argument when multiple devices exist.
3. Confirm the Android Gnirehtet VPN consent dialog was accepted.
4. Check Windows firewall or endpoint-security logs for blocked `gnirehtet.exe` traffic.
5. Disconnect through the launcher, reconnect, and retest.
6. Run the official `gnirehtet.exe` directly to see its console output.

## Internet remains blocked after unplugging

Check the companion app before reconnecting:

- Display-over-other-apps permission is approved.
- Notification permission is approved on Android 13+.
- Status becomes active while USB is connected.
- The foreground-service notification is visible.

Inspect Android logs:

```powershell
adb logcat -s DisconnectService PowerConnectionReceiver MonitorCommandReceiver
```

Some manufacturers add aggressive battery restrictions. Set both Gnirehtet and Gnirehtet Auto Disconnect to **Unrestricted** or **Never sleeping** if the foreground service is being stopped.

## The launcher immediately reconnects after manual Disconnect

Verify the manual flag exists:

```powershell
Test-Path "$env:USERPROFILE\gnirehtet\manual_disconnect.flag"
```

The current launcher creates the flag before stopping Gnirehtet. If an older launcher is being used, replace it with the executable from the current repository.

## Multiple watchers or high ADB activity

Current builds use the named mutex `Local\GnirehtetAutoConnectWatcherV9`, so only one current watcher should remain.

Inspect processes:

```powershell
Get-CimInstance Win32_Process |
  Where-Object { $_.CommandLine -match 'auto_connect_watcher\.ps1' } |
  Select-Object ProcessId, CommandLine
```

Update and run `Reverse-Tethering.exe` once to redeploy the current helper scripts.

## Watcher diagnostics

The log is stored at:

```text
%USERPROFILE%\gnirehtet\debug_watcher.log
```

Read recent events:

```powershell
Get-Content "$env:USERPROFILE\gnirehtet\debug_watcher.log" -Tail 80
```

The log records device detection, companion-package detection, manual-disconnect state, and relay-process state. It does not intentionally log credentials.

## Android build fails with an invalid `JAVA_HOME`

Check the active value and installed Java:

```powershell
$env:JAVA_HOME
Get-Command java
java -version
```

Point `JAVA_HOME` to an installed JDK, then reopen the terminal or set it for the current build process.

## Video build or check fails

Verify:

```powershell
node --version
ffmpeg -version
ffprobe -version
```

Node.js 22+ and FFmpeg are required. From `VideoSourceCode`, run:

```powershell
npm run check
```

Do not render until the check passes and the Studio preview has been reviewed.

## Still stuck?

Open a GitHub issue with:

- Windows and Android versions;
- phone model;
- launcher version;
- output of `adb devices -l` with the serial redacted if desired;
- the relevant watcher-log excerpt; and
- exact steps that reproduce the problem.

Do not attach credentials, access tokens, full environment dumps, or unrelated personal device logs.
