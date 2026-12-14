package com.stamonopoly.backend.domain;

import java.util.Objects;

public record Player(int id, String name, GamePiece piece, int balance, BoardPosition position) {
    public Player {
        if (id < 1) {
            throw new IllegalArgumentException("Player identifier must be positive.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Player name must not be blank.");
        }
        name = name.strip();
        Objects.requireNonNull(piece, "piece must not be null");
        Objects.requireNonNull(position, "position must not be null");
    }
}
