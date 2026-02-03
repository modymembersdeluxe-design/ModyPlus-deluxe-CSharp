using System.ComponentModel;
using System.Runtime.CompilerServices;
using ModyPlusDeluxe.Core.Models;

namespace ModyPlusDeluxe.App.ViewModels;

public sealed class OperationViewModel : INotifyPropertyChanged
{
    private readonly RemixOperation _operation;

    public OperationViewModel(RemixOperation operation)
    {
        _operation = operation;
    }

    public event PropertyChangedEventHandler? PropertyChanged;

    public string Type
    {
        get => _operation.Type;
        set
        {
            if (_operation.Type != value)
            {
                _operation.Type = value;
                OnPropertyChanged();
            }
        }
    }

    public string Input
    {
        get => _operation.Input;
        set
        {
            if (_operation.Input != value)
            {
                _operation.Input = value;
                OnPropertyChanged();
            }
        }
    }

    public string Output
    {
        get => _operation.Output;
        set
        {
            if (_operation.Output != value)
            {
                _operation.Output = value;
                OnPropertyChanged();
            }
        }
    }

    public string ParametersText
    {
        get => string.Join("; ", _operation.Parameters.Select(kvp => $"{kvp.Key}={kvp.Value}"));
        set
        {
            _operation.Parameters = ParseParameters(value);
            OnPropertyChanged();
        }
    }

    public RemixOperation ToModel() => _operation;

    public void Refresh()
    {
        OnPropertyChanged(nameof(ParametersText));
    }

    private static Dictionary<string, string> ParseParameters(string? text)
    {
        var result = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
        if (string.IsNullOrWhiteSpace(text))
        {
            return result;
        }

        var entries = text.Split(';', StringSplitOptions.RemoveEmptyEntries);
        foreach (var entry in entries)
        {
            var parts = entry.Split('=', 2, StringSplitOptions.TrimEntries);
            if (parts.Length == 2 && !string.IsNullOrWhiteSpace(parts[0]))
            {
                result[parts[0]] = parts[1];
            }
        }

        return result;
    }

    private void OnPropertyChanged([CallerMemberName] string? name = null)
    {
        PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(name));
    }
}
