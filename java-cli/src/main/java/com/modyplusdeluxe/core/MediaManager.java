package com.modyplusdeluxe.core;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.modyplusdeluxe.core.model.MediaAsset;
import com.modyplusdeluxe.core.model.MediaIndex;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class MediaManager {
    private static final List<String> EXTENSIONS = List.of(".mp4", ".mov", ".mkv", ".avi", ".webm", ".gif", ".mp3", ".wav", ".flac", ".aac", ".ogg");

    private final LogSink log;
    private final ObjectMapper mapper;

    public MediaManager(LogSink log) {
        this.log = log;
        this.mapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    public MediaIndex indexAssets(Path ffprobePath, Path assetsDir, Path outputDir) throws IOException {
        if (!Files.isDirectory(assetsDir)) {
            throw new IOException("Assets directory not found: " + assetsDir);
        }

        MediaIndex index = new MediaIndex();
        List<MediaAsset> assets = new ArrayList<>();

        try (var stream = Files.walk(assetsDir)) {
            stream.filter(Files::isRegularFile)
                    .filter(path -> hasAllowedExtension(path))
                    .forEach(path -> {
                        try {
                            assets.add(probeAsset(ffprobePath, assetsDir, path));
                        } catch (IOException ex) {
                            log.warn("Failed to probe " + path + ": " + ex.getMessage());
                        }
                    });
        }

        index.getAssets().addAll(assets);
        Files.createDirectories(outputDir);
        Path indexPath = outputDir.resolve("media_index.json");
        mapper.writeValue(indexPath.toFile(), index);
        log.info("Wrote media index: " + indexPath);

        return index;
    }

    private boolean hasAllowedExtension(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return EXTENSIONS.stream().anyMatch(name::endsWith);
    }

    private MediaAsset probeAsset(Path ffprobePath, Path assetsDir, Path path) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(
                ffprobePath.toString(),
                "-v", "quiet",
                "-print_format", "json",
                "-show_format",
                "-show_streams",
                path.toString()
        );
        builder.redirectErrorStream(true);
        try {
            Process process = builder.start();
            String json = new String(process.getInputStream().readAllBytes());
            int exit = process.waitFor();
            if (exit != 0) {
                throw new IOException("ffprobe exit code " + exit);
            }
            FfprobeResult result = mapper.readValue(json, FfprobeResult.class);
            MediaAsset asset = new MediaAsset(assetsDir.relativize(path).toString());
            asset.setDuration(result.getDuration());
            asset.setStreams(result.getStreamTypes());
            asset.setWidth(result.getVideoWidth());
            asset.setHeight(result.getVideoHeight());
            asset.setFps(result.getVideoFps());
            asset.setSizeBytes(Files.size(path));
            asset.setLastModified(Files.getLastModifiedTime(path).toMillis());
            return asset;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("ffprobe interrupted", ex);
        }
    }

    private static final class FfprobeResult {
        public Format format;
        public List<Stream> streams = List.of();

        public Double getDuration() {
            if (format == null || format.duration == null) {
                return null;
            }
            try {
                return Double.parseDouble(format.duration);
            } catch (NumberFormatException ex) {
                return null;
            }
        }

        public List<String> getStreamTypes() {
            return streams.stream().map(stream -> stream.codec_type).toList();
        }

        public Integer getVideoWidth() {
            return streams.stream()
                    .filter(stream -> "video".equals(stream.codec_type))
                    .map(stream -> stream.width)
                    .filter(width -> width != null && width > 0)
                    .findFirst()
                    .orElse(null);
        }

        public Integer getVideoHeight() {
            return streams.stream()
                    .filter(stream -> "video".equals(stream.codec_type))
                    .map(stream -> stream.height)
                    .filter(height -> height != null && height > 0)
                    .findFirst()
                    .orElse(null);
        }

        public Double getVideoFps() {
            return streams.stream()
                    .filter(stream -> "video".equals(stream.codec_type))
                    .map(stream -> stream.r_frame_rate)
                    .filter(rate -> rate != null && !rate.isBlank())
                    .map(MediaManager::parseFps)
                    .findFirst()
                    .orElse(null);
        }
    }

    private static final class Format {
        public String duration;
    }

    private static final class Stream {
        public String codec_type;
        public Integer width;
        public Integer height;
        public String r_frame_rate;
    }

    private static Double parseFps(String rate) {
        String[] parts = rate.split("/");
        if (parts.length == 2) {
            try {
                double numerator = Double.parseDouble(parts[0]);
                double denominator = Double.parseDouble(parts[1]);
                if (denominator != 0) {
                    return numerator / denominator;
                }
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        try {
            return Double.parseDouble(rate);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
