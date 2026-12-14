package com.stamonopoly.backend.domain;

import java.util.Objects;

public record BoardSpace(String id, String label, BoardSpaceType type) {
    public BoardSpace {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Board-space ID must not be blank.");
        }
        id = id.strip();
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("Board-space label must not be blank.");
        }
        label = label.strip();
        Objects.requireNonNull(type, "Board-space type must not be null.");
    }
}
