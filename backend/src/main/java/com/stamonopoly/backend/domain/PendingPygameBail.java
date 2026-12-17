package com.stamonopoly.backend.domain;

import java.util.Objects;

/**
 * Stores the third failed Pygame roll until its required bail can be paid.
 */
public record PendingPygameBail(int playerId, DiceRoll roll) {
    public PendingPygameBail {
        if (playerId < 1) {
            throw new IllegalArgumentException("Pending bail player ID must be positive.");
        }
        Objects.requireNonNull(roll, "roll must not be null");
        if (roll.firstDie() == roll.secondDie()) {
            throw new IllegalArgumentException("A pending forced bail requires a non-double roll.");
        }
    }
}
