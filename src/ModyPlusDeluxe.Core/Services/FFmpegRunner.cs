using System.Diagnostics;

namespace ModyPlusDeluxe.Core.Services;

public sealed class FFmpegRunner
{
    private readonly LogSink _log;

    public FFmpegRunner(LogSink log)
    {
        _log = log;
    }

    public int Run(string ffmpegPath, string arguments, bool dryRun)
    {
        _log.Write($"FFmpeg: {ffmpegPath} {arguments}");
        if (dryRun)
        {
            _log.Write("Dry run enabled; skipping execution.");
            return 0;
        }

        var startInfo = new ProcessStartInfo
        {
            FileName = ffmpegPath,
            Arguments = arguments,
            UseShellExecute = false,
            RedirectStandardOutput = true,
            RedirectStandardError = true,
            CreateNoWindow = true
        };

        using var process = new Process { StartInfo = startInfo };
        process.OutputDataReceived += (_, e) =>
        {
            if (!string.IsNullOrWhiteSpace(e.Data))
            {
                _log.Write(e.Data);
            }
        };
        process.ErrorDataReceived += (_, e) =>
        {
            if (!string.IsNullOrWhiteSpace(e.Data))
            {
                _log.Write(e.Data);
            }
        };

        process.Start();
        process.BeginOutputReadLine();
        process.BeginErrorReadLine();
        process.WaitForExit();

        _log.Write($"FFmpeg exited with code {process.ExitCode}.");
        return process.ExitCode;
    }
}
