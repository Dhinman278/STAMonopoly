package com.stamonopoly.backend.domain;

import java.util.Objects;

/**
 * A landed board space awaiting resolution: either a blocked action or a pending purchase decision.
 */
public record PendingLanding(
        int playerId,
        BoardPosition position,
        BoardSpace space,
        DiceRoll roll,
        String blocker,
        Integer purchasePrice) {

    public PendingLanding {
        if (playerId < 1) {
            throw new IllegalArgumentException("Pending landing player ID must be positive.");
        }
        Objects.requireNonNull(position, "position must not be null");
        Objects.requireNonNull(space, "space must not be null");
        Objects.requireNonNull(roll, "roll must not be null");
        if (blocker == null || blocker.isBlank()) {
            throw new IllegalArgumentException("Pending landing blocker must not be blank.");
        }
        blocker = blocker.strip();
        if (purchasePrice != null && purchasePrice < 0) {
            throw new IllegalArgumentException("Purchase price must not be negative.");
        }
    }

    public boolean isPurchaseAvailable() {
        return purchasePrice != null;
    }
}
