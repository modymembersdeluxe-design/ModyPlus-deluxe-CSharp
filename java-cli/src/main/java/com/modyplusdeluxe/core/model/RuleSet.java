package com.modyplusdeluxe.core.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class RuleSet {
    @JsonProperty("global")
    private GlobalConfig global = new GlobalConfig();

    @JsonProperty("preprocessing")
    private PreprocessingConfig preprocessing = new PreprocessingConfig();

    @JsonProperty("operations")
    private List<Operation> operations = new ArrayList<>();

    public GlobalConfig getGlobal() {
        return global;
    }

    public PreprocessingConfig getPreprocessing() {
        return preprocessing;
    }

    public List<Operation> getOperations() {
        return operations;
    }
}
