package com.modyplusdeluxe.cli;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.modyplusdeluxe.core.FFmpegCommandBuilder;
import com.modyplusdeluxe.core.FFmpegRunner;
import com.modyplusdeluxe.core.LogSink;
import com.modyplusdeluxe.core.MediaManager;
import com.modyplusdeluxe.core.Preprocessor;
import com.modyplusdeluxe.core.RemixRuleEngine;
import com.modyplusdeluxe.core.model.MediaIndex;
import com.modyplusdeluxe.core.model.RuleSet;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public final class Main {
    public static void main(String[] args) {
        LogSink log = new LogSink();
        if (args.length < 2) {
            log.error("Usage: modyplus_deluxe.exe <path_to_ffmpeg.exe> <rules.json> [--dry-run]");
            System.exit(1);
        }

        Path ffmpegPath = Path.of(args[0]);
        Path rulesPath = Path.of(args[1]);
        boolean dryRun = Arrays.asList(args).contains("--dry-run");

        if (!Files.exists(ffmpegPath)) {
            log.error("ffmpeg.exe not found: " + ffmpegPath);
            System.exit(1);
        }
        if (!Files.exists(rulesPath)) {
            log.error("rules.json not found: " + rulesPath);
            System.exit(1);
        }

        Path ffprobePath = ffmpegPath.getParent().resolve("ffprobe.exe");
        Path ffplayPath = ffmpegPath.getParent().resolve("ffplay.exe");
        if (!Files.exists(ffprobePath)) {
            log.error("ffprobe.exe not found next to ffmpeg.exe: " + ffprobePath);
            System.exit(1);
        }
        if (!Files.exists(ffplayPath)) {
            log.warn("ffplay.exe not found next to ffmpeg.exe; preview operations will fail.");
        }

        ObjectMapper mapper = new ObjectMapper()
                .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        try {
            RuleSet ruleSet = mapper.readValue(rulesPath.toFile(), RuleSet.class);
            Path workdir = Path.of(ruleSet.getGlobal().getWorkdir()).normalize();
            Path assetsDir = Path.of(ruleSet.getGlobal().getAssetsDir()).normalize();

            MediaManager mediaManager = new MediaManager(log);
            MediaIndex index = mediaManager.indexAssets(ffprobePath, assetsDir, workdir);

            if (ruleSet.getPreprocessing().isNormalizeAll()) {
                Preprocessor preprocessor = new Preprocessor(log);
                preprocessor.normalizeAssets(
                        ffmpegPath,
                        assetsDir,
                        workdir,
                        index,
                        ruleSet.getPreprocessing().getTargetWidth(),
                        ruleSet.getPreprocessing().getTargetHeight(),
                        ruleSet.getPreprocessing().getTargetFps(),
                        ruleSet.getPreprocessing().getNormalizeWorkers(),
                        dryRun
                );
            }

            FFmpegCommandBuilder commandBuilder = new FFmpegCommandBuilder(log, ffmpegPath, ffplayPath, assetsDir, workdir, index);
            FFmpegRunner runner = new FFmpegRunner(log);
            RemixRuleEngine engine = new RemixRuleEngine(log, runner, commandBuilder);
            int exitCode = engine.execute(ruleSet, dryRun);
            System.exit(exitCode);
        } catch (Exception ex) {
            log.error("Failed to run Mody+ Deluxe: " + ex.getMessage());
            System.exit(1);
        }
    }
}
