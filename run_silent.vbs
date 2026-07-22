Set Fso = CreateObject("Scripting.FileSystemObject")
Set WshShell = CreateObject("WScript.Shell")
RuntimeDir = Fso.GetParentFolderName(WScript.ScriptFullName)
GnirehtetExe = Fso.BuildPath(RuntimeDir, "gnirehtet-rust-win64\gnirehtet.exe")
WshShell.Run """" & GnirehtetExe & """ run", 0, False
