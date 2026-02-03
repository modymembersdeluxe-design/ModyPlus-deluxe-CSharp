namespace ModyPlusDeluxe.Core.Services;

public sealed class LogSink
{
    private readonly List<string> _entries = new();

    public event Action<string>? EntryAdded;

    public IReadOnlyList<string> Entries => _entries;

    public void Write(string message)
    {
        var timestamped = $"[{DateTime.Now:HH:mm:ss}] {message}";
        _entries.Add(timestamped);
        EntryAdded?.Invoke(timestamped);
    }

    public void Clear()
    {
        _entries.Clear();
        EntryAdded?.Invoke(string.Empty);
    }
}
