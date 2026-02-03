package com.modyplusdeluxe.core;

import com.modyplusdeluxe.core.model.MediaAsset;
import com.modyplusdeluxe.core.model.MediaIndex;
import com.modyplusdeluxe.core.model.Operation;
import com.modyplusdeluxe.core.model.Range;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;

public final class FFmpegCommandBuilder {
    private final LogSink log;
    private final Path ffmpegPath;
    private final Path ffplayPath;
    private final Path assetsDir;
    private final Path workdir;
    private final MediaIndex mediaIndex;

    public FFmpegCommandBuilder(LogSink log,
                                Path ffmpegPath,
                                Path ffplayPath,
                                Path assetsDir,
                                Path workdir,
                                MediaIndex mediaIndex) {
        this.log = log;
        this.ffmpegPath = ffmpegPath;
        this.ffplayPath = ffplayPath;
        this.assetsDir = assetsDir;
        this.workdir = workdir;
        this.mediaIndex = mediaIndex;
    }

    public List<CommandLine> build(Operation operation) throws IOException {
        String type = operation.getType().toLowerCase(Locale.ROOT);
        return switch (type) {
            case "stutter" -> buildStutter(operation);
            case "overlay" -> buildOverlay(operation);
            case "pitch" -> buildPitch(operation);
            case "random_chop" -> buildRandomChop(operation);
            case "concat" -> buildConcat(operation);
            case "bleep" -> buildBleep(operation);
            case "preview" -> buildPreview(operation);
            default -> {
                log.warn("Unknown operation type: " + type);
                yield List.of();
            }
        };
    }

    private List<CommandLine> buildStutter(Operation op) {
        Path input = resolveInput(op.getInput());
        Path output = PathResolver.resolveOutput(workdir, op.getOutput());
        if (input == null || output == null) {
            log.warn("Stutter operation missing input/output.");
            return List.of();
        }
        double start = op.getStart() == null ? 0.0 : op.getStart();
        double duration = op.getDuration() == null ? 1.0 : op.getDuration();
        int repeats = op.getRepeats() == null ? 2 : Math.max(1, op.getRepeats());

        String filter = buildRepeatedTrimFilter(start, duration, repeats);
        List<String> args = new ArrayList<>();
        args.add("-y");
        args.add("-i");
        args.add(input.toString());
        args.add("-filter_complex");
        args.add(filter);
        args.add("-map");
        args.add("[v]");
        args.add("-map");
        args.add("[a]?");
        args.add(output.toString());
        return List.of(new CommandLine(ffmpegPath, args));
    }

    private List<CommandLine> buildOverlay(Operation op) {
        Path input = resolveInput(op.getInput());
        Path overlay = resolveInput(op.getOverlay());
        Path output = PathResolver.resolveOutput(workdir, op.getOutput());
        if (input == null || overlay == null || output == null) {
            log.warn("Overlay operation missing input/overlay/output.");
            return List.of();
        }
        double start = op.getStart() == null ? 0.0 : op.getStart();
        double end = op.getEnd() == null ? start + 5.0 : op.getEnd();
        double scale = op.getOverlayScale() == null ? 0.3 : clamp(op.getOverlayScale(), 0.0, 1.0);
        String position = op.getPosition() == null ? "center" : op.getPosition().toLowerCase(Locale.ROOT);
        String coords = switch (position) {
            case "topleft" -> "0:0";
            case "topright" -> "main_w-overlay_w:0";
            case "bottomleft" -> "0:main_h-overlay_h";
            case "bottomright" -> "main_w-overlay_w:main_h-overlay_h";
            default -> "(main_w-overlay_w)/2:(main_h-overlay_h)/2";
        };

        String filter = String.format(Locale.ROOT,
                "[1:v][0:v]scale2ref=w=iw*%f:h=ow/mdar[ov][base];[base][ov]overlay=%s:enable='between(t,%.3f,%.3f)'[v]",
                scale,
                coords,
                start,
                end);

        List<String> args = new ArrayList<>();
        args.add("-y");
        args.add("-i");
        args.add(input.toString());
        args.add("-i");
        args.add(overlay.toString());
        args.add("-filter_complex");
        args.add(filter);
        args.add("-map");
        args.add("[v]");
        args.add("-map");
        args.add("0:a?");
        args.add(output.toString());
        return List.of(new CommandLine(ffmpegPath, args));
    }

    private List<CommandLine> buildPitch(Operation op) {
        Path input = resolveInput(op.getInput());
        Path output = PathResolver.resolveOutput(workdir, op.getOutput());
        if (input == null || output == null) {
            log.warn("Pitch operation missing input/output.");
            return List.of();
        }
        double semitones = op.getSemitones() == null ? 0.0 : op.getSemitones();
        double ratio = Math.pow(2.0, semitones / 12.0);
        String atempo = buildAtempoChain(1.0 / ratio);
        String filter = String.format(Locale.ROOT, "asetrate=sample_rate*%f,%s", ratio, atempo);

        List<String> args = new ArrayList<>();
        args.add("-y");
        args.add("-i");
        args.add(input.toString());
        args.add("-filter:a");
        args.add(filter);
        args.add("-c:v");
        args.add("copy");
        args.add(output.toString());
        return List.of(new CommandLine(ffmpegPath, args));
    }

    private List<CommandLine> buildRandomChop(Operation op) {
        Path input = resolveInput(op.getInput());
        Path output = PathResolver.resolveOutput(workdir, op.getOutput());
        if (input == null || output == null) {
            log.warn("Random chop operation missing input/output.");
            return List.of();
        }
        int count = op.getCount() == null ? 4 : Math.max(1, op.getCount());
        double minLen = op.getMinLen() == null ? 0.25 : op.getMinLen();
        double maxLen = op.getMaxLen() == null ? 1.0 : op.getMaxLen();
        boolean shuffle = op.getShuffle() == null || op.getShuffle();

        double duration = lookupDuration(input).orElse(minLen * count);
        Random random = new Random();
        List<Segment> segments = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double length = minLen + random.nextDouble() * Math.max(0.0, maxLen - minLen);
            double start = duration <= length ? 0.0 : random.nextDouble() * (duration - length);
            segments.add(new Segment(start, length));
        }
        if (shuffle) {
            Collections.shuffle(segments, random);
        }

        String filter = buildTrimConcatFilter(segments);
        List<String> args = new ArrayList<>();
        args.add("-y");
        args.add("-i");
        args.add(input.toString());
        args.add("-filter_complex");
        args.add(filter);
        args.add("-map");
        args.add("[v]");
        args.add("-map");
        args.add("[a]?");
        args.add(output.toString());
        return List.of(new CommandLine(ffmpegPath, args));
    }

    private List<CommandLine> buildConcat(Operation op) throws IOException {
        List<String> inputs = op.getInputs();
        if (inputs.isEmpty()) {
            log.warn("Concat operation missing inputs.");
            return List.of();
        }
        Path output = PathResolver.resolveOutput(workdir, op.getOutput());
        if (output == null) {
            log.warn("Concat operation missing output.");
            return List.of();
        }
        Path listDir = workdir.resolve("concat_lists");
        Files.createDirectories(listDir);
        Path listFile = listDir.resolve("concat_" + System.currentTimeMillis() + ".txt");
        List<String> lines = new ArrayList<>();
        for (String input : inputs) {
            Path resolved = resolveInputOrWorkdir(input);
            if (resolved == null) {
                continue;
            }
            lines.add("file '" + resolved.toString().replace("'", "'\\''") + "'");
        }
        if (lines.isEmpty()) {
            log.warn("Concat operation resolved no valid inputs.");
            return List.of();
        }
        Files.write(listFile, lines);

        List<String> args = new ArrayList<>();
        args.add("-y");
        args.add("-f");
        args.add("concat");
        args.add("-safe");
        args.add("0");
        args.add("-i");
        args.add(listFile.toString());
        args.add("-c");
        args.add("copy");
        args.add(output.toString());
        return List.of(new CommandLine(ffmpegPath, args));
    }

    private List<CommandLine> buildBleep(Operation op) {
        Path input = resolveInput(op.getInput());
        Path output = PathResolver.resolveOutput(workdir, op.getOutput());
        if (input == null || output == null) {
            log.warn("Bleep operation missing input/output.");
            return List.of();
        }
        List<Range> ranges = op.getRanges();
        if (ranges.isEmpty()) {
            log.warn("Bleep operation missing ranges.");
            return List.of();
        }
        String filter = buildVolumeFilter(ranges);
        List<String> args = new ArrayList<>();
        args.add("-y");
        args.add("-i");
        args.add(input.toString());
        args.add("-af");
        args.add(filter);
        args.add(output.toString());
        return List.of(new CommandLine(ffmpegPath, args));
    }

    private List<CommandLine> buildPreview(Operation op) {
        Path file = PathResolver.resolveWorkdirRelative(workdir, op.getFile());
        if (file == null) {
            log.warn("Preview operation missing file.");
            return List.of();
        }
        boolean loop = op.getLoop() != null && op.getLoop();
        List<String> args = new ArrayList<>();
        if (loop) {
            args.add("-loop");
            args.add("1");
        }
        args.add(file.toString());
        return List.of(new CommandLine(ffplayPath, args));
    }

    private Path resolveInput(String input) {
        return PathResolver.resolveInput(assetsDir, input);
    }

    private Path resolveInputOrWorkdir(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        Path path = Path.of(input);
        if (path.isAbsolute()) {
            return path;
        }
        Path assetsPath = assetsDir.resolve(path).normalize();
        if (Files.exists(assetsPath)) {
            return assetsPath;
        }
        Path workPath = workdir.resolve(path).normalize();
        if (Files.exists(workPath)) {
            return workPath;
        }
        return assetsPath;
    }

    private Optional<Double> lookupDuration(Path inputPath) {
        if (inputPath == null) {
            return Optional.empty();
        }
        String rel = toRelativeAssetPath(inputPath);
        if (rel == null) {
            return Optional.empty();
        }
        return mediaIndex.findByPath(rel).map(MediaAsset::getDuration);
    }

    private String toRelativeAssetPath(Path inputPath) {
        if (inputPath.startsWith(assetsDir)) {
            return assetsDir.relativize(inputPath).toString();
        }
        return inputPath.getFileName().toString();
    }

    private String buildRepeatedTrimFilter(double start, double duration, int repeats) {
        List<Segment> segments = new ArrayList<>();
        for (int i = 0; i < repeats; i++) {
            segments.add(new Segment(start, duration));
        }
        return buildTrimConcatFilter(segments);
    }

    private String buildTrimConcatFilter(List<Segment> segments) {
        StringBuilder filter = new StringBuilder();
        for (int i = 0; i < segments.size(); i++) {
            Segment segment = segments.get(i);
            double end = segment.start + segment.length;
            filter.append(String.format(Locale.ROOT,
                    "[0:v]trim=%.3f:%.3f,setpts=PTS-STARTPTS[v%d];",
                    segment.start,
                    end,
                    i));
            filter.append(String.format(Locale.ROOT,
                    "[0:a]atrim=%.3f:%.3f,asetpts=PTS-STARTPTS[a%d];",
                    segment.start,
                    end,
                    i));
        }
        for (int i = 0; i < segments.size(); i++) {
            filter.append("[v").append(i).append("]");
            filter.append("[a").append(i).append("]");
        }
        filter.append("concat=n=").append(segments.size()).append(":v=1:a=1[v][a]");
        return filter.toString();
    }

    private String buildVolumeFilter(List<Range> ranges) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < ranges.size(); i++) {
            Range range = ranges.get(i);
            if (i > 0) {
                builder.append(',');
            }
            builder.append(String.format(Locale.ROOT,
                    "volume=enable='between(t,%.3f,%.3f)':volume=0",
                    range.getStart(),
                    range.getEnd()));
        }
        return builder.toString();
    }

    private String buildAtempoChain(double target) {
        List<Double> factors = new ArrayList<>();
        double remaining = target;
        while (remaining > 2.0) {
            factors.add(2.0);
            remaining /= 2.0;
        }
        while (remaining < 0.5) {
            factors.add(0.5);
            remaining /= 0.5;
        }
        factors.add(remaining);
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < factors.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(String.format(Locale.ROOT, "atempo=%f", factors.get(i)));
        }
        return builder.toString();
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private record Segment(double start, double length) {
    }
}
