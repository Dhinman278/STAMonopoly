package com.stamonopoly.backend.domain;

import java.util.Objects;

/**
 * Stores a Pygame bail attempt until its required bail can be paid.
 * The third failed attempt is mandatory; the first two may also be declined
 * by remaining in Pygame.
 */
public record PendingPygameBail(int playerId, DiceRoll roll, boolean mandatory) {
    public PendingPygameBail(int playerId, DiceRoll roll) {
        this(playerId, roll, true);
    }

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
