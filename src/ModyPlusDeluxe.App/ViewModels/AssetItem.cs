namespace ModyPlusDeluxe.App.ViewModels;

public sealed class AssetItem
{
    public string FileName { get; init; } = string.Empty;
    public string FullPath { get; init; } = string.Empty;
    public string Duration { get; init; } = "--:--";
    public string Resolution { get; init; } = "--";
    public string FrameRate { get; init; } = "--";
}
