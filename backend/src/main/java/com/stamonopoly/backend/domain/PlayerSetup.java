package com.stamonopoly.backend.domain;

public record PlayerSetup(String name, GamePiece piece) {
    public PlayerSetup {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Player name must not be blank.");
        }
        name = name.strip();
        if (piece == null) {
            throw new IllegalArgumentException("Player game piece must be provided.");
        }
    }
}
