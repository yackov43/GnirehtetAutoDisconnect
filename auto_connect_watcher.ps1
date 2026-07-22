$watcherMutexCreated = $false
$watcherMutex = [System.Threading.Mutex]::new(
    $true,
    "Local\GnirehtetAutoConnectWatcher",
    [ref]$watcherMutexCreated
)

# A Connect action may be triggered more than once. Keep exactly one watcher
# alive so concurrent loops do not overload ADB or race each other.
if (-not $watcherMutexCreated) {
    $watcherMutex.Dispose()
    exit 0
}

$runtimeDir = Split-Path -Parent $PSCommandPath
$logFile = Join-Path $runtimeDir "debug_watcher.log"
if (Test-Path $logFile) { Remove-Item $logFile -Force -ErrorAction SilentlyContinue }

function Log-Msg($msg) {
    "[$((Get-Date).ToString('HH:mm:ss'))] $msg" | Out-File -FilePath $logFile -Append -ErrorAction SilentlyContinue
}

Log-Msg "Starting watcher..."

$gnirehtetExe = Join-Path $runtimeDir "gnirehtet-rust-win64\gnirehtet.exe"
$vbsPath = Join-Path $runtimeDir "run_silent.vbs"
$flagFile = Join-Path $runtimeDir "watcher_enabled.flag"
$manualDisconnectFlag = Join-Path $runtimeDir "manual_disconnect.flag"

Log-Msg "flagFile path: $flagFile"
Log-Msg "Checking flagFile existence: $(Test-Path $flagFile)"

while ($true) {
    Start-Sleep -Seconds 2
    Log-Msg "Loop iteration started"

    if (-not (Test-Path $flagFile)) {
        Log-Msg "flagFile not found, continuing..."
        continue
    }

    Log-Msg "Running adb devices..."
    $adbRaw = & adb devices 2>$null
    Log-Msg "adb devices completed: $($adbRaw -join ' | ')"

    $matchedDevices = $adbRaw | Select-String -Pattern "\tdevice$|\sdevice$"
    $hasDevice = ($matchedDevices.Count -gt 0)
    Log-Msg "hasDevice: $hasDevice"

    if (-not $hasDevice) {
        Log-Msg "No device found. Killing gnirehtet..."
        cmd /c "taskkill /f /im gnirehtet.exe >nul 2>&1"
        & $gnirehtetExe stop 2>$null

        if (Test-Path $manualDisconnectFlag) {
            Remove-Item -Path $manualDisconnectFlag -Force -ErrorAction SilentlyContinue
        }
        continue
    }

    Log-Msg "Checking if app is installed..."
    $appCheck = & adb shell pm list packages --user 0 2>$null | Select-String -Pattern "com.example.gnirehtetautodisconnect"
    $appInstalled = ($null -ne $appCheck)
    Log-Msg "appInstalled: $appInstalled (appCheck: $appCheck)"

    if (-not $appInstalled) {
        Log-Msg "App is NOT installed! Initiating teardown..."
        Log-Msg "Sending STOP intent..."
        & adb shell am start --user 0 -a com.genymobile.gnirehtet.STOP -n com.genymobile.gnirehtet/.GnirehtetActivity >$null 2>&1
        Log-Msg "Force-stopping gnirehtet package..."
        & adb shell am force-stop --user 0 com.genymobile.gnirehtet >$null 2>&1
        Log-Msg "Killing gnirehtet.exe process on PC..."
        cmd /c "taskkill /f /im gnirehtet.exe >nul 2>&1"
        Log-Msg "Teardown completed"
        continue
    }

    Log-Msg "App is installed. Checking manual disconnect flag..."
    if (Test-Path $manualDisconnectFlag) {
        Log-Msg "manualDisconnectFlag exists, continuing..."
        continue
    }

    Log-Msg "Checking if gnirehtet.exe is running..."
    $isRunning = Get-Process -Name "gnirehtet" -ErrorAction SilentlyContinue
    Log-Msg "gnirehtet.exe running status: $($null -ne $isRunning)"
    if (-not $isRunning) {
        Log-Msg "gnirehtet.exe not running, starting it via VBS..."
        Start-Process "wscript.exe" -ArgumentList "`"$vbsPath`"" -WindowStyle Hidden
    }
}
