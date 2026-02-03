package com.modyplusdeluxe.core;

import com.modyplusdeluxe.core.model.Operation;
import com.modyplusdeluxe.core.model.RuleSet;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public final class RemixRuleEngine {
    private final LogSink log;
    private final FFmpegRunner runner;
    private final FFmpegCommandBuilder builder;

    public RemixRuleEngine(LogSink log, FFmpegRunner runner, FFmpegCommandBuilder builder) {
        this.log = log;
        this.runner = runner;
        this.builder = builder;
    }

    public List<CommandLine> buildCommandLines(RuleSet ruleSet) throws IOException {
        List<CommandLine> commands = new ArrayList<>();
        for (Operation operation : ruleSet.getOperations()) {
            commands.addAll(builder.build(operation));
        }
        return commands;
    }

    public int execute(RuleSet ruleSet, boolean dryRun) throws IOException {
        List<CommandLine> commands = buildCommandLines(ruleSet);
        if (commands.isEmpty()) {
            log.info("No operations defined in rules; nothing to execute.");
            return 0;
        }

        int exitCode = 0;
        for (CommandLine command : commands) {
            ensureOutputDirectory(command);
            exitCode = runner.run(command.executable(), command.args(), dryRun);
            if (exitCode != 0) {
                log.error("Stopping execution due to FFmpeg failure.");
                break;
            }
        }
        return exitCode;
    }

    private void ensureOutputDirectory(CommandLine command) throws IOException {
        if (command.args().isEmpty()) {
            return;
        }
        String last = command.args().get(command.args().size() - 1);
        if (last.endsWith(".txt")) {
            return;
        }
        var path = java.nio.file.Path.of(last);
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
    }
}
