package com.modyplusdeluxe.core;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

public final class FFmpegRunner {
    private final LogSink log;

    public FFmpegRunner(LogSink log) {
        this.log = log;
    }

    public int run(Path executable, List<String> arguments, boolean dryRun) {
        String commandLine = renderCommand(executable, arguments);
        log.info(commandLine);

        if (dryRun) {
            return 0;
        }

        ProcessBuilder builder = new ProcessBuilder();
        builder.command(buildCommand(executable, arguments));
        builder.inheritIO();
        try {
            Process process = builder.start();
            return process.waitFor();
        } catch (IOException ex) {
            log.error("Failed to run command: " + ex.getMessage());
            return 1;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.error("Command interrupted: " + ex.getMessage());
            return 1;
        }
    }

    public static String renderCommand(Path executable, List<String> arguments) {
        return buildCommand(executable, arguments).stream()
                .map(FFmpegRunner::quoteArg)
                .collect(Collectors.joining(" "));
    }

    private static List<String> buildCommand(Path executable, List<String> arguments) {
        List<String> command = arguments.stream().collect(Collectors.toList());
        command.add(0, executable.toString());
        return command;
    }

    private static String quoteArg(String value) {
        if (value.contains(" ") || value.contains("\"") || value.contains("\t")) {
            return "\"" + value.replace("\"", "\\\"") + "\"";
        }
        return value;
    }
}
