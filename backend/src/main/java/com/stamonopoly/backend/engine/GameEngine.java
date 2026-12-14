package com.stamonopoly.backend.engine;

import com.stamonopoly.backend.domain.BoardPosition;
import com.stamonopoly.backend.domain.GameState;
import com.stamonopoly.backend.domain.Player;

import java.util.ArrayList;
import java.util.List;

public final class GameEngine {
    private static final int MIN_PLAYERS = 2;
    private static final int MAX_PLAYERS = 6;
    private static final int STARTING_BALANCE = 1_500;

    public GameState createInitialState(int playerCount) {
        if (playerCount < MIN_PLAYERS || playerCount > MAX_PLAYERS) {
            throw new IllegalArgumentException(
                    "Player count must be between " + MIN_PLAYERS + " and " + MAX_PLAYERS + ".");
        }

        List<Player> players = new ArrayList<>(playerCount);
        for (int id = 1; id <= playerCount; id++) {
            players.add(new Player(id, STARTING_BALANCE, BoardPosition.GO));
        }
        return new GameState(players);
    }
}
