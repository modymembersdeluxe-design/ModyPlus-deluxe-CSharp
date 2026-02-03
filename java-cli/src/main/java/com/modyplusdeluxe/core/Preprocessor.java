package com.modyplusdeluxe.core;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.modyplusdeluxe.core.model.MediaAsset;
import com.modyplusdeluxe.core.model.MediaIndex;
import com.modyplusdeluxe.core.model.NormalizeCache;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class Preprocessor {
    private static final List<String> VIDEO_EXTENSIONS = List.of(".mp4", ".mov", ".mkv", ".avi", ".webm", ".gif");

    private final LogSink log;
    private final ObjectMapper mapper;

    public Preprocessor(LogSink log) {
        this.log = log;
        this.mapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    public void normalizeAssets(Path ffmpegPath,
                                Path assetsDir,
                                Path workdir,
                                MediaIndex index,
                                int targetWidth,
                                int targetHeight,
                                int targetFps,
                                int workers,
                                boolean dryRun) throws IOException {
        Path normalizedDir = workdir.resolve("normalized");
        Files.createDirectories(normalizedDir);

        Path cachePath = normalizedDir.resolve("normalize_cache.json");
        NormalizeCache cache = readCache(cachePath);
        Map<String, NormalizeCache.NormalizeEntry> entries = cache.getEntries();

        ExecutorService executor = Executors.newFixedThreadPool(workers);
        List<Future<?>> futures = new ArrayList<>();

        for (MediaAsset asset : index.getAssets()) {
            String relativePath = asset.getPath();
            if (!isVideoAsset(relativePath)) {
                continue;
            }
            Path inputPath = assetsDir.resolve(relativePath).normalize();
            Path outputPath = buildNormalizedPath(normalizedDir, relativePath);

            long size = asset.getSizeBytes();
            long modified = asset.getLastModified();
            NormalizeCache.NormalizeEntry cachedEntry = entries.get(relativePath);
            boolean unchanged = cachedEntry != null && cachedEntry.matches(size, modified) && Files.exists(outputPath);
            if (unchanged) {
                log.info("Skip unchanged asset: " + inputPath);
                continue;
            }

            futures.add(executor.submit(() -> {
                try {
                    Files.createDirectories(outputPath.getParent());
                    List<String> args = List.of(
                            "-y",
                            "-i", inputPath.toString(),
                            "-vf", buildScaleFilter(targetWidth, targetHeight),
                            "-r", String.valueOf(targetFps),
                            "-c:v", "libx264",
                            "-pix_fmt", "yuv420p",
                            "-c:a", "aac",
                            "-movflags", "+faststart",
                            outputPath.toString()
                    );
                    FFmpegRunner runner = new FFmpegRunner(log);
                    int exit = runner.run(ffmpegPath, args, dryRun);
                    if (exit == 0 && !dryRun) {
                        synchronized (entries) {
                            entries.put(relativePath, new NormalizeCache.NormalizeEntry(size, modified));
                        }
                    }
                } catch (IOException ex) {
                    log.warn("Normalize failed for " + inputPath + ": " + ex.getMessage());
                }
            }));
        }

        for (Future<?> future : futures) {
            try {
                future.get();
            } catch (Exception ex) {
                log.warn("Normalization task failed: " + ex.getMessage());
            }
        }
        executor.shutdown();

        if (!dryRun) {
            mapper.writeValue(cachePath.toFile(), cache);
        }
    }

    private NormalizeCache readCache(Path cachePath) {
        if (Files.exists(cachePath)) {
            try {
                return mapper.readValue(cachePath.toFile(), NormalizeCache.class);
            } catch (IOException ex) {
                log.warn("Failed to read normalize cache: " + ex.getMessage());
            }
        }
        return new NormalizeCache();
    }

    private boolean isVideoAsset(String path) {
        if (path == null) {
            return false;
        }
        String lower = path.toLowerCase(Locale.ROOT);
        return VIDEO_EXTENSIONS.stream().anyMatch(lower::endsWith);
    }

    private Path buildNormalizedPath(Path normalizedDir, String relativePath) {
        Path rel = Path.of(relativePath);
        String fileName = rel.getFileName().toString();
        int dot = fileName.lastIndexOf('.');
        String base = dot > 0 ? fileName.substring(0, dot) : fileName;
        Path parent = rel.getParent();
        Path outputRel = (parent == null ? Path.of(base + ".mp4") : parent.resolve(base + ".mp4"));
        return normalizedDir.resolve(outputRel).normalize();
    }

    private String buildScaleFilter(int targetWidth, int targetHeight) {
        return String.format(Locale.ROOT,
                "scale=%d:%d:force_original_aspect_ratio=decrease,pad=%d:%d:(ow-iw)/2:(oh-ih)/2",
                targetWidth,
                targetHeight,
                targetWidth,
                targetHeight);
    }
}
