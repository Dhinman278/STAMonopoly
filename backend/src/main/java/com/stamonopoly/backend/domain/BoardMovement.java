package com.stamonopoly.backend.domain;

import java.util.Objects;

public record BoardMovement(BoardPosition destination, boolean passedGo) {
    public BoardMovement {
        Objects.requireNonNull(destination, "destination must not be null");
    }
}
