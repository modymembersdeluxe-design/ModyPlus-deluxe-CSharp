package com.modyplusdeluxe.core.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class MediaIndex {
    @JsonProperty("assets")
    private List<MediaAsset> assets = new ArrayList<>();

    public List<MediaAsset> getAssets() {
        return assets;
    }

    public Optional<MediaAsset> findByPath(String path) {
        if (path == null) {
            return Optional.empty();
        }
        String normalized = normalize(path);
        return assets.stream()
                .filter(asset -> normalize(asset.getPath()).equals(normalized))
                .findFirst();
    }

    private String normalize(String value) {
        return value.replace('\\', '/').toLowerCase();
    }
}
