package com.modyplusdeluxe.core.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class PreprocessingConfig {
    @JsonProperty("target_width")
    private int targetWidth = 1280;

    @JsonProperty("target_height")
    private int targetHeight = 720;

    @JsonProperty("target_fps")
    private int targetFps = 30;

    @JsonProperty("normalize_all")
    private boolean normalizeAll = false;

    @JsonProperty("normalize_workers")
    private int normalizeWorkers = 2;

    public int getTargetWidth() {
        return targetWidth;
    }

    public int getTargetHeight() {
        return targetHeight;
    }

    public int getTargetFps() {
        return targetFps;
    }

    public boolean isNormalizeAll() {
        return normalizeAll;
    }

    public int getNormalizeWorkers() {
        return Math.max(1, normalizeWorkers);
    }
}
