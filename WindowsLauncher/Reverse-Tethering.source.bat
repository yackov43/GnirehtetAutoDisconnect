@echo off
setlocal
title Universal USB Internet Sharing
color 0A

if defined GNIREHTET_PROJECT_DIR (
    set "PROJECT_DIR=%GNIREHTET_PROJECT_DIR%"
) else (
    set "PROJECT_DIR=%~dp0..\"
)

if defined GNIREHTET_HOME (
    set "RUNTIME_DIR=%GNIREHTET_HOME%"
) else (
    set "RUNTIME_DIR=%USERPROFILE%\gnirehtet"
)

set "GNIREHTET_EXE=%RUNTIME_DIR%\gnirehtet-rust-win64\gnirehtet.exe"
set "COMPANION_APK=%PROJECT_DIR%CompiledAssets\GnirehtetAutoDisconnect_app-debug.apk"
set "COMPANION_VERSION_CODE=9"
set "RUN_SILENT=%RUNTIME_DIR%\run_silent.vbs"
set "RUN_WATCHER_SILENT=%RUNTIME_DIR%\run_watcher_silent.vbs"
set "WATCHER_FLAG=%RUNTIME_DIR%\watcher_enabled_v9.flag"
set "V8_WATCHER_FLAG=%RUNTIME_DIR%\watcher_enabled_v8.flag"
set "V7_WATCHER_FLAG=%RUNTIME_DIR%\watcher_enabled_v7.flag"
set "V6_WATCHER_FLAG=%RUNTIME_DIR%\watcher_enabled_v6.flag"
set "V5_WATCHER_FLAG=%RUNTIME_DIR%\watcher_enabled_v5.flag"
set "V4_WATCHER_FLAG=%RUNTIME_DIR%\watcher_enabled_v4.flag"
set "V3_WATCHER_FLAG=%RUNTIME_DIR%\watcher_enabled_v3.flag"
set "V2_WATCHER_FLAG=%RUNTIME_DIR%\watcher_enabled_v2.flag"
set "LEGACY_WATCHER_FLAG=%RUNTIME_DIR%\watcher_enabled.flag"
set "MANUAL_FLAG=%RUNTIME_DIR%\manual_disconnect.flag"
set "ADB_EXE="
for /f "delims=" %%A in ('where adb 2^>NUL') do if not defined ADB_EXE set "ADB_EXE=%%A"

:main_menu
cls
echo ======================================================
echo           UNIVERSAL USB INTERNET SHARING
echo ======================================================
echo  [1] Connection Settings (Connect / Disconnect)
echo  [2] Check Connection Status
echo  [3] Exit
echo ======================================================
set /p choice="Select option (1-3): "

if "%choice%"=="1" goto connection_submenu
if "%choice%"=="2" goto status_tether
if "%choice%"=="3" exit /b 0
goto main_menu

:connection_submenu
cls
echo ======================================================
echo               CONNECTION SETTINGS
echo ======================================================
echo  [1] Connect Phone to Internet
echo  [2] Disconnect Phone from Internet
echo  [3] Back to Main Menu
echo ======================================================
set /p subchoice1="Select option (1-3): "

if "%subchoice1%"=="1" goto start_tether
if "%subchoice1%"=="2" goto stop_tether
if "%subchoice1%"=="3" goto main_menu
goto connection_submenu

:start_tether
cls
set "PERMISSION_RETRY_DONE=0"
:: A manual disconnect is sticky while the phone remains connected.
:: Choosing Connect is the explicit action that clears that state.
del /q "%MANUAL_FLAG%" >nul 2>&1

set "GNIREHTET_ALREADY_RUNNING=0"
tasklist /fi "imagename eq gnirehtet.exe" 2>NUL | find /i "gnirehtet.exe" >NUL
if %ERRORLEVEL%==0 (
    set "GNIREHTET_ALREADY_RUNNING=1"
)

echo Checking for connected Android devices...
where adb >NUL 2>&1
if not %ERRORLEVEL%==0 (
    echo.
    echo ERROR: ADB was not found in PATH.
    echo Install Android Platform Tools or add adb.exe to PATH.
    echo.
    pause
    goto main_menu
)
set "ADB_EXE="
for /f "delims=" %%A in ('where adb 2^>NUL') do if not defined ADB_EXE set "ADB_EXE=%%A"
if not defined ADB_EXE (
    echo.
    echo ERROR: ADB executable path could not be resolved.
    pause
    goto main_menu
)
> "%RUNTIME_DIR%\adb_path.txt" echo %ADB_EXE%

if not exist "%GNIREHTET_EXE%" (
    echo.
    echo ERROR: Gnirehtet was not found at:
    echo %GNIREHTET_EXE%
    echo See the README installation guide.
    echo.
    pause
    goto main_menu
)

:: -d explicitly requires a USB transport, so wireless ADB and charging-only
:: connections cannot be mistaken for the Gnirehtet data cable.
"%ADB_EXE%" -d get-state 2>NUL | findstr /x /i "device" >NUL
if not %ERRORLEVEL%==0 (
    echo.
    echo ERROR: No Android device detected!
    echo Please connect an Android phone via USB and enable USB Debugging.
    echo.
    echo Press any key to return to Main Menu...
    pause >nul
    goto main_menu
)

:: Pause the already-running watcher while installing and provisioning. Multiple
:: simultaneous package/status requests can make Samsung's ADB transport reset
:: during package installation.
del /q "%WATCHER_FLAG%" >nul 2>&1

echo Ensuring client app is installed on connected device...
if "%GNIREHTET_ALREADY_RUNNING%"=="0" (
    "%GNIREHTET_EXE%" install >nul 2>&1
)

echo Checking Auto Disconnect companion app version...
if not exist "%COMPANION_APK%" (
    echo enabled > "%WATCHER_FLAG%"
    echo ERROR: Companion APK not found at:
    echo %COMPANION_APK%
    pause
    goto main_menu
)
"%ADB_EXE%" -d shell dumpsys package com.example.gnirehtetautodisconnect 2>NUL | findstr /c:"versionCode=%COMPANION_VERSION_CODE% " >NUL
if not %ERRORLEVEL%==0 (
    echo Installing or updating Auto Disconnect companion app...
    "%ADB_EXE%" -d install -r "%COMPANION_APK%" >NUL 2>&1
    :: Some devices briefly reset ADB after committing an APK. Treat the installed
    :: package/version as the source of truth after the transport recovers.
    call :wait_for_usb_adb
    if errorlevel 1 goto install_error
    "%ADB_EXE%" -d shell dumpsys package com.example.gnirehtetautodisconnect 2>NUL | findstr /c:"versionCode=%COMPANION_VERSION_CODE% " >NUL
    if errorlevel 1 goto install_error
) else (
    echo Companion app is already current; skipping reinstall.
)

:grant_companion_permissions
call :wait_for_usb_adb
if errorlevel 1 goto permission_error
echo Granting companion app permissions dynamically...
"%ADB_EXE%" -d shell pm grant --user 0 com.example.gnirehtetautodisconnect android.permission.WRITE_SECURE_SETTINGS >NUL 2>&1
"%ADB_EXE%" -d shell pm grant --user 0 com.example.gnirehtetautodisconnect android.permission.POST_NOTIFICATIONS >NUL 2>&1
"%ADB_EXE%" -d shell appops set com.example.gnirehtetautodisconnect SYSTEM_ALERT_WINDOW allow >NUL 2>&1
"%ADB_EXE%" -d shell appops set com.genymobile.gnirehtet ACTIVATE_VPN allow >NUL 2>&1
"%ADB_EXE%" -d shell dumpsys deviceidle whitelist +com.genymobile.gnirehtet >NUL 2>&1
"%ADB_EXE%" -d shell dumpsys deviceidle whitelist +com.example.gnirehtetautodisconnect >NUL 2>&1
"%ADB_EXE%" -d shell am set-standby-bucket com.genymobile.gnirehtet active >NUL 2>&1
"%ADB_EXE%" -d shell am set-standby-bucket com.example.gnirehtetautodisconnect active >NUL 2>&1

echo Verifying companion app permissions...
"%ADB_EXE%" -d shell dumpsys package com.example.gnirehtetautodisconnect 2>NUL | findstr /c:"android.permission.WRITE_SECURE_SETTINGS: granted=true" >NUL
if errorlevel 1 goto permission_retry
"%ADB_EXE%" -d shell dumpsys package com.example.gnirehtetautodisconnect 2>NUL | findstr /c:"android.permission.POST_NOTIFICATIONS: granted=true" >NUL
if errorlevel 1 goto permission_retry
"%ADB_EXE%" -d shell appops get com.example.gnirehtetautodisconnect SYSTEM_ALERT_WINDOW 2>NUL | findstr /i "allow" >NUL
if errorlevel 1 goto permission_retry
"%ADB_EXE%" -d shell appops get com.genymobile.gnirehtet ACTIVATE_VPN 2>NUL | findstr /i "allow" >NUL
if errorlevel 1 goto permission_retry
goto permissions_ready

:permission_retry
if "%PERMISSION_RETRY_DONE%"=="1" goto permission_error
set "PERMISSION_RETRY_DONE=1"
goto grant_companion_permissions

:permissions_ready
echo Connecting...
:: Disable any already-running older watcher, then enable synchronized watcher v9.
:: Older processes may remain dormant until reboot, but they can no longer reconnect
:: through a wireless ADB transport.
del /q "%LEGACY_WATCHER_FLAG%" >nul 2>&1
del /q "%V2_WATCHER_FLAG%" >nul 2>&1
del /q "%V3_WATCHER_FLAG%" >nul 2>&1
del /q "%V4_WATCHER_FLAG%" >nul 2>&1
del /q "%V5_WATCHER_FLAG%" >nul 2>&1
del /q "%V6_WATCHER_FLAG%" >nul 2>&1
del /q "%V7_WATCHER_FLAG%" >nul 2>&1
del /q "%V8_WATCHER_FLAG%" >nul 2>&1
echo enabled > "%WATCHER_FLAG%"
wscript.exe "%RUN_WATCHER_SILENT%"

:: ADB itself proves that this is a computer data connection. USB functions are
:: never changed by the launcher or watcher.
"%ADB_EXE%" -d shell am broadcast --user 0 -f 0x20 -a com.example.gnirehtetautodisconnect.START_MONITOR -n com.example.gnirehtetautodisconnect/.MonitorCommandReceiver >NUL 2>&1
ping 127.0.0.1 -n 2 >NUL
"%ADB_EXE%" -d shell dumpsys activity services com.example.gnirehtetautodisconnect 2>NUL | findstr /i "DisconnectService" >NUL
if errorlevel 1 (
    "%ADB_EXE%" -d shell am start-foreground-service --user 0 -n com.example.gnirehtetautodisconnect/.DisconnectService >NUL 2>&1
    ping 127.0.0.1 -n 2 >NUL
)
"%ADB_EXE%" -d shell dumpsys activity services com.example.gnirehtetautodisconnect 2>NUL | findstr /i "DisconnectService" >NUL
if errorlevel 1 goto monitor_start_error

"%GNIREHTET_EXE%" start >NUL 2>&1
ping 127.0.0.1 -n 2 >NUL
"%ADB_EXE%" -d shell dumpsys activity services com.genymobile.gnirehtet 2>NUL | findstr /i "GnirehtetService" >NUL
if errorlevel 1 goto vpn_start_error

echo.
echo Phone connected to internet successfully!
echo.
echo Press any key to return to Main Menu...
pause >nul
goto main_menu

:permission_error
echo enabled > "%WATCHER_FLAG%"
echo.
echo ERROR: Required companion-app permissions were not granted.
echo Unlock the phone, then run Connect again.
echo.
pause
goto main_menu

:install_error
echo enabled > "%WATCHER_FLAG%"
echo.
echo ERROR: Could not verify the companion app after installation.
echo Keep the USB data cable connected and run Connect again.
echo.
pause
goto main_menu

:monitor_start_error
echo.
echo ERROR: The Android disconnect monitor did not start.
echo Unlock the phone and disable battery restrictions for the companion app.
echo.
pause
goto main_menu

:vpn_start_error
echo.
echo ERROR: The Android Gnirehtet VPN service did not start.
echo Keep the phone connected and run Connect again.
echo.
pause
goto main_menu

:stop_tether
cls
echo Disconnecting...
:: Set the flag BEFORE killing gnirehtet so the background watcher cannot
:: race with this command and immediately start the VPN again.
type nul > "%MANUAL_FLAG%"
taskkill /f /im gnirehtet.exe >nul 2>&1
"%GNIREHTET_EXE%" stop >nul 2>&1
"%ADB_EXE%" -d shell am force-stop --user 0 com.genymobile.gnirehtet >nul 2>&1
:: Stop monitoring without force-stopping the app, so the next cable connection
:: can automatically wake it again.
"%ADB_EXE%" -d shell am broadcast --user 0 -a com.example.gnirehtetautodisconnect.STOP_MONITOR -n com.example.gnirehtetautodisconnect/.MonitorCommandReceiver >nul 2>&1
echo.
echo Phone disconnected from internet successfully!
echo.
echo Press any key to return to Main Menu...
pause >nul
goto main_menu

:wait_for_usb_adb
set /a ADB_WAIT_COUNT=0
:wait_for_usb_adb_loop
"%ADB_EXE%" -d get-state 2>NUL | findstr /x /i "device" >NUL
if not errorlevel 1 exit /b 0
set /a ADB_WAIT_COUNT+=1
if %ADB_WAIT_COUNT% GEQ 40 exit /b 1
ping 127.0.0.1 -n 2 >NUL
goto wait_for_usb_adb_loop

:status_tether
cls
echo ======================================================
echo                  STATUS SUMMARY
echo ======================================================
echo.
tasklist /fi "imagename eq gnirehtet.exe" 2>NUL | find /i "gnirehtet.exe" >NUL
if %ERRORLEVEL%==0 (
    echo   [1] Internet Connection : CONNECTED
) else (
    echo   [1] Internet Connection : DISCONNECTED
)
echo   [2] Auto-Connect Mode   : ENABLED (Forced)
echo.
echo ======================================================
echo.
echo Press any key to return to Main Menu...
pause >nul
goto main_menu
