package com.modyplusdeluxe.core.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class GlobalConfig {
    @JsonProperty("workdir")
    private String workdir = "output";

    @JsonProperty("assets_dir")
    private String assetsDir = "assets";

    public String getWorkdir() {
        return workdir;
    }

    public String getAssetsDir() {
        return assetsDir;
    }
}
