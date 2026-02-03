using System.Globalization;
using ModyPlusDeluxe.Core.Models;
using ModyPlusDeluxe.Core.Services;
using ModyPlusDeluxe.App.ViewModels;

namespace ModyPlusDeluxe.App;

public static class Program
{
    [STAThread]
    public static int Main(string[] args)
    {
        CultureInfo.DefaultThreadCurrentCulture = CultureInfo.InvariantCulture;
        CultureInfo.DefaultThreadCurrentUICulture = CultureInfo.InvariantCulture;

        if (args.Length == 0 || args.Contains("--gui", StringComparer.OrdinalIgnoreCase))
        {
            return RunGui();
        }

        return RunCli(args);
    }

    private static int RunGui()
    {
        var app = new App();
        var log = new LogSink();
        var mediaManager = new MediaManager(log);
        var preprocessor = new Preprocessor(log);
        var runner = new FFmpegRunner(log);
        var engine = new RemixRuleEngine(log, runner);
        var viewModel = new MainViewModel(log, mediaManager, preprocessor, engine);
        var window = new MainWindow { DataContext = viewModel };
        app.Run(window);
        return 0;
    }

    private static int RunCli(string[] args)
    {
        if (args.Length < 2)
        {
            Console.WriteLine("Usage: modyplus_deluxe.exe <path-to-ffmpeg.exe> rules.json [--dry-run]");
            return 1;
        }

        var ffmpegPath = args[0];
        var rulesPath = args[1];
        var dryRun = args.Any(a => string.Equals(a, "--dry-run", StringComparison.OrdinalIgnoreCase));

        if (!File.Exists(rulesPath))
        {
            Console.WriteLine($"Rules file not found: {rulesPath}");
            return 1;
        }

        var ruleSet = RulesJson.Load(rulesPath);
        ruleSet.FfmpegPath = ffmpegPath;

        var log = new LogSink();
        log.EntryAdded += entry =>
        {
            if (!string.IsNullOrWhiteSpace(entry))
            {
                Console.WriteLine(entry);
            }
        };

        var engine = new RemixRuleEngine(log, new FFmpegRunner(log));
        return engine.Execute(ruleSet, dryRun);
    }
}
