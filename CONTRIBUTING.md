# Contributing

Thank you for helping improve Gnirehtet Auto Disconnect.

## Before opening a change

1. Search existing issues.
2. Keep changes focused on one behavior.
3. Do not commit credentials, device serials, personal logs, build caches, or third-party binaries.
4. Preserve the separation between this project and the official Genymobile Gnirehtet project.

## Validation

For Android changes:

```powershell
cd AndroidSourceCode
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
.\gradlew.bat lintDebug --no-daemon
```

For Windows launcher or watcher changes:

```powershell
.\WindowsLauncher\build-launcher.ps1
'3' | .\Reverse-Tethering.exe
```

For presentation-video changes:

```powershell
cd VideoSourceCode
npm run check
```

Review the Studio preview before rendering a replacement MP4.

## Pull requests

Describe:

- what changed;
- why it is needed;
- user-visible impact;
- validation performed; and
- Android/Windows versions tested.

Screenshots or short recordings are welcome for UI and workflow changes.
