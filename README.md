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

## Tutorial: First Remix

1. **Place media in assets/**
   - Copy your source clips into `assets/`.
2. **Launch GUI mode**
   - Run `modyplus_deluxe.exe --gui` or launch with no arguments.
3. **Select FFmpeg path**
   - Paste the absolute path to `ffmpeg.exe` in the header.
4. **Normalize assets (optional)**
   - In the Assets tab, select a clip and click **Normalize Selected**.
5. **Create operations**
   - In Timeline / Operations, click **Add** to create a step.
   - Set `Type`, `Input`, `Output`, and `Parameters` as needed.
6. **Save rules**
   - Click **Save Rules** to write `rules.json`.
7. **Run remix**
   - Click **Run** to execute the rules through FFmpeg.
8. **Preview output**
   - Open the Preview tab and click **Play** to launch `ffplay` on the generated file.

## Tutorial: Rebuilding a Remix

Use this workflow when you want to tweak an existing `rules.json` and regenerate outputs without rebuilding from scratch.

1. **Open existing project root**
   - Set the Project Root to the folder containing `rules.json`.
2. **Load rules**
   - The GUI auto-loads `rules.json` when the project root is set.
3. **Adjust operations**
   - Modify `Type`, `Input`, `Output`, or `Parameters` in the operations grid.
4. **Run without saving (optional)**
   - Click **Run** to execute the in-memory rules.
5. **Save updated rules**
   - Click **Save Rules** if you want the changes persisted.
6. **Verify outputs**
   - Check the `output/` folder for regenerated media.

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
