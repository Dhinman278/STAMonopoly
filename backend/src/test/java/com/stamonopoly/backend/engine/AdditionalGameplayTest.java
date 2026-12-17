package com.stamonopoly.backend.engine;

import com.stamonopoly.backend.domain.GamePiece;
import com.stamonopoly.backend.domain.GameState;
import com.stamonopoly.backend.domain.PlayerSetup;
import com.stamonopoly.backend.domain.TurnOrderGroup;
import com.stamonopoly.backend.engine.GameActionException;
import com.stamonopoly.backend.engine.TurnActionResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdditionalGameplayTest {
    private static final List<PlayerSetup> SETUP = List.of(
            new PlayerSetup("Ada", new GamePiece("mouse")),
            new PlayerSetup("Linus", new GamePiece("keyboard")));

    private GameEngine startedEngine(int[] values) {
        AtomicInteger index = new AtomicInteger();
        IntSupplier dieSource = () -> {
            int current = index.getAndIncrement();
            if (current >= values.length) {
                throw new AssertionError("Unexpected random die request.");
            }
            return values[current];
        };
        GameEngine engine = new GameEngine(dieSource);
        engine.createInitialState(SETUP);
        return engine;
    }

    private GameEngine startedEngineWithBalance(int[] values, int startingBalance) {
        AtomicInteger index = new AtomicInteger();
        IntSupplier dieSource = () -> {
            int current = index.getAndIncrement();
            if (current >= values.length) {
                throw new AssertionError("Unexpected random die request.");
            }
            return values[current];
        };
        GameEngine engine = new GameEngine(dieSource, startingBalance);
        engine.createInitialState(SETUP);
        return engine;
    }

    private void resolveTurnOrder(GameEngine engine, int[] orderValues) {
        for (int i = 0; i < orderValues.length; i += 2) {
            engine.rollForTurnOrder(i / 2 + 1);
        }
    }

    @Test
    void reRollTiedTurnOrderBreaksTie() {
        // Player 1 rolls (6,6)=12, Player 2 rolls (6,6)=12 â†’ tied
        // Re-roll: Player 1 gets (4,5)=9, Player 2 gets (3,2)=5 â†’ resolved
        GameEngine engine = startedEngine(new int[]{6, 6, 6, 6, 4, 5, 3, 2});

        engine.rollForTurnOrder(1);
        engine.rollForTurnOrder(2);
        assertFalse(engine.currentState().turnOrder().isResolved());
        assertTrue(engine.currentState().turnOrder().groups().stream()
                .anyMatch(TurnOrderGroup::isTied));

        GameState afterReRoll = engine.reRollTiedTurnOrder();
        assertTrue(afterReRoll.turnOrder().isResolved());
    }

    @Test
    void reRollTiedTurnOrderWhenNotTiedThrows() {
        GameEngine engine = startedEngine(new int[]{6, 6, 3, 4});
        engine.rollForTurnOrder(1); // (6,6)=12
        engine.rollForTurnOrder(2); // (3,4)=7

        assertTrue(engine.currentState().turnOrder().isResolved());
        assertThrows(IllegalStateException.class, engine::reRollTiedTurnOrder);
    }

    @Test
    void synTaxFlatPayment() {
        GameEngine engine = startedEngine(new int[]{6, 6, 1, 1, 2, 2});
        resolveTurnOrder(engine, new int[]{6, 6, 1, 1});

        // P1 rolls (2,2)=4 â†’ pos 4 (SYN-TAX)
        TurnActionResult roll = engine.rollForTurn(1);
        assertEquals("PENDING_LANDING", roll.outcome());

        // Pay $200 flat
        TurnActionResult tax = engine.paySynTax(1, true);
        assertEquals("SYN_TAX_PAID", tax.outcome());
        assertEquals(1300, tax.gameState().players().get(0).balance()); // 1500 - 200
        assertEquals(200, tax.gameState().bankBalance());
        assertNull(tax.gameState().progress().pendingLanding());
    }

    @Test
    void synTaxTenPercentPayment() {
        GameEngine engine = startedEngine(new int[]{6, 6, 1, 1, 2, 2});
        resolveTurnOrder(engine, new int[]{6, 6, 1, 1});

        engine.rollForTurn(1);
        // 10% of $1500 = $150
        TurnActionResult tax = engine.paySynTax(1, false);
        assertEquals("SYN_TAX_PAID", tax.outcome());
        assertEquals(1350, tax.gameState().players().get(0).balance()); // 1500 - 150
        assertEquals(150, tax.gameState().bankBalance());
    }

    @Test
    void synTaxWithInsufficientFunds() {
        GameEngine engine = startedEngineWithBalance(new int[]{6, 6, 1, 1, 2, 2}, 100);
        resolveTurnOrder(engine, new int[]{6, 6, 1, 1});

        engine.rollForTurn(1);
        // Flat $200 with only $100 â†’ should fail
        assertThrows(GameActionException.class, () -> engine.paySynTax(1, true));
    }

    private void moveTo(GameEngine engine, int playerId, int target) {
        int position = engine.currentState().players().get(playerId - 1).position().index();
        while (position != target) {
            int distance = Math.min(12, target - position);
            if (distance < 2) {
                distance = target - position > 0 ? 12 : target - position;
            }
            engine.movePlayer(playerId, distance);
            position = engine.currentState().players().get(playerId - 1).position().index();
        }
    }

    @Test
    void franklinTaxCreatesPendingWhenUnaffordable() {
        GameEngine engine = startedEngineWithBalance(new int[]{6, 6, 1, 1, 4, 5}, 50);
        moveTo(engine, 1, 29);
        resolveTurnOrder(engine, new int[]{6, 6, 1, 1});

        TurnActionResult roll = engine.rollForTurn(1); // 29 + 9 = 38 (east-08)
        assertEquals("PENDING_LANDING", roll.outcome());
        assertNotNull(roll.gameState().progress().pendingLanding());
        assertEquals("east-08", roll.gameState().progress().pendingLanding().space().id());
        assertThrows(GameActionException.class, () -> engine.payFranklinTax(1));
    }

    @Test
    void franklinTaxCanBePaidWhenAffordable() {
        GameEngine engine = startedEngineWithBalance(new int[]{6, 6, 1, 1, 4, 5}, 1500);
        moveTo(engine, 1, 29);
        resolveTurnOrder(engine, new int[]{6, 6, 1, 1});

        TurnActionResult roll = engine.rollForTurn(1);
        assertEquals("SPACE_RESOLVED", roll.outcome());
        assertNull(roll.gameState().progress().pendingLanding());
        assertEquals(1425, roll.gameState().players().get(0).balance());
        assertEquals(75, roll.gameState().bankBalance());
    }
@Test
    void buyComputerWithDoublesKeepsTurn() {
        // Build the complete PURPLE_1 group (south-01, south-03) from position 39,
        // then build a computer with a doubles roll keeping the turn active.
        GameEngine engine = startedEngineWithBalance(
                new int[]{6, 6, 1, 1, 1, 1, 1, 1}, 1500);
        moveTo(engine, 1, 39);
        resolveTurnOrder(engine, new int[]{6, 6, 1, 1});

        engine.rollForTurn(1); // 1+1 from 39 -> south-01 (doubles)
        engine.purchaseProperty(1);
        engine.rollForTurn(1); // 1+1 from south-01 -> south-03 (doubles)
        engine.purchaseProperty(1);

        TurnActionResult computer = engine.buyComputer(1, "south-01");
        assertEquals("COMPUTER_PURCHASED", computer.outcome());
        assertEquals(1, computer.gameState().propertyRegistry().computerCount("south-01"));
        assertEquals(0, computer.gameState().propertyRegistry().computerCount("south-03"));
        assertFalse(computer.turnEnded());
    }

    @Test
    void purchasePropertyByNonExistentPlayerThrows() {
        GameEngine engine = startedEngine(new int[]{6, 6, 1, 1});
        resolveTurnOrder(engine, new int[]{6, 6, 1, 1});

        assertThrows(IllegalArgumentException.class, () -> engine.purchaseProperty(999));
    }

    @Test
    void getWinnerReturnsNullWhenGameNotOver() {
        GameEngine engine = startedEngine(new int[]{6, 6, 1, 1});
        assertNull(engine.getWinner());
        assertFalse(engine.isGameOver());
    }
}
