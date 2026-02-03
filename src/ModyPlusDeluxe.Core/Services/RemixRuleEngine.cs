using ModyPlusDeluxe.Core.Models;

namespace ModyPlusDeluxe.Core.Services;

public sealed class RemixRuleEngine
{
    private readonly LogSink _log;
    private readonly FFmpegRunner _runner;

    public RemixRuleEngine(LogSink log, FFmpegRunner runner)
    {
        _log = log;
        _runner = runner;
    }

    public IReadOnlyList<string> BuildCommandLines(RuleSet ruleSet)
    {
        var commands = new List<string>();

        foreach (var op in ruleSet.Operations)
        {
            var input = string.IsNullOrWhiteSpace(op.Input) ? string.Empty : $"-i \"{op.Input}\" ";
            var output = string.IsNullOrWhiteSpace(op.Output) ? "\"output.mp4\"" : $"\"{op.Output}\"";
            var paramString = string.Join(" ", op.Parameters.Select(kvp => $"-{kvp.Key} {kvp.Value}"));
            var args = $"{input}{paramString} {output}".Trim();

            if (string.IsNullOrWhiteSpace(args))
            {
                continue;
            }

            commands.Add(args);
        }

        return commands;
    }

    public int Execute(RuleSet ruleSet, bool dryRun)
    {
        var commands = BuildCommandLines(ruleSet);
        if (commands.Count == 0)
        {
            _log.Write("No operations defined in rules; nothing to execute.");
            return 0;
        }

        var exitCode = 0;
        foreach (var command in commands)
        {
            exitCode = _runner.Run(ruleSet.FfmpegPath, command, dryRun);
            if (exitCode != 0)
            {
                _log.Write("Stopping execution due to FFmpeg failure.");
                break;
            }
        }

        return exitCode;
    }
}
