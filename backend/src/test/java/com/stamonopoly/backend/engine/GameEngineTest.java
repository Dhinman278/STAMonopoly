package com.stamonopoly.backend.engine;

import com.stamonopoly.backend.domain.BoardPosition;
import com.stamonopoly.backend.domain.DiceRoll;
import com.stamonopoly.backend.domain.FinancialTransaction;
import com.stamonopoly.backend.domain.GamePiece;
import com.stamonopoly.backend.domain.GameState;
import com.stamonopoly.backend.domain.PieceInventory;
import com.stamonopoly.backend.domain.Player;
import com.stamonopoly.backend.domain.PlayerSetup;
import com.stamonopoly.backend.domain.TurnOrderGroup;
import com.stamonopoly.backend.domain.TransactionParty;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.function.IntSupplier;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameEngineTest {
    private final GameEngine gameEngine = new GameEngine();
    private static final List<GamePiece> APPROVED_PIECES = List.of(
            new GamePiece("mouse"),
            new GamePiece("keyboard"),
            new GamePiece("speaker"),
            new GamePiece("headphones"),
            new GamePiece("usb_stick"),
            new GamePiece("controller"));

    private List<PlayerSetup> setup(int count) {
        return java.util.stream.IntStream.rangeClosed(1, count)
                .mapToObj(index -> new PlayerSetup(
                        "Player " + index,
                        APPROVED_PIECES.get(index - 1)))
                .toList();
    }

    private static final class SequenceDieSource implements IntSupplier {
        private final int[] values;
        private int index;

        private SequenceDieSource(int... values) {
            this.values = values.clone();
        }

        @Override
        public int getAsInt() {
            if (index >= values.length) {
                throw new AssertionError("Unexpected extra die roll.");
            }
            return values[index++];
        }
    }

    @Test
    void createsMinimumGameWithUniquePlayersAndDocumentedStartingState() {
        GameState game = gameEngine.createInitialState(setup(2));

        assertEquals(2, game.players().size());
        assertEquals(1, game.players().get(0).id());
        assertEquals("Player 1", game.players().get(0).name());
        assertEquals(new GamePiece("mouse"), game.players().get(0).piece());
        assertEquals(1_500, game.players().get(0).balance());
        assertEquals(BoardPosition.GO, game.players().get(0).position());
        assertEquals(2, game.players().get(1).id());
        assertEquals("Player 2", game.players().get(1).name());
        assertEquals(new GamePiece("keyboard"), game.players().get(1).piece());
        assertEquals(1_500, game.players().get(1).balance());
        assertEquals(BoardPosition.GO, game.players().get(1).position());
        assertFalse(game.turnOrder().isComplete());
    }

    @Test
    void startsMaximumSupportedGame() {
        GameState game = gameEngine.createInitialState(setup(6));

        assertEquals(6, game.players().size());
        game.players().forEach(player -> {
            assertEquals(1_500, player.balance());
            assertEquals(BoardPosition.GO, player.position());
        });
    }

    @Test
    void rejectsPlayerCountsOutsideDocumentedRange() {
        List<PlayerSetup> sevenPlayers = new java.util.ArrayList<>(setup(6));
        sevenPlayers.add(new PlayerSetup("Player 7", new GamePiece("unapproved")));
        assertThrows(IllegalArgumentException.class, () -> gameEngine.createInitialState(setup(1)));
        assertThrows(IllegalArgumentException.class, () -> gameEngine.createInitialState(sevenPlayers));
    }

    @Test
    void rejectsBlankNamesAndUnavailableOrDuplicatePieces() {
        GamePiece firstPiece = new GamePiece("mouse");

        assertThrows(IllegalArgumentException.class, () -> new PlayerSetup("  ", firstPiece));
        assertThrows(IllegalArgumentException.class, () -> gameEngine.createInitialState(
                List.of(
                        new PlayerSetup("Player 1", firstPiece),
                        new PlayerSetup("Player 2", new GamePiece("unapproved")))));
        assertThrows(IllegalArgumentException.class, () -> gameEngine.createInitialState(
                List.of(
                        new PlayerSetup("Player 1", firstPiece),
                        new PlayerSetup("Player 2", firstPiece))));
    }

    @Test
    void approvedPieceInventoryContainsOnlyOwnerApprovedIdsAndNames() {
        PieceInventory inventory = PieceInventory.approved();

        assertEquals(Set.copyOf(APPROVED_PIECES), inventory.pieces());
        assertEquals("Mouse", inventory.displayName(new GamePiece("mouse")).orElseThrow());
        assertEquals("Keyboard", inventory.displayName(new GamePiece("keyboard")).orElseThrow());
        assertEquals("Speaker", inventory.displayName(new GamePiece("speaker")).orElseThrow());
        assertEquals("Headphones", inventory.displayName(new GamePiece("headphones")).orElseThrow());
        assertEquals("USB Stick", inventory.displayName(new GamePiece("usb_stick")).orElseThrow());
        assertEquals("Controller", inventory.displayName(new GamePiece("controller")).orElseThrow());
        assertTrue(inventory.displayName(new GamePiece("other")).isEmpty());
    }

    @Test
    void callerCannotIncludeDiceValuesInSetupOrRollRequest() throws NoSuchMethodException {
        assertArrayEquals(
                new Class<?>[]{String.class, GamePiece.class},
                java.util.Arrays.stream(PlayerSetup.class.getRecordComponents())
                        .map(component -> component.getType())
                        .toArray(Class<?>[]::new));
        assertArrayEquals(
                new Class<?>[]{int.class},
                GameEngine.class.getMethod("rollForTurnOrder", int.class).getParameterTypes());
        assertArrayEquals(
                new Class<?>[]{List.class},
                GameEngine.class.getMethod("createInitialState", List.class).getParameterTypes());
    }

    @Test
    void backendGeneratesValidDiceAndStoresPredictableValuesAndTotal() {
        GameEngine engine = new GameEngine(new SequenceDieSource(2, 6, 4, 3));
        GameState game = engine.createInitialState(setup(3));

        game = engine.rollForTurnOrder(1);
        DiceRoll firstRoll = game.turnOrder().rolls().get(1);
        assertEquals(new DiceRoll(2, 6), firstRoll);
        assertEquals(8, firstRoll.total());

        game = engine.rollForTurnOrder(2);
        DiceRoll secondRoll = game.turnOrder().rolls().get(2);
        assertEquals(new DiceRoll(4, 3), secondRoll);
        assertEquals(7, secondRoll.total());
    }

    @Test
    void defaultRandomSourceAlwaysGeneratesValuesFromOneThroughSix() {
        GameEngine engine = new GameEngine();

        for (int attempt = 0; attempt < 100; attempt++) {
            GameState game = engine.createInitialState(setup(2));
            game = engine.rollForTurnOrder(1);
            DiceRoll roll = game.turnOrder().rolls().get(1);
            assertTrue(roll.firstDie() >= 1 && roll.firstDie() <= 6);
            assertTrue(roll.secondDie() >= 1 && roll.secondDie() <= 6);
        }
    }

    @Test
    void doesNotFinalizeTurnOrderUntilEveryPlayerHasRolled() {
        GameEngine engine = new GameEngine(new SequenceDieSource(1, 2, 3, 4));
        GameState game = engine.createInitialState(setup(2));

        assertFalse(game.turnOrder().isComplete());
        assertThrows(IllegalStateException.class, game.turnOrder()::groups);

        game = engine.rollForTurnOrder(1);
        assertFalse(game.turnOrder().isComplete());
        assertThrows(IllegalStateException.class, game.turnOrder()::groups);

        game = engine.rollForTurnOrder(2);
        assertTrue(game.turnOrder().isComplete());
        assertEquals(List.of(7, 3),
                game.turnOrder().groups().stream().map(TurnOrderGroup::total).toList());
    }

    @Test
    void preservesTiedRollsAsAnUnresolvedGroup() {
        GameEngine engine = new GameEngine(new SequenceDieSource(2, 3, 4, 5, 6, 3));
        GameState game = engine.createInitialState(setup(3));

        game = engine.rollForTurnOrder(1);
        game = engine.rollForTurnOrder(2);
        game = engine.rollForTurnOrder(3);

        assertFalse(game.turnOrder().isResolved());
        TurnOrderGroup tieGroup = game.turnOrder().groups().get(0);
        assertTrue(tieGroup.isTied());
        assertEquals(9, tieGroup.total());
        assertEquals(Set.of(2, 3), tieGroup.rolls().keySet());
        assertEquals(new DiceRoll(4, 5), tieGroup.rolls().get(2));
        assertEquals(new DiceRoll(6, 3), tieGroup.rolls().get(3));
        assertEquals(5, game.turnOrder().groups().get(1).total());
    }

    @Test
    void rejectsInvalidRandomSourceOutputAndRepeatedRolls() {
        GameEngine invalidSourceEngine = new GameEngine(() -> 0);
        invalidSourceEngine.createInitialState(setup(2));
        assertThrows(IllegalArgumentException.class, () -> invalidSourceEngine.rollForTurnOrder(1));

        GameEngine engine = new GameEngine(new SequenceDieSource(1, 2, 3, 4));
        engine.createInitialState(setup(2));
        engine.rollForTurnOrder(1);
        assertThrows(IllegalArgumentException.class, () -> engine.rollForTurnOrder(1));
        assertThrows(IllegalArgumentException.class, () -> engine.rollForTurnOrder(3));
    }

    @Test
    void allowsDuplicateNamesBecauseRulesDoNotRequireNameUniqueness() {
        GameState game = gameEngine.createInitialState(
                List.of(
                        new PlayerSetup("Same name", new GamePiece("mouse")),
                        new PlayerSetup("Same name", new GamePiece("keyboard"))));

        assertEquals(game.players().get(0).name(), game.players().get(1).name());
        assertEquals(1, game.players().get(0).id());
        assertEquals(2, game.players().get(1).id());
    }

    @Test
    void normalMovementUpdatesPlayerPositionWithoutAwardingGoSalary() {
        GameEngine engine = new GameEngine();
        engine.createInitialState(setup(2));

        MovementResult result = engine.movePlayer(1, 8);

        assertEquals(new BoardPosition(8), result.finalPosition());
        assertFalse(result.goSalaryAwarded());
        assertFalse(result.sentToPygame());
        assertFalse(result.turnEndsImmediately());
        assertEquals(1_500, result.gameState().players().get(0).balance());
    }

    @Test
    void awardsGoSalaryWhenLandingOnOrPassingGo() {
        GameEngine engine = new GameEngine();
        engine.createInitialState(setup(2));
        engine.movePlayer(1, 12);
        engine.movePlayer(1, 12);
        engine.movePlayer(1, 12);
        engine.movePlayer(1, 2);

        MovementResult landingOnGo = engine.movePlayer(1, 2);

        assertEquals(BoardPosition.GO, landingOnGo.finalPosition());
        assertTrue(landingOnGo.goSalaryAwarded());
        assertEquals(1_700, landingOnGo.gameState().players().get(0).balance());
        assertEquals(List.of(new FinancialTransaction(
                        TransactionParty.bank(),
                        TransactionParty.player(1),
                        200,
                        FinancialTransaction.Reason.GO_SALARY)),
                landingOnGo.transactions());
        MovementResult moveAfterGo = engine.movePlayer(1, 2);
        assertFalse(moveAfterGo.goSalaryAwarded());
        assertEquals(1_700, moveAfterGo.gameState().players().get(0).balance());

        engine.movePlayer(2, 12);
        engine.movePlayer(2, 12);
        engine.movePlayer(2, 12);
        engine.movePlayer(2, 3);
        MovementResult passingGo = engine.movePlayer(2, 2);

        assertEquals(new BoardPosition(1), passingGo.finalPosition());
        assertTrue(passingGo.goSalaryAwarded());
        assertEquals(1_700, passingGo.gameState().players().get(1).balance());
        assertEquals(List.of(new FinancialTransaction(
                        TransactionParty.bank(),
                        TransactionParty.player(2),
                        200,
                        FinancialTransaction.Reason.GO_SALARY)),
                passingGo.transactions());
    }

    @Test
    void sendsPlayerToPygameWithoutGoSalaryAndEndsTurn() {
        GameEngine engine = new GameEngine();
        engine.createInitialState(setup(2));
        engine.movePlayer(1, 12);
        engine.movePlayer(1, 6);

        MovementResult result = engine.movePlayer(1, 12);

        assertEquals(new BoardPosition(30), result.landedPosition());
        assertEquals(new BoardPosition(10), result.finalPosition());
        assertFalse(result.goSalaryAwarded());
        assertTrue(result.sentToPygame());
        assertTrue(result.turnEndsImmediately());
        assertEquals(1_500, result.gameState().players().get(0).balance());
        assertTrue(result.gameState().players().get(0).inPygame());
        assertThrows(IllegalStateException.class, () -> engine.movePlayer(1, 2));
    }

    @Test
    void normalLandingOnPygameIsJustVisiting() {
        GameEngine engine = new GameEngine();
        engine.createInitialState(setup(2));
        engine.movePlayer(2, 8);

        MovementResult result = engine.movePlayer(2, 2);

        assertEquals(new BoardPosition(10), result.finalPosition());
        assertFalse(result.gameState().players().get(1).inPygame());
        assertFalse(result.sentToPygame());
        assertFalse(result.turnEndsImmediately());
    }

    @Test
    void rejectsInvalidMovementAndUnknownPlayersWithoutChangingState() {
        GameEngine engine = new GameEngine();
        assertThrows(IllegalStateException.class, () -> engine.movePlayer(1, 2));
        engine.createInitialState(setup(2));

        assertThrows(IllegalArgumentException.class, () -> engine.movePlayer(99, 2));
        assertThrows(IllegalArgumentException.class, () -> engine.movePlayer(1, 1));
        assertThrows(IllegalArgumentException.class, () -> engine.movePlayer(1, 13));
        MovementResult afterInvalidMoves = engine.movePlayer(1, 2);
        assertEquals(new BoardPosition(2), afterInvalidMoves.finalPosition());
        assertEquals(1_500, afterInvalidMoves.gameState().players().get(0).balance());
        assertThrows(IllegalArgumentException.class, () -> new Player(
                1,
                "Player",
                new GamePiece("mouse"),
                1_500,
                BoardPosition.GO,
                true));
    }

    @Test
    void directMovementIsRejectedOnceTurnOrderRollsBeginWithoutChangingState() {
        GameEngine engine = new GameEngine(new SequenceDieSource(6, 6, 1, 1));
        engine.createInitialState(setup(2));
        engine.rollForTurnOrder(1);
        GameState before = engine.rollForTurnOrder(2);

        assertThrows(IllegalStateException.class, () -> engine.movePlayer(2, 2));
        assertEquals(before, engine.currentState());
    }
}
