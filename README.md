# Mody+ Deluxe (C#)

Mody+ Deluxe is a Windows-only C# orchestration tool for generating YTP / YTPMV-style remixes by constructing and executing FFmpeg command lines. It remains an orchestrator (not an editor) and keeps JSON rules as the single source of truth.

## Core Principles

- No media is bundled with the app.
- Assets live in `assets/`.
- Outputs go to `output/`.
- FFmpeg does all real work.
- JSON rules remain the source of truth.
- GUI edits JSON; it does not replace it.

## Application Modes

### CLI Mode (default)

Behavior is identical to v1.0:

```bash
modyplus_deluxe.exe "<path-to-ffmpeg.exe>" rules.json [--dry-run]
```

No GUI windows are created.

### GUI Mode

Triggered by either:

```bash
modyplus_deluxe.exe --gui
```

or launching the executable without arguments.

The GUI wraps the same backend engine, loads and saves the same JSON rule files, and can execute the rules without requiring a manual save.

## Project Layout

- `src/ModyPlusDeluxe.Core/`: shared backend (rules, logging, FFmpeg runner, rule engine).
- `src/ModyPlusDeluxe.App/`: WPF GUI + CLI entry point.
- `assets/`: media sources.
- `output/`: generated media.

## GUI Overview

The GUI includes panels for:

- **Assets**: tree listing with metadata and normalize / reveal actions.
- **Timeline / Operations**: list of operations in order with editable parameters.
- **Preview**: play/stop controls for generated outputs.
- **Logs**: live FFmpeg output and errors.

## JSON Rules

Rules are stored in `rules.json` and are loaded/saved by both CLI and GUI.

Example structure:

```json
{
  "ffmpegPath": "C:\\ffmpeg\\bin\\ffmpeg.exe",
  "assetsRoot": "assets",
  "outputRoot": "output",
  "operations": [
    {
      "type": "concat",
      "input": "assets\\clip1.mp4",
      "output": "output\\remix.mp4",
      "parameters": {
        "t": "10"
      }
    }
  ]
}
```

## Build

Open `ModyPlusDeluxe.sln` in Visual Studio 2022 or build with the .NET SDK for `net6.0-windows`.
