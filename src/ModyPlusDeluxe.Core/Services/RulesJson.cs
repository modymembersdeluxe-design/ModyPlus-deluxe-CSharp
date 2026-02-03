using System.Text.Json;
using ModyPlusDeluxe.Core.Models;

namespace ModyPlusDeluxe.Core.Services;

public static class RulesJson
{
    private static readonly JsonSerializerOptions Options = new()
    {
        PropertyNamingPolicy = JsonNamingPolicy.CamelCase,
        WriteIndented = true
    };

    public static RuleSet Load(string path)
    {
        var json = File.ReadAllText(path);
        return JsonSerializer.Deserialize<RuleSet>(json, Options) ?? new RuleSet();
    }

    public static void Save(string path, RuleSet ruleSet)
    {
        var json = JsonSerializer.Serialize(ruleSet, Options);
        File.WriteAllText(path, json);
    }
}
