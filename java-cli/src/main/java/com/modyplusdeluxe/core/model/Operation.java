package com.modyplusdeluxe.core.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class Operation {
    @JsonProperty("type")
    private String type;

    @JsonProperty("input")
    private String input;

    @JsonProperty("inputs")
    private List<String> inputs = new ArrayList<>();

    @JsonProperty("output")
    private String output;

    @JsonProperty("start")
    private Double start;

    @JsonProperty("end")
    private Double end;

    @JsonProperty("duration")
    private Double duration;

    @JsonProperty("repeats")
    private Integer repeats;

    @JsonProperty("overlay")
    private String overlay;

    @JsonProperty("overlay_scale")
    private Double overlayScale;

    @JsonProperty("position")
    private String position;

    @JsonProperty("semitones")
    private Double semitones;

    @JsonProperty("count")
    private Integer count;

    @JsonProperty("min_len")
    private Double minLen;

    @JsonProperty("max_len")
    private Double maxLen;

    @JsonProperty("shuffle")
    private Boolean shuffle;

    @JsonProperty("ranges")
    private List<Range> ranges = new ArrayList<>();

    @JsonProperty("file")
    private String file;

    @JsonProperty("loop")
    private Boolean loop;

    public String getType() {
        return type == null ? "" : type;
    }

    public String getInput() {
        return input;
    }

    public List<String> getInputs() {
        return inputs == null ? List.of() : inputs;
    }

    public String getOutput() {
        return output;
    }

    public Double getStart() {
        return start;
    }

    public Double getEnd() {
        return end;
    }

    public Double getDuration() {
        return duration;
    }

    public Integer getRepeats() {
        return repeats;
    }

    public String getOverlay() {
        return overlay;
    }

    public Double getOverlayScale() {
        return overlayScale;
    }

    public String getPosition() {
        return position;
    }

    public Double getSemitones() {
        return semitones;
    }

    public Integer getCount() {
        return count;
    }

    public Double getMinLen() {
        return minLen;
    }

    public Double getMaxLen() {
        return maxLen;
    }

    public Boolean getShuffle() {
        return shuffle;
    }

    public List<Range> getRanges() {
        return ranges == null ? List.of() : ranges;
    }

    public String getFile() {
        return file;
    }

    public Boolean getLoop() {
        return loop;
    }
}
