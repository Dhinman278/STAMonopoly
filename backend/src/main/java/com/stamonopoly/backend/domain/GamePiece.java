package com.stamonopoly.backend.domain;

public record GamePiece(String identifier) {
    public GamePiece {
        if (identifier == null || identifier.isBlank()) {
            throw new IllegalArgumentException("Game piece identifier must not be blank.");
        }
        identifier = identifier.strip();
    }
}
