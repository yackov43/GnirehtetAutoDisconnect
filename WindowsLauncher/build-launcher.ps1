$ErrorActionPreference = "Stop"

$launcherDir = Split-Path -Parent $PSCommandPath
$projectDir = Split-Path -Parent $launcherDir
$compiler = Join-Path $env:WINDIR "Microsoft.NET\Framework64\v4.0.30319\csc.exe"

if (-not (Test-Path -LiteralPath $compiler)) {
    throw "C# compiler not found: $compiler"
}

$arguments = @(
    "/nologo"
    "/target:exe"
    "/optimize+"
    "/win32icon:$(Join-Path $projectDir 'CompiledAssets\tether.ico')"
    "/resource:$(Join-Path $launcherDir 'Reverse-Tethering.source.bat'),ReverseTethering.Script.bat"
    "/resource:$(Join-Path $projectDir 'auto_connect_watcher.ps1'),ReverseTethering.AutoConnectWatcher.ps1"
    "/resource:$(Join-Path $projectDir 'run_silent.vbs'),ReverseTethering.RunSilent.vbs"
    "/resource:$(Join-Path $projectDir 'run_watcher_silent.vbs'),ReverseTethering.RunWatcherSilent.vbs"
    "/out:$(Join-Path $projectDir 'Reverse-Tethering.exe')"
    (Join-Path $launcherDir "ReverseTetheringLauncher.cs")
)

& $compiler $arguments
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

Write-Host "Built $(Join-Path $projectDir 'Reverse-Tethering.exe')"
