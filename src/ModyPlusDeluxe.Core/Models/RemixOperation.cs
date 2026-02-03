namespace ModyPlusDeluxe.Core.Models;

public sealed class RemixOperation
{
    public string Type { get; set; } = "concat";
    public string Input { get; set; } = string.Empty;
    public string Output { get; set; } = string.Empty;
    public Dictionary<string, string> Parameters { get; set; } = new();

    public RemixOperation Clone()
    {
        return new RemixOperation
        {
            Type = Type,
            Input = Input,
            Output = Output,
            Parameters = new Dictionary<string, string>(Parameters)
        };
    }
}
