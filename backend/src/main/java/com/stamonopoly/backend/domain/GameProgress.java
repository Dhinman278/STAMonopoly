package com.stamonopoly.backend.domain;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable turn state separate from the initial turn-order rolls.
 */
public record GameProgress(
        List<Integer> playerOrder,
        int activePlayerIndex,
        int turnNumber,
        int consecutiveDoubles,
        Map<Integer, Integer> pygameTurns,
        PendingLanding pendingLanding,
        PendingPygameBail pendingPygameBail,
        PendingAuction pendingAuction,
        Set<Integer> skippedTurnPlayerIds) {

    public GameProgress {
        Objects.requireNonNull(playerOrder, "playerOrder must not be null");
        Objects.requireNonNull(pygameTurns, "pygameTurns must not be null");
        Objects.requireNonNull(skippedTurnPlayerIds, "skippedTurnPlayerIds must not be null");
        playerOrder = List.copyOf(playerOrder);
        pygameTurns = Map.copyOf(pygameTurns);
        skippedTurnPlayerIds = Set.copyOf(skippedTurnPlayerIds);
        if (turnNumber < 0 || consecutiveDoubles < 0 || consecutiveDoubles > 2) {
            throw new IllegalArgumentException("Turn counters are outside their valid range.");
        }
        if (playerOrder.isEmpty()) {
            if (activePlayerIndex != -1 || turnNumber != 0 || consecutiveDoubles != 0) {
                throw new IllegalArgumentException("A game without resolved order cannot have active turn state.");
            }
        } else if (activePlayerIndex < 0 || activePlayerIndex >= playerOrder.size() || turnNumber < 1) {
            throw new IllegalArgumentException("Active turn index and number must be valid.");
        }
        if (new HashSet<>(playerOrder).size() != playerOrder.size()
                || playerOrder.stream().anyMatch(id -> id == null || id < 1)) {
            throw new IllegalArgumentException("Turn order must contain unique positive player IDs.");
        }
        if (pygameTurns.values().stream().anyMatch(turns -> turns == null || turns < 0 || turns > 3)) {
            throw new IllegalArgumentException("Pygame turn attempts must be from 0 through 3.");
        }
        if (pendingLanding != null && pendingPygameBail != null) {
            throw new IllegalArgumentException("A game cannot have two pending actions.");
        }
        if (pendingLanding != null && pendingAuction != null) {
            throw new IllegalArgumentException("A game cannot have two pending actions.");
        }
        if (pendingPygameBail != null && pendingAuction != null) {
            throw new IllegalArgumentException("A game cannot have two pending actions.");
        }
        Integer activeId = playerOrder.isEmpty() ? null : playerOrder.get(activePlayerIndex);
        if (pendingLanding != null && !Objects.equals(activeId, pendingLanding.playerId())) {
            throw new IllegalArgumentException("Pending landing must belong to the active player.");
        }
        if (pendingPygameBail != null && !Objects.equals(activeId, pendingPygameBail.playerId())) {
            throw new IllegalArgumentException("Pending bail must belong to the active player.");
        }
        if (pendingAuction != null && !Objects.equals(activeId, pendingAuction.landerPlayerId())) {
            throw new IllegalArgumentException("Pending auction must belong to the active player.");
        }
        if (skippedTurnPlayerIds.stream().anyMatch(id -> id == null || id < 1)) {
            throw new IllegalArgumentException("Skipped turn player IDs must be positive.");
        }
    }

    public static GameProgress initial(List<Player> players, TurnOrder turnOrder) {
        Map<Integer, Integer> pygameTurns = new HashMap<>();
        players.forEach(player -> pygameTurns.put(player.id(), 0));
        if (turnOrder.isResolved()) {
            List<Integer> order = turnOrder.groups().stream()
                    .flatMap(group -> group.rolls().keySet().stream())
                    .toList();
            return new GameProgress(order, 0, 1, 0, pygameTurns, null, null, null, Set.of());
        }
        return new GameProgress(List.of(), -1, 0, 0, pygameTurns, null, null, null, Set.of());
    }

    public Integer activePlayerId() {
        return playerOrder.isEmpty() ? null : playerOrder.get(activePlayerIndex);
    }

    public int pygameTurnsFor(int playerId) {
        return pygameTurns.getOrDefault(playerId, 0);
    }

    public boolean hasResolvedOrder() {
        return !playerOrder.isEmpty();
    }

    public Set<Integer> playerIdsInOrder() {
        return Set.copyOf(playerOrder);
    }
}
