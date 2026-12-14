package com.stamonopoly.backend.domain;

import java.util.Objects;

public record Player(int id, int balance, BoardPosition position) {
    public Player {
        Objects.requireNonNull(position, "position must not be null");
    }
}
