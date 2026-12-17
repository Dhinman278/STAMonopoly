package com.stamonopoly.backend.engine;

import com.stamonopoly.backend.domain.DiceRoll;
import com.stamonopoly.backend.domain.FinancialTransaction;
import com.stamonopoly.backend.domain.GameState;

import java.util.List;
import java.util.Objects;

public record TurnActionResult(
        GameState gameState,
        DiceRoll roll,
        String outcome,
        boolean goSalaryAwarded,
        boolean extraRollAvailable,
        boolean turnEnded,
        List<FinancialTransaction> transactions) {
    public TurnActionResult(
            GameState gameState,
            DiceRoll roll,
            String outcome,
            boolean goSalaryAwarded,
            boolean extraRollAvailable,
            boolean turnEnded) {
        this(gameState, roll, outcome, goSalaryAwarded, extraRollAvailable, turnEnded, List.of());
    }

    public TurnActionResult {
        Objects.requireNonNull(gameState, "gameState must not be null");
        if (outcome == null || outcome.isBlank()) {
            throw new IllegalArgumentException("Action outcome must not be blank.");
        }
        outcome = outcome.strip();
        transactions = List.copyOf(transactions);
    }
}
