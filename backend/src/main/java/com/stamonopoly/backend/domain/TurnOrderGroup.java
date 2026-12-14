package com.stamonopoly.backend.domain;

import java.util.Map;

public record TurnOrderGroup(int total, Map<Integer, DiceRoll> rolls) {
    public TurnOrderGroup {
        if (rolls == null || rolls.isEmpty()) {
            throw new IllegalArgumentException("Turn-order group must contain player rolls.");
        }
        rolls.forEach((playerId, roll) -> {
            if (playerId == null || playerId < 1 || roll == null || roll.total() != total) {
                throw new IllegalArgumentException("Turn-order group must match each player's roll total.");
            }
        });
        rolls = Map.copyOf(rolls);
    }

    public boolean isTied() {
        return rolls.size() > 1;
    }
}
