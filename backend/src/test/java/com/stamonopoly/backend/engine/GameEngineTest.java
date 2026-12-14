package com.stamonopoly.backend.engine;

import com.stamonopoly.backend.domain.BoardPosition;
import com.stamonopoly.backend.domain.GameState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GameEngineTest {
    private final GameEngine gameEngine = new GameEngine();

    @Test
    void startsMinimumSupportedGameWithDocumentedPlayerState() {
        GameState game = gameEngine.createInitialState(2);

        assertEquals(2, game.players().size());
        assertEquals(1, game.players().get(0).id());
        assertEquals(1_500, game.players().get(0).balance());
        assertEquals(BoardPosition.GO, game.players().get(0).position());
        assertEquals(2, game.players().get(1).id());
        assertEquals(1_500, game.players().get(1).balance());
        assertEquals(BoardPosition.GO, game.players().get(1).position());
    }

    @Test
    void startsMaximumSupportedGame() {
        GameState game = gameEngine.createInitialState(6);

        assertEquals(6, game.players().size());
        game.players().forEach(player -> {
            assertEquals(1_500, player.balance());
            assertEquals(BoardPosition.GO, player.position());
        });
    }

    @Test
    void rejectsPlayerCountsOutsideDocumentedRange() {
        assertThrows(IllegalArgumentException.class, () -> gameEngine.createInitialState(1));
        assertThrows(IllegalArgumentException.class, () -> gameEngine.createInitialState(7));
    }
}
