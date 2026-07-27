$watcherMutexCreated = $false
$watcherMutex = [System.Threading.Mutex]::new(
    $true,
    "Local\GnirehtetAutoConnectWatcherV9",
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
    "[$((Get-Date).ToString('HH:mm:ss.fff'))] $msg" |
        Out-File -FilePath $logFile -Append -ErrorAction SilentlyContinue
}

function Stop-Gnirehtet {
    Get-Process -Name "gnirehtet" -ErrorAction SilentlyContinue |
        Stop-Process -Force -ErrorAction SilentlyContinue
    if (Test-Path $gnirehtetExe) {
        & $gnirehtetExe stop >$null 2>&1
    }
}

Log-Msg "Starting synchronized watcher v9..."

$gnirehtetExe = Join-Path $runtimeDir "gnirehtet-rust-win64\gnirehtet.exe"
$vbsPath = Join-Path $runtimeDir "run_silent.vbs"
$flagFile = Join-Path $runtimeDir "watcher_enabled_v9.flag"
$manualDisconnectFlag = Join-Path $runtimeDir "manual_disconnect.flag"
$adbPathFile = Join-Path $runtimeDir "adb_path.txt"
$adbExe = "adb"
if (Test-Path -LiteralPath $adbPathFile) {
    $configuredAdbPath = (Get-Content -LiteralPath $adbPathFile -Raw).Trim()
    if ($configuredAdbPath -and (Test-Path -LiteralPath $configuredAdbPath)) {
        $adbExe = $configuredAdbPath
    }
}
Log-Msg "Using ADB executable: $adbExe"

$connectedSessionActive = $false
$monitorSignaledForUsbConnection = $false
$usbAbsenceHandled = $false
$deviceMissingSince = $null
$lastLoggedUsbPresence = $null
$appInstalled = $false
$appAbsenceHandled = $false
$nextAppCheck = [DateTime]::MinValue
$androidManualStop = $null
$nextControlCheck = [DateTime]::MinValue
$forceStartForNewUsbSession = $false
$nextVpnHealthCheck = [DateTime]::MinValue

# ADB can briefly report no USB transport while Windows is servicing the device.
# A one-second debounce filters single-poll glitches while still ending a real
# cable session promptly. If ADB is unavailable longer than that, Gnirehtet cannot
# carry traffic anyway; stop it and create a fresh session when USB returns.
$disconnectGraceMilliseconds = 1000
$disconnectedPollMilliseconds = 150
$connectedPollMilliseconds = 400
$appRecheckSeconds = 2
$controlRecheckMilliseconds = 750
$vpnHealthCheckSeconds = 2

try {
    while ($true) {
        if (-not (Test-Path $flagFile)) {
            Start-Sleep -Seconds 1
            continue
        }

        # -d accepts only a USB transport. A wireless ADB device must never be
        # mistaken for the USB data cable that carries Gnirehtet.
        $adbState = & $adbExe -d get-state 2>$null
        $hasDevice = ($LASTEXITCODE -eq 0 -and ($adbState -join "").Trim() -eq "device")

        if ($null -eq $lastLoggedUsbPresence -or $lastLoggedUsbPresence -ne $hasDevice) {
            Log-Msg "USB ADB presence changed to $hasDevice (state: $($adbState -join ' | '))"
            $lastLoggedUsbPresence = $hasDevice
        }

        if (-not $hasDevice) {
            if ($null -eq $deviceMissingSince) {
                $deviceMissingSince = Get-Date
            }

            $absenceMilliseconds = ((Get-Date) - $deviceMissingSince).TotalMilliseconds
            if ($connectedSessionActive -and $absenceMilliseconds -lt $disconnectGraceMilliseconds) {
                Start-Sleep -Milliseconds $disconnectedPollMilliseconds
                continue
            }

            $connectedSessionActive = $false
            $monitorSignaledForUsbConnection = $false
            $appInstalled = $false
            $nextAppCheck = [DateTime]::MinValue
            $androidManualStop = $null
            $nextControlCheck = [DateTime]::MinValue
            $nextVpnHealthCheck = [DateTime]::MinValue

            if (-not $usbAbsenceHandled) {
                Log-Msg "USB transport is absent for $([int]$absenceMilliseconds) ms; stopping Gnirehtet."
                Stop-Gnirehtet
                Remove-Item -Path $manualDisconnectFlag -Force -ErrorAction SilentlyContinue
                $forceStartForNewUsbSession = $true

                $usbAbsenceHandled = $true
            }

            Start-Sleep -Milliseconds $disconnectedPollMilliseconds
            continue
        }

        if (-not $connectedSessionActive) {
            Log-Msg "Authorized USB transport detected; starting the connection immediately."
            $connectedSessionActive = $true
            $monitorSignaledForUsbConnection = $false
            $nextAppCheck = [DateTime]::MinValue
            $androidManualStop = $null
            $nextControlCheck = [DateTime]::MinValue
            $nextVpnHealthCheck = [DateTime]::MinValue
        }

        $deviceMissingSince = $null
        $usbAbsenceHandled = $false

        # Package enumeration is relatively expensive on some phones. Check once
        # when a cable session starts and then only occasionally, not every loop.
        if ((Get-Date) -ge $nextAppCheck) {
            $appCheck = & $adbExe -d shell pm path com.example.gnirehtetautodisconnect 2>$null
            $appInstalled = (
                $LASTEXITCODE -eq 0 -and
                ($appCheck -join "`n") -match 'package:'
            )
            $nextAppCheck = (Get-Date).AddSeconds(
                $(if ($appInstalled) { $appRecheckSeconds } else { 3 })
            )
            Log-Msg "Companion app installed: $appInstalled"
        }

        if (-not $appInstalled) {
            # A reinstall creates a fresh app process and clears its foreground
            # service. Ensure the monitor signal is sent again when the package
            # becomes available, even if the USB cable never moved.
            $monitorSignaledForUsbConnection = $false
            if (-not $appAbsenceHandled) {
                Log-Msg "Companion app is unavailable; stopping Android VPN and desktop relay."
                Stop-Gnirehtet
                & $adbExe -d shell am force-stop --user 0 com.genymobile.gnirehtet >$null 2>&1
                $appAbsenceHandled = $true
            }
            Start-Sleep -Milliseconds $connectedPollMilliseconds
            continue
        }
        $appAbsenceHandled = $false

        if ($forceStartForNewUsbSession) {
            Log-Msg "Fresh USB session detected; clearing the previous cable-session Stop state."
            Remove-Item -Path $manualDisconnectFlag -Force -ErrorAction SilentlyContinue
            $androidManualStop = $false
            $monitorSignaledForUsbConnection = $false
            # Let the START command below clear Android's persisted manual state
            # before the next status query can observe the old session.
            $nextControlCheck = (Get-Date).AddSeconds(2)
            $forceStartForNewUsbSession = $false
        }

        # Keep controls in the Android app and Windows watcher synchronized.
        # Result 2 means the user pressed Stop in the app; result 1 means Start
        # is allowed. This makes the app control the desktop relay as well as its
        # own foreground service.
        if ((Get-Date) -ge $nextControlCheck) {
            $controlOutput = & $adbExe -d shell am broadcast --user 0 `
                -a com.example.gnirehtetautodisconnect.QUERY_STATUS `
                -n com.example.gnirehtetautodisconnect/.MonitorCommandReceiver 2>&1
            $controlText = ($controlOutput -join " ")
            $nextControlCheck = (Get-Date).AddMilliseconds($controlRecheckMilliseconds)

            if ($LASTEXITCODE -eq 0 -and $controlText -match 'result=2') {
                if ($androidManualStop -ne $true) {
                    Log-Msg "Android app requested Stop; stopping the desktop relay."
                    Set-Content -Path $manualDisconnectFlag -Value "" -ErrorAction SilentlyContinue
                    Stop-Gnirehtet
                    # Gnirehtet's CLOSE_VPN intent can leave its sticky Android
                    # service/process alive. Force-stop it over the already-authorized
                    # USB transport so the VPN indicator and service are fully gone.
                    & $adbExe -d shell am force-stop --user 0 com.genymobile.gnirehtet >$null 2>&1
                }
                $androidManualStop = $true
            } elseif ($LASTEXITCODE -eq 0 -and $controlText -match 'result=1') {
                if ($androidManualStop -eq $true) {
                    Log-Msg "Android app requested Start; automatic relay startup is enabled."
                    Remove-Item -Path $manualDisconnectFlag -Force -ErrorAction SilentlyContinue
                }
                $androidManualStop = $false
                if ($monitorSignaledForUsbConnection) {
                    $monitorServiceState = & $adbExe -d shell dumpsys activity services `
                        com.example.gnirehtetautodisconnect 2>$null
                    if (($monitorServiceState -join "`n") -notmatch 'DisconnectService') {
                        # STOP can race between the status response above and this
                        # service check. Confirm the state again before restarting,
                        # otherwise a stale "allowed" response could undo the click.
                        Start-Sleep -Milliseconds 300
                        $confirmControl = & $adbExe -d shell am broadcast --user 0 `
                            -a com.example.gnirehtetautodisconnect.QUERY_STATUS `
                            -n com.example.gnirehtetautodisconnect/.MonitorCommandReceiver 2>&1
                        if (($confirmControl -join " ") -match 'result=1') {
                            Log-Msg "Android monitor stopped while USB is still present; scheduling a restart."
                            $monitorSignaledForUsbConnection = $false
                        }
                    }
                }
            }
        }

        if (Test-Path $manualDisconnectFlag) {
            Start-Sleep -Milliseconds $connectedPollMilliseconds
            continue
        }

        if (-not $monitorSignaledForUsbConnection) {
            Log-Msg "Signaling the confirmed USB session to the Android monitor."
            & $adbExe -d shell am broadcast --user 0 `
                -f 0x20 `
                -a com.example.gnirehtetautodisconnect.START_MONITOR `
                -n com.example.gnirehtetautodisconnect/.MonitorCommandReceiver >$null 2>&1
            if ($LASTEXITCODE -eq 0) {
                Start-Sleep -Milliseconds 300
                $monitorServiceState = & $adbExe -d shell dumpsys activity services `
                    com.example.gnirehtetautodisconnect 2>$null
                if (($monitorServiceState -join "`n") -match 'DisconnectService') {
                    $monitorSignaledForUsbConnection = $true
                    Log-Msg "Android disconnect monitor is running."
                } else {
                    Log-Msg "Monitor broadcast was delivered but the service is not running; retrying directly."
                    & $adbExe -d shell am start-foreground-service --user 0 `
                        -n com.example.gnirehtetautodisconnect/.DisconnectService >$null 2>&1
                    Start-Sleep -Milliseconds 300
                    $monitorServiceState = & $adbExe -d shell dumpsys activity services `
                        com.example.gnirehtetautodisconnect 2>$null
                    $monitorSignaledForUsbConnection = (
                        ($monitorServiceState -join "`n") -match 'DisconnectService'
                    )
                    if (-not $monitorSignaledForUsbConnection) {
                        Log-Msg "Android monitor is still unavailable; it will be retried."
                    }
                }
            } else {
                Log-Msg "Monitor signal failed; it will be retried."
            }
        }

        if (-not (Get-Process -Name "gnirehtet" -ErrorAction SilentlyContinue)) {
            Log-Msg "Gnirehtet is not running; starting it."
            Start-Process "wscript.exe" -ArgumentList "`"$vbsPath`"" -WindowStyle Hidden
        }

        if ((Get-Date) -ge $nextVpnHealthCheck) {
            $androidVpnState = & $adbExe -d shell dumpsys activity services `
                com.genymobile.gnirehtet 2>$null
            if (($androidVpnState -join "`n") -notmatch 'GnirehtetService') {
                $vpnControl = & $adbExe -d shell am broadcast --user 0 `
                    -a com.example.gnirehtetautodisconnect.QUERY_STATUS `
                    -n com.example.gnirehtetautodisconnect/.MonitorCommandReceiver 2>&1
                if (($vpnControl -join " ") -match 'result=1') {
                    Log-Msg "Android Gnirehtet VPN service is missing; starting the client."
                    & $gnirehtetExe start >$null 2>&1
                }
            }
            $nextVpnHealthCheck = (Get-Date).AddSeconds($vpnHealthCheckSeconds)
        }

        Start-Sleep -Milliseconds $connectedPollMilliseconds
    }
}
finally {
    $watcherMutex.ReleaseMutex()
    $watcherMutex.Dispose()
}
