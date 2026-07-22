Set Fso = CreateObject("Scripting.FileSystemObject")
Set WshShell = CreateObject("WScript.Shell")
RuntimeDir = Fso.GetParentFolderName(WScript.ScriptFullName)
WatcherScript = Fso.BuildPath(RuntimeDir, "auto_connect_watcher.ps1")
WshShell.Run "pwsh.exe -NoProfile -ExecutionPolicy Bypass -File """ & WatcherScript & """", 0, False
