using ModyPlusDeluxe.Core.Models;

namespace ModyPlusDeluxe.Core.Services;

public sealed class MediaManager
{
    private readonly LogSink _log;

    public MediaManager(LogSink log)
    {
        _log = log;
    }

    public IReadOnlyList<string> EnumerateAssets(string assetsRoot)
    {
        if (!Directory.Exists(assetsRoot))
        {
            _log.Write($"Assets folder not found: {assetsRoot}");
            return Array.Empty<string>();
        }

        return Directory.EnumerateFiles(assetsRoot, "*.*", SearchOption.AllDirectories).ToList();
    }

    public string GetAssetDisplayName(string path)
    {
        return Path.GetFileName(path);
    }

    public Dictionary<string, string> GetBasicMetadata(string path)
    {
        var info = new FileInfo(path);
        return new Dictionary<string, string>
        {
            ["Size"] = info.Length.ToString(),
            ["Modified"] = info.LastWriteTime.ToString("u")
        };
    }

    public RuleSet CreateDefaultRules(string ffmpegPath)
    {
        return new RuleSet
        {
            FfmpegPath = ffmpegPath,
            AssetsRoot = "assets",
            OutputRoot = "output"
        };
    }
}
