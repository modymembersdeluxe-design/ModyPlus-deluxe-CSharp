package com.modyplusdeluxe.core.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class Range {
    @JsonProperty("start")
    private double start;

    @JsonProperty("end")
    private double end;

    public double getStart() {
        return start;
    }

    public double getEnd() {
        return end;
    }
}
