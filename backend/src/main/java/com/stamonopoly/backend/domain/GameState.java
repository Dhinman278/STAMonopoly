package com.stamonopoly.backend.domain;

import java.util.List;

public record GameState(List<Player> players) {
    public GameState {
        players = List.copyOf(players);
    }
}
