using ModyPlusDeluxe.Core.Models;

namespace ModyPlusDeluxe.Core.Services;

public sealed class Preprocessor
{
    private readonly LogSink _log;

    public Preprocessor(LogSink log)
    {
        _log = log;
    }

    public void NormalizeAssets(RuleSet ruleSet, IEnumerable<string> assetPaths)
    {
        foreach (var asset in assetPaths)
        {
            _log.Write($"Normalize requested for {asset} (stub)." );
        }

        _log.Write("Normalization completed (no-op)." );
    }
}
