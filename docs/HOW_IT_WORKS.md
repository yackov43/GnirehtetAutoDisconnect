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

Android publishes `ACTION_POWER_DISCONNECTED`. The foreground service's dynamic receiver handles the event while the manifest receiver manages service lifecycle state.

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

`auto_connect_watcher.ps1` runs every two seconds while `watcher_enabled.flag` exists.

- If no authorized device exists, it stops the desktop relay and clears a stale manual-disconnect flag.
- If the companion package is missing, it tears down both sides instead of leaving a dead VPN.
- If `manual_disconnect.flag` exists, it does not reconnect.
- If the device and companion app exist but `gnirehtet.exe` is absent, it starts the relay silently.

The script uses a named Windows mutex:

```text
Local\GnirehtetAutoConnectWatcher
```

This guarantees that repeated Connect actions cannot create multiple polling loops or overload ADB.

## State files

By default, state lives in `%USERPROFILE%\gnirehtet`:

| File | Meaning |
|---|---|
| `watcher_enabled.flag` | Enables background automatic monitoring. |
| `manual_disconnect.flag` | Suppresses automatic reconnection until Connect is chosen again or USB is physically removed. |
| `debug_watcher.log` | Diagnostic watcher activity. Recreated when the watcher starts. |

Set `GNIREHTET_HOME` to relocate the runtime directory.

## Android components

| Class | Responsibility |
|---|---|
| `MainActivity` / `MainScreen` | Permission and monitor-status interface. |
| `DisconnectService` | Foreground service and dynamic USB-disconnect receiver. |
| `PowerConnectionReceiver` | Starts or stops the monitor in response to power connection changes. |
| `MonitorCommandReceiver` | Receives explicit START/STOP broadcasts from the Windows launcher. |
| `BootReceiver` | Restarts monitoring after boot only when USB state and the manual override allow it. |
| `MonitorState` | Reads USB power state and persists the manual-stop preference. |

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

An intentional desktop Disconnect is different from pulling the cable. The launcher creates `manual_disconnect.flag` before terminating Gnirehtet, which prevents the watcher from racing and starting it again. Connect explicitly removes the flag.

When USB is physically absent, the watcher clears the flag so the next real cable connection begins a fresh monitoring cycle.

## Failure-safe behavior

The design prefers a disconnected tunnel over a stale VPN:

- Missing phone: stop the relay.
- Missing companion app: stop Android Gnirehtet and the Windows relay.
- Physical USB disconnect: stop the Android VPN and monitoring service.
- Repeated launcher actions: mutex keeps one watcher.
- Intentional disconnect: persistent flag suppresses reconnect.

## Third-party boundary

This project automates and complements Gnirehtet; it does not modify or redistribute the Gnirehtet source or binaries. Gnirehtet remains an independent Genymobile project under Apache-2.0.
