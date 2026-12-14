package com.stamonopoly.backend.engine;

import com.stamonopoly.backend.domain.BoardPosition;
import com.stamonopoly.backend.domain.GameState;

import java.util.Objects;

public record MovementResult(
        GameState gameState,
        BoardPosition landedPosition,
        BoardPosition finalPosition,
        boolean goSalaryAwarded,
        boolean sentToPygame,
        boolean turnEndsImmediately) {
    public MovementResult {
        Objects.requireNonNull(gameState, "gameState must not be null");
        Objects.requireNonNull(landedPosition, "landedPosition must not be null");
        Objects.requireNonNull(finalPosition, "finalPosition must not be null");
    }
}
