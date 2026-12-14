package com.stamonopoly.backend.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

public record TurnOrder(Set<Integer> playerIds, Map<Integer, DiceRoll> rolls) {
    public TurnOrder {
        if (playerIds == null || playerIds.size() < 2 || playerIds.size() > 6
                || playerIds.stream().anyMatch(id -> id == null || id < 1)) {
            throw new IllegalArgumentException("Turn order must contain IDs for 2 through 6 players.");
        }
        Set<Integer> configuredPlayerIds = Set.copyOf(playerIds);
        if (rolls == null) {
            throw new IllegalArgumentException("Turn-order rolls must not be null.");
        }
        rolls.forEach((playerId, roll) -> {
            if (playerId == null || !configuredPlayerIds.contains(playerId) || roll == null) {
                throw new IllegalArgumentException("Each roll must belong to a player in this game.");
            }
        });
        playerIds = configuredPlayerIds;
        rolls = Map.copyOf(rolls);
    }

    public boolean isComplete() {
        return rolls.keySet().equals(playerIds);
    }

    public List<TurnOrderGroup> groups() {
        if (!isComplete()) {
            throw new IllegalStateException("Turn order cannot be grouped until every player has rolled.");
        }

        Map<Integer, Map<Integer, DiceRoll>> rollsByTotal = new TreeMap<>(Comparator.reverseOrder());
        rolls.forEach((playerId, roll) ->
                rollsByTotal.computeIfAbsent(roll.total(), ignored -> new HashMap<>()).put(playerId, roll));
        List<TurnOrderGroup> groups = new ArrayList<>(rollsByTotal.size());
        rollsByTotal.forEach((total, playerRolls) -> groups.add(new TurnOrderGroup(total, playerRolls)));
        return List.copyOf(groups);
    }

    public boolean isResolved() {
        return isComplete() && groups().stream().noneMatch(TurnOrderGroup::isTied);
    }
}
