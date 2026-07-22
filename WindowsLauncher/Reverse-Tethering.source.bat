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
set "RUN_SILENT=%RUNTIME_DIR%\run_silent.vbs"
set "RUN_WATCHER_SILENT=%RUNTIME_DIR%\run_watcher_silent.vbs"
set "WATCHER_FLAG=%RUNTIME_DIR%\watcher_enabled.flag"
set "MANUAL_FLAG=%RUNTIME_DIR%\manual_disconnect.flag"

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
:: A manual disconnect is sticky while the phone remains connected.
:: Choosing Connect is the explicit action that clears that state.
del /q "%MANUAL_FLAG%" >nul 2>&1

tasklist /fi "imagename eq gnirehtet.exe" 2>NUL | find /i "gnirehtet.exe" >NUL
if %ERRORLEVEL%==0 (
    echo.
    echo Phone is already connected to internet!
    echo.
    echo Press any key to return to Main Menu...
    pause >nul
    goto main_menu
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

if not exist "%GNIREHTET_EXE%" (
    echo.
    echo ERROR: Gnirehtet was not found at:
    echo %GNIREHTET_EXE%
    echo See the README installation guide.
    echo.
    pause
    goto main_menu
)

adb devices | findstr /v "List of devices attached" | findstr /i "device" >NUL
if not %ERRORLEVEL%==0 (
    echo.
    echo ERROR: No Android device detected!
    echo Please connect an Android phone via USB and enable USB Debugging.
    echo.
    echo Press any key to return to Main Menu...
    pause >nul
    goto main_menu
)

echo Ensuring client app is installed on connected device...
"%GNIREHTET_EXE%" install >nul 2>&1

echo Checking for Auto Disconnect companion app...
adb shell pm list packages --user 0 | findstr "com.example.gnirehtetautodisconnect" >NUL
if not %ERRORLEVEL%==0 (
    echo.
    echo Installing Gnirehtet Auto Disconnect companion app...
    if not exist "%COMPANION_APK%" (
        echo ERROR: Companion APK not found at:
        echo %COMPANION_APK%
        pause
        goto main_menu
    )
    adb install -r "%COMPANION_APK%" >NUL
    if %ERRORLEVEL%==0 (
        echo Companion app installed successfully!
    )
)

echo Granting companion app permissions dynamically...
adb shell pm grant --user 0 com.example.gnirehtetautodisconnect android.permission.WRITE_SECURE_SETTINGS >NUL 2>&1
adb shell pm grant --user 0 com.example.gnirehtetautodisconnect android.permission.POST_NOTIFICATIONS >NUL 2>&1
adb shell appops set com.example.gnirehtetautodisconnect SYSTEM_ALERT_WINDOW allow >NUL 2>&1
adb shell dumpsys deviceidle whitelist +com.genymobile.gnirehtet >NUL 2>&1
adb shell dumpsys deviceidle whitelist +com.example.gnirehtetautodisconnect >NUL 2>&1
adb shell am set-standby-bucket com.genymobile.gnirehtet active >NUL 2>&1
adb shell am set-standby-bucket com.example.gnirehtetautodisconnect active >NUL 2>&1

echo Connecting...
:: Force-enable watcher flag behind the scenes
echo enabled > "%WATCHER_FLAG%"
wscript.exe "%RUN_SILENT%"
wscript.exe "%RUN_WATCHER_SILENT%"

:: Keep the Android app's Start/Stop Monitor button in sync with desktop Connect.
adb shell am broadcast --user 0 -a com.example.gnirehtetautodisconnect.START_MONITOR -n com.example.gnirehtetautodisconnect/.MonitorCommandReceiver >NUL 2>&1

echo.
echo Phone connected to internet successfully!
echo.
echo Press any key to return to Main Menu...
pause >nul
goto main_menu

:stop_tether
cls
echo Disconnecting...
:: Set the flag BEFORE killing gnirehtet so the background watcher cannot
:: race with this command and immediately start the VPN again.
type nul > "%MANUAL_FLAG%"
taskkill /f /im gnirehtet.exe >nul 2>&1
"%GNIREHTET_EXE%" stop >nul 2>&1
adb shell am force-stop --user 0 com.genymobile.gnirehtet >nul 2>&1
:: Stop monitoring without force-stopping the app, so the next cable connection
:: can automatically wake it again.
adb shell am broadcast --user 0 -a com.example.gnirehtetautodisconnect.STOP_MONITOR -n com.example.gnirehtetautodisconnect/.MonitorCommandReceiver >nul 2>&1
echo.
echo Phone disconnected from internet successfully!
echo.
echo Press any key to return to Main Menu...
pause >nul
goto main_menu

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
