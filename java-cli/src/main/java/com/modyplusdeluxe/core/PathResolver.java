package com.modyplusdeluxe.core;

import java.nio.file.Path;

public final class PathResolver {
    private PathResolver() {
    }

    public static Path resolveInput(Path assetsDir, String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        Path path = Path.of(input);
        if (path.isAbsolute()) {
            return path;
        }
        return assetsDir.resolve(path).normalize();
    }

    public static Path resolveOutput(Path workdir, String output) {
        if (output == null || output.isBlank()) {
            return null;
        }
        Path path = Path.of(output);
        if (path.isAbsolute()) {
            return path;
        }
        return workdir.resolve(path).normalize();
    }

    public static Path resolveWorkdirRelative(Path workdir, String file) {
        if (file == null || file.isBlank()) {
            return null;
        }
        Path path = Path.of(file);
        if (path.isAbsolute()) {
            return path;
        }
        return workdir.resolve(path).normalize();
    }
}
