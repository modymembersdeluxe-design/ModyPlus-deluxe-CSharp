package com.modyplusdeluxe.core.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.HashMap;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class NormalizeCache {
    @JsonProperty("entries")
    private Map<String, NormalizeEntry> entries = new HashMap<>();

    public Map<String, NormalizeEntry> getEntries() {
        return entries;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class NormalizeEntry {
        @JsonProperty("size_bytes")
        private long sizeBytes;

        @JsonProperty("last_modified")
        private long lastModified;

        public NormalizeEntry() {
        }

        public NormalizeEntry(long sizeBytes, long lastModified) {
            this.sizeBytes = sizeBytes;
            this.lastModified = lastModified;
        }

        public long getSizeBytes() {
            return sizeBytes;
        }

        public long getLastModified() {
            return lastModified;
        }

        public boolean matches(long size, long modified) {
            return sizeBytes == size && lastModified == modified;
        }
    }
}
