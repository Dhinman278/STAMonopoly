package com.stamonopoly.backend.api;

import com.stamonopoly.backend.domain.GamePiece;
import com.stamonopoly.backend.domain.GameState;
import com.stamonopoly.backend.domain.PlayerSetup;
import com.stamonopoly.backend.engine.GameActionException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GameSessionServiceTest {
    private static List<PlayerSetup> setup() {
        return List.of(
                new PlayerSetup("Ada", new GamePiece("mouse")),
                new PlayerSetup("Linus", new GamePiece("keyboard")));
    }

    @Test
    void createsAndReadsOneInMemorySessionAndRejectsReplacingIt() {
        GameSessionService service = new GameSessionService();

        GameState created = service.createGame(setup());

        assertEquals(created, service.currentState());
        assertThrows(
                GameSessionService.SessionConflictException.class,
                () -> service.createGame(setup()));
    }

    @Test
    void rejectedSetupDoesNotReserveTheOnlySession() {
        GameSessionService service = new GameSessionService();

        assertThrows(IllegalArgumentException.class, () -> service.createGame(List.of()));
        assertEquals(2, service.createGame(setup()).players().size());
    }

    @Test
    void gameplayRollBeforeResolvedOrderHasSpecificBlocker() {
        GameSessionService service = new GameSessionService(() -> 2);
        service.createGame(setup());

        GameActionException failure = assertThrows(GameActionException.class, () -> service.rollForTurn(1));

        assertEquals("TURN_ORDER_UNRESOLVED", failure.code());
    }

    @Test
    void retainsTiedTurnOrderAsAnExplicitBlocker() {
        GameSessionService service = new GameSessionService(() -> 2);
        service.createGame(setup());
        service.rollForTurnOrder(1);
        GameState state = service.rollForTurnOrder(2);

        assertEquals(false, state.turnOrder().isResolved());
        GameActionException tie = assertThrows(GameActionException.class, () -> service.rollForTurn(1));
        assertEquals("TURN_ORDER_UNRESOLVED", tie.code());
    }
}
