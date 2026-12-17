package com.stamonopoly.backend.engine;

import com.stamonopoly.backend.domain.BoardPosition;
import com.stamonopoly.backend.domain.FinancialTransaction;
import com.stamonopoly.backend.domain.GameState;

import java.util.List;
import java.util.Objects;

public record MovementResult(
        GameState gameState,
        BoardPosition landedPosition,
        BoardPosition finalPosition,
        boolean goSalaryAwarded,
        boolean sentToPygame,
        boolean turnEndsImmediately,
        List<FinancialTransaction> transactions) {
    public MovementResult(
            GameState gameState,
            BoardPosition landedPosition,
            BoardPosition finalPosition,
            boolean goSalaryAwarded,
            boolean sentToPygame,
            boolean turnEndsImmediately) {
        this(gameState, landedPosition, finalPosition, goSalaryAwarded, sentToPygame, turnEndsImmediately, List.of());
    }

    public MovementResult {
        Objects.requireNonNull(gameState, "gameState must not be null");
        Objects.requireNonNull(landedPosition, "landedPosition must not be null");
        Objects.requireNonNull(finalPosition, "finalPosition must not be null");
        transactions = List.copyOf(transactions);
    }
}
