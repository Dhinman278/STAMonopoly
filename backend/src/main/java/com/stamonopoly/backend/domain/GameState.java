package com.stamonopoly.backend.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record GameState(List<Player> players, TurnOrder turnOrder) {
    public GameState {
        players = List.copyOf(players);
        Objects.requireNonNull(turnOrder, "turnOrder must not be null");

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
    }
}
