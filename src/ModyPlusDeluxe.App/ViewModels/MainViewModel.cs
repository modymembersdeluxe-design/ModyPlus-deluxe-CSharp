using System.Collections.ObjectModel;
using System.ComponentModel;
using System.Diagnostics;
using System.Runtime.CompilerServices;
using System.Text;
using System.Windows;
using ModyPlusDeluxe.App.Utilities;
using ModyPlusDeluxe.Core.Models;
using ModyPlusDeluxe.Core.Services;

namespace ModyPlusDeluxe.App.ViewModels;

public sealed class MainViewModel : INotifyPropertyChanged
{
    private readonly LogSink _log;
    private readonly MediaManager _mediaManager;
    private readonly Preprocessor _preprocessor;
    private readonly RemixRuleEngine _engine;
    private RuleSet _ruleSet;
    private string _projectRoot;
    private string _ffmpegPath;
    private string _logText;
    private bool _loopPreview;
    private Process? _previewProcess;
    private AssetItem? _selectedAsset;
    private OperationViewModel? _selectedOperation;

    public MainViewModel(LogSink log, MediaManager mediaManager, Preprocessor preprocessor, RemixRuleEngine engine)
    {
        _log = log;
        _mediaManager = mediaManager;
        _preprocessor = preprocessor;
        _engine = engine;
        _ruleSet = new RuleSet();
        _projectRoot = Directory.GetCurrentDirectory();
        _ffmpegPath = string.Empty;
        _logText = string.Empty;

        Assets = new ObservableCollection<AssetItem>();
        Operations = new ObservableCollection<OperationViewModel>();

        BrowseProjectRootCommand = new RelayCommand(() => SetProjectRoot(_projectRoot));
        BrowseFfmpegCommand = new RelayCommand(() => _log.Write("Browse FFmpeg path not implemented; paste the path."));
        NormalizeSelectedCommand = new RelayCommand(NormalizeAssets);
        RevealInExplorerCommand = new RelayCommand(RevealSelectedAsset);
        AddOperationCommand = new RelayCommand(AddOperation);
        DuplicateOperationCommand = new RelayCommand(DuplicateOperation, () => SelectedOperation is not null);
        DeleteOperationCommand = new RelayCommand(DeleteOperation, () => SelectedOperation is not null);
        MoveOperationUpCommand = new RelayCommand(() => MoveOperation(-1), () => SelectedOperation is not null);
        MoveOperationDownCommand = new RelayCommand(() => MoveOperation(1), () => SelectedOperation is not null);
        SaveRulesCommand = new RelayCommand(SaveRules);
        RunRulesCommand = new RelayCommand(RunRules);
        PlayPreviewCommand = new RelayCommand(PlayPreview);
        StopPreviewCommand = new RelayCommand(StopPreview);
        ClearLogCommand = new RelayCommand(ClearLog);
        CopyLogCommand = new RelayCommand(CopyLog);

        _log.EntryAdded += AppendLog;
        SetProjectRoot(_projectRoot);
    }

    public event PropertyChangedEventHandler? PropertyChanged;

    public ObservableCollection<AssetItem> Assets { get; }
    public ObservableCollection<OperationViewModel> Operations { get; }
    public AssetItem? SelectedAsset
    {
        get => _selectedAsset;
        set
        {
            if (_selectedAsset != value)
            {
                _selectedAsset = value;
                OnPropertyChanged();
            }
        }
    }

    public OperationViewModel? SelectedOperation
    {
        get => _selectedOperation;
        set
        {
            if (_selectedOperation != value)
            {
                _selectedOperation = value;
                OnPropertyChanged();
                DuplicateOperationCommand.RaiseCanExecuteChanged();
                DeleteOperationCommand.RaiseCanExecuteChanged();
                MoveOperationUpCommand.RaiseCanExecuteChanged();
                MoveOperationDownCommand.RaiseCanExecuteChanged();
            }
        }
    }

    public string ProjectRoot
    {
        get => _projectRoot;
        set
        {
            if (_projectRoot != value)
            {
                SetProjectRoot(value);
            }
        }
    }

    public string FfmpegPath
    {
        get => _ffmpegPath;
        set
        {
            if (_ffmpegPath != value)
            {
                _ffmpegPath = value;
                _ruleSet.FfmpegPath = value;
                OnPropertyChanged();
            }
        }
    }

    public string LogText
    {
        get => _logText;
        set
        {
            if (_logText != value)
            {
                _logText = value;
                OnPropertyChanged();
            }
        }
    }

    public bool LoopPreview
    {
        get => _loopPreview;
        set
        {
            if (_loopPreview != value)
            {
                _loopPreview = value;
                OnPropertyChanged();
            }
        }
    }

    public RelayCommand BrowseProjectRootCommand { get; }
    public RelayCommand BrowseFfmpegCommand { get; }
    public RelayCommand NormalizeSelectedCommand { get; }
    public RelayCommand RevealInExplorerCommand { get; }
    public RelayCommand AddOperationCommand { get; }
    public RelayCommand DuplicateOperationCommand { get; }
    public RelayCommand DeleteOperationCommand { get; }
    public RelayCommand MoveOperationUpCommand { get; }
    public RelayCommand MoveOperationDownCommand { get; }
    public RelayCommand SaveRulesCommand { get; }
    public RelayCommand RunRulesCommand { get; }
    public RelayCommand PlayPreviewCommand { get; }
    public RelayCommand StopPreviewCommand { get; }
    public RelayCommand ClearLogCommand { get; }
    public RelayCommand CopyLogCommand { get; }

    private void SetProjectRoot(string path)
    {
        if (string.IsNullOrWhiteSpace(path))
        {
            return;
        }

        _projectRoot = path;
        _ruleSet.AssetsRoot = Path.Combine(path, "assets");
        _ruleSet.OutputRoot = Path.Combine(path, "output");
        LoadRulesIfPresent();
        OnPropertyChanged(nameof(ProjectRoot));
        RefreshAssets();
    }

    private void LoadRulesIfPresent()
    {
        var rulesPath = Path.Combine(_projectRoot, "rules.json");
        if (!File.Exists(rulesPath))
        {
            return;
        }

        _ruleSet = RulesJson.Load(rulesPath);
        _ffmpegPath = _ruleSet.FfmpegPath;
        OnPropertyChanged(nameof(FfmpegPath));

        Operations.Clear();
        foreach (var op in _ruleSet.Operations)
        {
            Operations.Add(new OperationViewModel(op));
        }

        _log.Write($"Loaded rules from {rulesPath}.");
    }

    private void RefreshAssets()
    {
        Assets.Clear();
        var assetsRoot = _ruleSet.AssetsRoot;
        foreach (var path in _mediaManager.EnumerateAssets(assetsRoot))
        {
            Assets.Add(new AssetItem
            {
                FileName = _mediaManager.GetAssetDisplayName(path),
                FullPath = path
            });
        }
    }

    private void NormalizeAssets()
    {
        if (SelectedAsset is null)
        {
            _log.Write("Select an asset to normalize.");
            return;
        }

        _preprocessor.NormalizeAssets(_ruleSet, new[] { SelectedAsset.FullPath });
    }

    private void RevealSelectedAsset()
    {
        var asset = SelectedAsset;
        if (asset is null)
        {
            _log.Write("No asset selected to reveal.");
            return;
        }

        Process.Start(new ProcessStartInfo
        {
            FileName = "explorer.exe",
            Arguments = $"/select,\"{asset.FullPath}\"",
            UseShellExecute = true
        });
    }

    private void AddOperation()
    {
        var op = new RemixOperation
        {
            Type = "concat",
            Input = string.Empty,
            Output = Path.Combine(_ruleSet.OutputRoot, "output.mp4")
        };
        var vm = new OperationViewModel(op);
        Operations.Add(vm);
        UpdateRuleSet();
    }

    private void DuplicateOperation()
    {
        var source = SelectedOperation;
        if (source is null)
        {
            return;
        }

        var clone = new OperationViewModel(source.ToModel().Clone());
        Operations.Add(clone);
        UpdateRuleSet();
    }

    private void DeleteOperation()
    {
        if (SelectedOperation is null)
        {
            return;
        }

        Operations.Remove(SelectedOperation);
        UpdateRuleSet();
    }

    private void MoveOperation(int direction)
    {
        if (!Operations.Any())
        {
            return;
        }

        if (SelectedOperation is null)
        {
            return;
        }

        var index = Operations.IndexOf(SelectedOperation);
        var newIndex = index + direction;
        if (newIndex < 0 || newIndex >= Operations.Count)
        {
            return;
        }

        var item = Operations[index];
        Operations.RemoveAt(index);
        Operations.Insert(newIndex, item);
        SelectedOperation = item;
        UpdateRuleSet();
    }

    private void SaveRules()
    {
        UpdateRuleSet();
        var path = Path.Combine(_projectRoot, "rules.json");
        RulesJson.Save(path, _ruleSet);
        _log.Write($"Rules saved to {path}.");
    }

    private void RunRules()
    {
        UpdateRuleSet();
        if (!ValidateRules())
        {
            return;
        }

        _engine.Execute(_ruleSet, dryRun: false);
    }

    private bool ValidateRules()
    {
        if (string.IsNullOrWhiteSpace(_ruleSet.FfmpegPath))
        {
            _log.Write("FFmpeg path is required before running.");
            return false;
        }

        if (!_ruleSet.Operations.Any())
        {
            _log.Write("Add at least one operation before running.");
            return false;
        }

        return true;
    }

    private void PlayPreview()
    {
        StopPreview();

        var candidate = Operations.LastOrDefault()?.Output;
        if (string.IsNullOrWhiteSpace(candidate) || !File.Exists(candidate))
        {
            _log.Write("No preview file found; run an operation first.");
            return;
        }

        var loopFlag = LoopPreview ? "-loop 0" : string.Empty;
        var startInfo = new ProcessStartInfo
        {
            FileName = "ffplay",
            Arguments = $"{loopFlag} \"{candidate}\"",
            UseShellExecute = true
        };

        _previewProcess = Process.Start(startInfo);
    }

    private void StopPreview()
    {
        if (_previewProcess is { HasExited: false })
        {
            _previewProcess.Kill(true);
            _previewProcess = null;
        }
    }

    private void ClearLog()
    {
        _log.Clear();
        LogText = string.Empty;
    }

    private void CopyLog()
    {
        if (!string.IsNullOrWhiteSpace(LogText))
        {
            Clipboard.SetText(LogText);
        }
    }

    private void AppendLog(string entry)
    {
        if (string.IsNullOrWhiteSpace(entry))
        {
            return;
        }

        var builder = new StringBuilder(LogText);
        if (builder.Length > 0)
        {
            builder.AppendLine();
        }
        builder.Append(entry);
        LogText = builder.ToString();
    }

    private void UpdateRuleSet()
    {
        _ruleSet.Operations = Operations.Select(o => o.ToModel()).ToList();
    }

    private void OnPropertyChanged([CallerMemberName] string? name = null)
    {
        PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(name));
    }
}
