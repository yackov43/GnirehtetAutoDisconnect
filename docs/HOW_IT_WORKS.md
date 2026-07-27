# How Gnirehtet Auto Disconnect works

## Components

The project coordinates three processes:

1. **Gnirehtet on Windows** relays IPv4 TCP and UDP traffic.
2. **Gnirehtet on Android** exposes a VPN interface and sends traffic through `adb reverse`.
3. **Gnirehtet Auto Disconnect** watches USB state and stops the VPN when the cable disappears.

A fourth component, the Windows watcher, keeps the desktop process synchronized with device availability.

## Connection sequence

```mermaid
sequenceDiagram
    participant User
    participant Launcher as Windows launcher
    participant ADB
    participant Relay as Gnirehtet relay
    participant Companion as Auto Disconnect app
    participant VPN as Gnirehtet Android VPN

    User->>Launcher: Connect
    Launcher->>ADB: Detect authorized device
    Launcher->>ADB: Install/check both Android packages
    Launcher->>ADB: Grant permissions and app ops
    Launcher->>Relay: gnirehtet run
    Launcher->>Companion: START_MONITOR broadcast
    Relay->>VPN: Start reverse-tethering tunnel
    VPN-->>User: Phone uses PC internet
```

## USB-disconnect sequence

Android publishes USB device-state changes and `ACTION_POWER_DISCONNECTED`. The foreground service handles either a lost USB data session or a physical power disconnect, while the manifest receiver starts monitoring when an eligible ADB session appears.

```mermaid
sequenceDiagram
    participant Android
    participant Service as DisconnectService
    participant Gnirehtet
    participant Network as Wi-Fi / mobile data

    Android->>Service: ACTION_POWER_DISCONNECTED
    Service->>Service: Clear manual-stop override
    Service->>Gnirehtet: com.genymobile.gnirehtet.STOP
    Service->>Service: stopSelf()
    Gnirehtet-->>Network: Release stale VPN route
    Network-->>Android: Normal connectivity resumes
```

## Windows watcher

`auto_connect_watcher.ps1` polls the USB-only ADB transport quickly while disconnected and at a moderate rate while connected.

- Neither the launcher nor the watcher changes USB functions or enables MTP.
- The Android receiver starts the VPN from `USB_STATE connected=true` plus the ADB function bit; it does not wait for the much later `configured=true`.
- A USB absence is debounced for one second, then stops the desktop relay and ends the current cable session.
- If the companion package is missing, it tears down both sides instead of leaving a dead VPN.
- If `manual_disconnect.flag` exists, it does not reconnect during the current cable session.
- A physical disconnect clears the manual flag, so the next authorized computer connection starts automatically.
- If the device and companion app exist but `gnirehtet.exe` is absent, it starts the relay silently.
- The companion package is checked every two seconds, so uninstalling it promptly tears down the VPN and relay.
- The launcher registers the silent watcher in the current user's Windows `Run` key.

The script uses a named Windows mutex:

```text
Local\GnirehtetAutoConnectWatcherV9
```

This guarantees that repeated Connect actions cannot create multiple polling loops or overload ADB.

## State files

By default, state lives in `%USERPROFILE%\gnirehtet`:

| File | Meaning |
|---|---|
| `watcher_enabled_v9.flag` | Enables background automatic monitoring. |
| `manual_disconnect.flag` | Suppresses automatic reconnection only for the current attached-cable session. |
| `debug_watcher.log` | Diagnostic watcher activity. Recreated when the watcher starts. |

Set `GNIREHTET_HOME` to relocate the runtime directory.

## Android components

| Class | Responsibility |
|---|---|
| `MainActivity` / `MainScreen` | Permission and monitor-status interface. |
| `DisconnectService` | Foreground service and dynamic USB-disconnect receiver. |
| `PowerConnectionReceiver` | Starts the monitor in response to an eligible USB ADB state change. |
| `MonitorCommandReceiver` | Receives explicit START/STOP broadcasts from the Windows launcher. |
| `BootReceiver` | Restarts monitoring after boot only when USB state and the manual override allow it. |
| `MonitorState` | Reads USB device-mode state and persists the session and manual-stop preferences. |

## Permissions

| Permission / operation | Why it is used |
|---|---|
| `FOREGROUND_SERVICE` | Keeps USB monitoring alive under Android background limits. |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Declares the USB-monitoring foreground-service purpose on modern Android. |
| `POST_NOTIFICATIONS` | Allows the required foreground-service notification on Android 13+. |
| `SYSTEM_ALERT_WINDOW` | Helps the service launch Gnirehtet's STOP activity under background-launch restrictions. |
| `WRITE_SECURE_SETTINGS` | Protected permission provisioned over ADB for reliable Gnirehtet control. |
| `RECEIVE_BOOT_COMPLETED` | Restores an eligible monitor after the phone boots. |

## Manual disconnect behavior

An intentional desktop Disconnect is different from pulling the cable. The launcher creates `manual_disconnect.flag` before terminating Gnirehtet, which prevents the watcher from racing and starting it again while that cable remains attached. Connect explicitly removes the flag. A physical USB absence also ends the cable session and clears the override, so a later computer connection starts automatically.

## Failure-safe behavior

The design prefers a disconnected tunnel over a stale VPN:

- Missing phone: stop the relay.
- Missing companion app: stop Android Gnirehtet and the Windows relay.
- Physical USB disconnect: stop the Android VPN and monitoring service.
- Repeated launcher actions: mutex keeps one watcher.
- Intentional disconnect: session flag suppresses reconnect until Start or a physical unplug/replug.

## Third-party boundary

This project automates and complements Gnirehtet; it does not modify or redistribute the Gnirehtet source or binaries. Gnirehtet remains an independent Genymobile project under Apache-2.0.
