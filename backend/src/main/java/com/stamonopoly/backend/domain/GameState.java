package com.stamonopoly.backend.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record GameState(
        List<Player> players,
        TurnOrder turnOrder,
        GameProgress progress,
        PropertyRegistry propertyRegistry,
        CardDeck chanceDeck,
        CardDeck communityChestDeck,
        int bankBalance,
        Set<Integer> eliminatedPlayerIds,
        Set<Integer> retainedGetOutOfPygameCards) {

    public GameState(List<Player> players, TurnOrder turnOrder) {
        this(
                players,
                turnOrder,
                GameProgress.initial(players, turnOrder),
                PropertyRegistry.standard(),
                CardDeck.chanceDeck(),
                CardDeck.communityChestDeck(),
                0,
                Set.of(),
                Set.of());
    }

    public GameState(List<Player> players, TurnOrder turnOrder, GameProgress progress) {
        this(
                players,
                turnOrder,
                progress,
                PropertyRegistry.standard(),
                CardDeck.chanceDeck(),
                CardDeck.communityChestDeck(),
                0,
                Set.of(),
                Set.of());
    }

    public GameState {
        players = List.copyOf(players);
        Objects.requireNonNull(turnOrder, "turnOrder must not be null");
        Objects.requireNonNull(progress, "progress must not be null");
        Objects.requireNonNull(propertyRegistry, "propertyRegistry must not be null");
        Objects.requireNonNull(chanceDeck, "chanceDeck must not be null");
        Objects.requireNonNull(communityChestDeck, "communityChestDeck must not be null");
        Objects.requireNonNull(eliminatedPlayerIds, "eliminatedPlayerIds must not be null");
        Objects.requireNonNull(retainedGetOutOfPygameCards,
                "retainedGetOutOfPygameCards must not be null");

        eliminatedPlayerIds = Set.copyOf(eliminatedPlayerIds);
        retainedGetOutOfPygameCards = Set.copyOf(retainedGetOutOfPygameCards);

        Set<Integer> playerIds = new HashSet<>();
        Set<GamePiece> selectedPieces = new HashSet<>();
        for (Player player : players) {
            if (!playerIds.add(player.id())) {
                throw new IllegalArgumentException("Player identifiers must be unique.");
            }
            if (!selectedPieces.add(player.piece())) {
                throw new IllegalArgumentException("Each player must have a unique game piece.");
            }
        }

        if (!playerIds.equals(turnOrder.playerIds())) {
            throw new IllegalArgumentException("Turn order must include exactly the players in this game.");
        }
        if (!progress.pygameTurns().keySet().equals(playerIds)) {
            throw new IllegalArgumentException("Pygame tracking must include exactly the players in this game.");
        }
        if (progress.hasResolvedOrder() && !Set.copyOf(progress.playerOrder()).equals(playerIds)) {
            throw new IllegalArgumentException("Resolved player order must include every player exactly once.");
        }
        if (progress.hasResolvedOrder() != turnOrder.isResolved()) {
            throw new IllegalArgumentException("Turn progress must agree with initial turn-order resolution.");
        }
        if (eliminatedPlayerIds.stream().anyMatch(id -> id == null || id < 1)) {
            throw new IllegalArgumentException("Eliminated player IDs must be positive.");
        }
        if (eliminatedPlayerIds.stream().anyMatch(id -> !playerIds.contains(id))) {
            throw new IllegalArgumentException("Eliminated player IDs must belong to players in this game.");
        }
        if (retainedGetOutOfPygameCards.stream().anyMatch(id -> id == null || id < 1)) {
            throw new IllegalArgumentException("Retained card player IDs must be positive.");
        }
        if (retainedGetOutOfPygameCards.stream().anyMatch(id -> !playerIds.contains(id))) {
            throw new IllegalArgumentException("Retained card player IDs must belong to players in this game.");
        }
    }
}
