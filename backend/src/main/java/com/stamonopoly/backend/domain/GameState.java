package com.stamonopoly.backend.domain;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
        Map<Integer, Set<HeldGoOutOfPygameCard>> heldGoOutOfPygameCards,
        PendingTrade pendingTrade) {

    public GameState(List<Player> players, TurnOrder turnOrder) {
        this(
                players,
                turnOrder,
                GameProgress.initial(players, turnOrder),
                PropertyRegistry.standard(),
                CardDeck.chanceDeck().shuffled(),
                CardDeck.communityChestDeck().shuffled(),
                0,
                Set.of(),
                Map.of(),
                null);
    }

    public GameState(List<Player> players, TurnOrder turnOrder, GameProgress progress) {
        this(
                players,
                turnOrder,
                progress,
                PropertyRegistry.standard(),
                CardDeck.chanceDeck().shuffled(),
                CardDeck.communityChestDeck().shuffled(),
                0,
                Set.of(),
                Map.of(),
                null);
    }

    public GameState(
            List<Player> players,
            TurnOrder turnOrder,
            GameProgress progress,
            PropertyRegistry propertyRegistry,
            CardDeck chanceDeck,
            CardDeck communityChestDeck,
            int bankBalance,
            Set<Integer> eliminatedPlayerIds,
            Map<Integer, Set<HeldGoOutOfPygameCard>> heldGoOutOfPygameCards) {
        this(
                players,
                turnOrder,
                progress,
                propertyRegistry,
                chanceDeck,
                communityChestDeck,
                bankBalance,
                eliminatedPlayerIds,
                heldGoOutOfPygameCards,
                null);
    }

    public GameState {
        players = List.copyOf(players);
        Objects.requireNonNull(turnOrder, "turnOrder must not be null");
        Objects.requireNonNull(progress, "progress must not be null");
        Objects.requireNonNull(propertyRegistry, "propertyRegistry must not be null");
        Objects.requireNonNull(chanceDeck, "chanceDeck must not be null");
        Objects.requireNonNull(communityChestDeck, "communityChestDeck must not be null");
        Objects.requireNonNull(eliminatedPlayerIds, "eliminatedPlayerIds must not be null");
        Objects.requireNonNull(heldGoOutOfPygameCards,
                "heldGoOutOfPygameCards must not be null");

        eliminatedPlayerIds = Set.copyOf(eliminatedPlayerIds);
        Map<Integer, Set<HeldGoOutOfPygameCard>> copiedHeld = new HashMap<>();
        heldGoOutOfPygameCards.forEach((playerId, cards) -> {
            if (playerId < 1) {
                throw new IllegalArgumentException("Held-card player IDs must be positive.");
            }
            Set<HeldGoOutOfPygameCard> copiedCards = Set.copyOf(cards);
            copiedHeld.put(playerId, copiedCards);
        });
        heldGoOutOfPygameCards = Map.copyOf(copiedHeld);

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
        Set<String> heldCardKeys = new HashSet<>();
        heldGoOutOfPygameCards.forEach((playerId, cards) -> {
            if (!playerIds.contains(playerId)) {
                throw new IllegalArgumentException("Held-card player IDs must belong to players in this game.");
            }
            for (HeldGoOutOfPygameCard held : cards) {
                if (!held.card().retainable()) {
                    throw new IllegalArgumentException("Only retainable cards can be held.");
                }
                if (!heldCardKeys.add(held.card().id() + ":" + held.deck())) {
                    throw new IllegalArgumentException("A Get Out of Pygame Free card cannot be held twice.");
                }
            }
        });

        if (pendingTrade != null) {
            if (!playerIds.contains(pendingTrade.proposerId())
                    || !playerIds.contains(pendingTrade.receiverId())) {
                throw new IllegalArgumentException("A pending trade must involve players in this game.");
            }
            if (eliminatedPlayerIds.contains(pendingTrade.proposerId())
                    || eliminatedPlayerIds.contains(pendingTrade.receiverId())) {
                throw new IllegalArgumentException("A pending trade cannot involve an eliminated player.");
            }
            for (String spaceId : pendingTrade.propertySpaceIds()) {
                PropertyState state = propertyRegistry.stateFor(spaceId);
                if (state.ownerId() != pendingTrade.proposerId()) {
                    throw new IllegalArgumentException("A pending trade property must be owned by the proposer.");
                }
                if (state.computers() > 0 || state.servers() > 0) {
                    throw new IllegalArgumentException("A pending trade property cannot have buildings.");
                }
            }
            if (pendingTrade.proposerCard() != null
                    && !heldGoOutOfPygameCards
                    .getOrDefault(pendingTrade.proposerId(), Set.of())
                    .contains(pendingTrade.proposerCard())) {
                throw new IllegalArgumentException("The proposer does not hold the offered card.");
            }
            if (pendingTrade.receiverCard() != null
                    && !heldGoOutOfPygameCards
                    .getOrDefault(pendingTrade.receiverId(), Set.of())
                    .contains(pendingTrade.receiverCard())) {
                throw new IllegalArgumentException("The receiver does not hold the offered card.");
            }
        }
    }
}
