using System;
using System.Diagnostics;
using System.IO;
using System.Reflection;
using Microsoft.Win32;

[assembly: AssemblyTitle("Reverse Tethering")]
[assembly: AssemblyDescription("Launcher for Gnirehtet Auto Disconnect")]
[assembly: AssemblyCompany("Yaakov Mosseri")]
[assembly: AssemblyProduct("Gnirehtet Auto Disconnect")]
[assembly: AssemblyVersion("1.5.2.0")]
[assembly: AssemblyFileVersion("1.5.2.0")]

internal static class ReverseTetheringLauncher
{
    private const string EmbeddedBatchResource = "ReverseTethering.Script.bat";
    private const string EmbeddedWatcherResource = "ReverseTethering.AutoConnectWatcher.ps1";
    private const string EmbeddedRunResource = "ReverseTethering.RunSilent.vbs";
    private const string EmbeddedWatcherRunResource = "ReverseTethering.RunWatcherSilent.vbs";

    public static int Main()
    {
        string launcherDirectory = AppDomain.CurrentDomain.BaseDirectory;
        string runtimeDirectory = Environment.GetEnvironmentVariable("GNIREHTET_HOME");
        if (String.IsNullOrEmpty(runtimeDirectory))
        {
            runtimeDirectory = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.UserProfile),
                "gnirehtet"
            );
        }

        string batchPath = Path.Combine(
            Path.GetTempPath(),
            "Reverse-Tethering-" + Process.GetCurrentProcess().Id + ".bat"
        );

        string commandProcessor = Environment.GetEnvironmentVariable("ComSpec");
        if (String.IsNullOrEmpty(commandProcessor))
        {
            commandProcessor = "cmd.exe";
        }

        ProcessStartInfo startInfo = new ProcessStartInfo();
        startInfo.FileName = commandProcessor;
        startInfo.Arguments = "/d /c \"\"" + batchPath + "\"\"";
        startInfo.WorkingDirectory = launcherDirectory;
        startInfo.UseShellExecute = false;
        startInfo.EnvironmentVariables["GNIREHTET_PROJECT_DIR"] = launcherDirectory;
        startInfo.EnvironmentVariables["GNIREHTET_HOME"] = runtimeDirectory;
        startInfo.EnvironmentVariables["PATH"] = runtimeDirectory + Path.PathSeparator
            + Environment.GetEnvironmentVariable("PATH");

        try
        {
            Directory.CreateDirectory(runtimeDirectory);
            WriteEmbeddedResource(EmbeddedBatchResource, batchPath);
            WriteEmbeddedResource(
                EmbeddedWatcherResource,
                Path.Combine(runtimeDirectory, "auto_connect_watcher.ps1")
            );
            WriteEmbeddedResource(
                EmbeddedRunResource,
                Path.Combine(runtimeDirectory, "run_silent.vbs")
            );
            WriteEmbeddedResource(
                EmbeddedWatcherRunResource,
                Path.Combine(runtimeDirectory, "run_watcher_silent.vbs")
            );
            ConfigureWatcherAutoStart(
                Path.Combine(runtimeDirectory, "run_watcher_silent.vbs")
            );

            using (Process process = Process.Start(startInfo))
            {
                process.WaitForExit();
                return process.ExitCode;
            }
        }
        catch (Exception exception)
        {
            Console.Error.WriteLine("ERROR: Could not launch Reverse Tethering.");
            Console.Error.WriteLine(exception.Message);
            Console.WriteLine();
            Console.WriteLine("Press any key to close...");
            Console.ReadKey(true);
            return 1;
        }
        finally
        {
            try
            {
                if (File.Exists(batchPath))
                {
                    File.Delete(batchPath);
                }
            }
            catch
            {
                // Windows will clear any leftover temporary file later.
            }
        }
    }

    private static void WriteEmbeddedResource(string resourceName, string outputPath)
    {
        using (Stream resourceStream = Assembly.GetExecutingAssembly()
            .GetManifestResourceStream(resourceName))
        {
            if (resourceStream == null)
            {
                throw new InvalidOperationException(
                    "Embedded resource is missing: " + resourceName
                );
            }

            using (FileStream outputFile = File.Create(outputPath))
            {
                resourceStream.CopyTo(outputFile);
            }
        }
    }

    private static void ConfigureWatcherAutoStart(string watcherVbsPath)
    {
        string wscriptPath = Path.Combine(
            Environment.GetFolderPath(Environment.SpecialFolder.System),
            "wscript.exe"
        );
        string command = "\"" + wscriptPath + "\" \"" + watcherVbsPath + "\"";

        using (RegistryKey runKey = Registry.CurrentUser.CreateSubKey(
            @"Software\Microsoft\Windows\CurrentVersion\Run"
        ))
        {
            if (runKey == null)
            {
                throw new InvalidOperationException(
                    "Could not configure the USB watcher to start with Windows."
                );
            }
            runKey.SetValue(
                "GnirehtetAutoDisconnectWatcher",
                command,
                RegistryValueKind.String
            );
        }
    }
}
