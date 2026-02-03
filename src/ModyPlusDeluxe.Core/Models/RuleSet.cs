using System.Text.Json.Serialization;

namespace ModyPlusDeluxe.Core.Models;

public sealed class RuleSet
{
    public string FfmpegPath { get; set; } = string.Empty;
    public string AssetsRoot { get; set; } = "assets";
    public string OutputRoot { get; set; } = "output";
    public List<RemixOperation> Operations { get; set; } = new();
    public Dictionary<string, string> Metadata { get; set; } = new();

    [JsonIgnore]
    public bool HasOperations => Operations.Count > 0;
}
