package com.stamonopoly.backend.engine;

import com.stamonopoly.backend.domain.GamePiece;
import com.stamonopoly.backend.domain.FinancialTransaction;
import com.stamonopoly.backend.domain.GameState;
import com.stamonopoly.backend.domain.Player;
import com.stamonopoly.backend.domain.PlayerSetup;
import com.stamonopoly.backend.domain.TransactionParty;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TurnProgressionTest {
    private static final List<PlayerSetup> SETUP = List.of(
            new PlayerSetup("Ada", new GamePiece("mouse")),
            new PlayerSetup("Linus", new GamePiece("keyboard")));

    private GameEngine startedEngine(int[] values, int[] firstPlayerMovements, int[] secondPlayerMovements) {
        AtomicInteger index = new AtomicInteger();
        GameEngine engine = new GameEngine(() -> {
            int current = index.getAndIncrement();
            if (current >= values.length) {
                throw new AssertionError("Unexpected random die request.");
            }
            return values[current];
        });
        engine.createInitialState(SETUP);
        applySetupMovement(engine, 1, firstPlayerMovements);
        applySetupMovement(engine, 2, secondPlayerMovements);
        engine.rollForTurnOrder(1); // 12
        engine.rollForTurnOrder(2); // 2, so player 1 begins
        return engine;
    }

    private void applySetupMovement(GameEngine engine, int playerId, int[] movements) {
        for (int movement : movements) {
            engine.movePlayer(playerId, movement);
        }
    }

    private int[] moves(int... distances) {
        return distances;
    }

    private Player player(GameState state, int id) {
        return state.players().stream().filter(player -> player.id() == id).findFirst().orElseThrow();
    }

    @Test
    void normalRollOnJustVisitingAndFreeParkingEndsTurnWithoutPayment() {
        GameEngine justVisiting = startedEngine(new int[]{6, 6, 1, 1, 4, 6}, moves(), moves());
        TurnActionResult visiting = justVisiting.rollForTurn(1);
        assertEquals(10, player(visiting.gameState(), 1).position().index());
        assertEquals(1_500, player(visiting.gameState(), 1).balance());
        assertEquals(2, visiting.gameState().progress().activePlayerId());
        assertTrue(visiting.turnEnded());

        GameEngine freeParking = startedEngine(new int[]{6, 6, 1, 1, 4, 6}, moves(10), moves());
        TurnActionResult parking = freeParking.rollForTurn(1);
        assertEquals(20, player(parking.gameState(), 1).position().index());
        assertEquals(1_500, player(parking.gameState(), 1).balance());
        assertEquals(2, parking.gameState().progress().activePlayerId());
        assertTrue(parking.turnEnded());
    }

    @Test
    void landingOnGoAwardsSalaryAndAStandardDoubleKeepsTheTurnActive() {
        GameEngine engine = startedEngine(
                new int[]{6, 6, 1, 1, 1, 1}, moves(12, 12, 12, 2), moves());

        TurnActionResult result = engine.rollForTurn(1);

        assertEquals(0, player(result.gameState(), 1).position().index());
        assertEquals(1_700, player(result.gameState(), 1).balance());
        assertTrue(result.goSalaryAwarded());
        assertEquals(List.of(new FinancialTransaction(
                        TransactionParty.bank(),
                        TransactionParty.player(1),
                        200,
                        FinancialTransaction.Reason.GO_SALARY)),
                result.transactions());
        assertTrue(result.extraRollAvailable());
        assertFalse(result.turnEnded());
        assertEquals(1, result.gameState().progress().activePlayerId());
        assertEquals(1, result.gameState().progress().consecutiveDoubles());
    }

    @Test
    void thirdConsecutiveDoubleSendsPlayerToPygameWithoutMovingOrCollectingSalary() {
        GameEngine engine = startedEngine(
                new int[]{6, 6, 1, 1, 1, 1, 5, 5, 2, 2}, moves(8), moves());

        TurnActionResult first = engine.rollForTurn(1);
        assertEquals(10, player(first.gameState(), 1).position().index());
        assertTrue(first.extraRollAvailable());
        TurnActionResult second = engine.rollForTurn(1);
        assertEquals(20, player(second.gameState(), 1).position().index());
        assertEquals(2, second.gameState().progress().consecutiveDoubles());
        TurnActionResult third = engine.rollForTurn(1);

        assertEquals("THREE_DOUBLES_TO_PYGAME", third.outcome());
        assertEquals(10, player(third.gameState(), 1).position().index());
        assertTrue(player(third.gameState(), 1).inPygame());
        assertEquals(1_500, player(third.gameState(), 1).balance());
        assertEquals(2, third.gameState().progress().activePlayerId());
        assertTrue(third.turnEnded());
    }

    @Test
    void landingOnGoToPygameImmediatelyEndsTurnWithoutSalary() {
        GameEngine engine = startedEngine(
                new int[]{6, 6, 1, 1, 1, 1}, moves(12, 12, 4), moves(12, 12));

        TurnActionResult result = engine.rollForTurn(1);

        assertEquals("SENT_TO_PYGAME", result.outcome());
        assertTrue(player(result.gameState(), 1).inPygame());
        assertEquals(10, player(result.gameState(), 1).position().index());
        assertEquals(1_500, player(result.gameState(), 1).balance());
        assertFalse(result.goSalaryAwarded());
        assertTrue(result.turnEnded());
        assertEquals(2, result.gameState().progress().activePlayerId());
    }

    @Test
    void unresolvedSpaceRecordsBlockerAndPreventsFurtherRolls() {
        GameEngine engine = startedEngine(new int[]{6, 6, 1, 1, 1, 2}, moves(), moves());

        TurnActionResult result = engine.rollForTurn(1);

        assertEquals("PENDING_LANDING", result.outcome());
        assertEquals(3, player(result.gameState(), 1).position().index());
        assertNotNull(result.gameState().progress().pendingLanding());
        assertEquals("PROPERTY", result.gameState().progress().pendingLanding().space().type().name());
        GameState beforeInvalidAction = engine.currentState();
        GameActionException blocked = assertThrows(GameActionException.class, () -> engine.rollForTurn(1));
        assertEquals("PENDING_LANDING", blocked.code());
        assertEquals(beforeInvalidAction, engine.currentState());
    }

    @Test
    void passingGoPaysSalaryEvenWhenLandingResolutionIsBlocked() {
        GameEngine engine = startedEngine(
                new int[]{6, 6, 1, 1, 1, 2}, moves(12, 12, 12, 2), moves());

        TurnActionResult result = engine.rollForTurn(1);

        assertTrue(result.goSalaryAwarded());
        assertEquals(1_700, player(result.gameState(), 1).balance());
        assertEquals(1, player(result.gameState(), 1).position().index());
        assertNotNull(result.gameState().progress().pendingLanding());
    }

    @Test
    void pygameDoublesReleaseAndMoveButDoNotGrantAnotherRoll() {
        GameEngine engine = startedEngine(
                new int[]{6, 6, 1, 1, 5, 5}, moves(12, 12, 6), moves(12));

        TurnActionResult result = engine.rollForTurn(1);

        assertEquals("SPACE_RESOLVED", result.outcome());
        assertEquals(20, player(result.gameState(), 1).position().index());
        assertFalse(player(result.gameState(), 1).inPygame());
        assertEquals(1_500, player(result.gameState(), 1).balance());
        assertFalse(result.extraRollAvailable());
        assertTrue(result.turnEnded());
        assertEquals(2, result.gameState().progress().activePlayerId());
        assertEquals(0, result.gameState().progress().pygameTurnsFor(1));
    }

    @Test
    void pygameFailureCountsTurnsAndThirdFailurePaysBailThenMoves() {
        GameEngine engine = startedEngine(
                new int[]{6, 6, 1, 1, 1, 2, 1, 2, 2, 3, 2, 3, 1, 2},
                moves(12, 12, 6),
                moves());

        engine.rollForTurn(1);
        assertEquals(1, engine.currentState().progress().pygameTurnsFor(1));
        assertNotNull(engine.currentState().progress().pendingPygameBail());
        assertFalse(engine.currentState().progress().pendingPygameBail().mandatory());
        assertEquals("PYGAME_REMAINED", engine.remainInPygame(1).outcome());
        assertNull(engine.currentState().progress().pendingPygameBail());
        assertEquals(2, engine.currentState().progress().activePlayerId());
        engine.rollForTurn(2);
        engine.declinePropertyPurchase(2);
        resolveIntermediateAuction(engine);
        engine.rollForTurn(1);
        assertEquals(2, engine.currentState().progress().pygameTurnsFor(1));
        assertNotNull(engine.currentState().progress().pendingPygameBail());
        assertFalse(engine.currentState().progress().pendingPygameBail().mandatory());
        assertEquals("PYGAME_REMAINED", engine.remainInPygame(1).outcome());
        engine.rollForTurn(2);
        engine.declinePropertyPurchase(2);
        resolveIntermediateAuction(engine);
        TurnActionResult thirdAttempt = engine.rollForTurn(1);

        assertEquals("PENDING_LANDING", thirdAttempt.outcome());
        assertFalse(player(thirdAttempt.gameState(), 1).inPygame());
        // P1 paid $1 for each of two auto-resolved auctions, then $50 bail: 1500 - 1 - 1 - 50 = 1448
        assertEquals(1_448, player(thirdAttempt.gameState(), 1).balance());
        assertEquals(List.of(new FinancialTransaction(
                        TransactionParty.player(1),
                        TransactionParty.bank(),
                        50,
                        FinancialTransaction.Reason.PYGAME_BAIL)),
                thirdAttempt.transactions());
        assertEquals(13, player(thirdAttempt.gameState(), 1).position().index());
        assertEquals(0, thirdAttempt.gameState().progress().pygameTurnsFor(1));
        assertNotNull(thirdAttempt.gameState().progress().pendingLanding());
    }

    @Test
    void bailBeforeRollingChargesFixedAmountAndRequiresActivePygamePlayer() {
        GameEngine engine = startedEngine(new int[]{6, 6, 1, 1}, moves(12, 12, 6), moves());

        TurnActionResult result = engine.payPygameBail(1);

        assertEquals("BAIL_PAID_RELEASED", result.outcome());
        assertEquals(1_450, player(result.gameState(), 1).balance());
        assertEquals(List.of(new FinancialTransaction(
                        TransactionParty.player(1),
                        TransactionParty.bank(),
                        50,
                        FinancialTransaction.Reason.PYGAME_BAIL)),
                result.transactions());
        assertFalse(player(result.gameState(), 1).inPygame());
        assertFalse(result.turnEnded());
        assertNull(result.roll());
        assertThrows(GameActionException.class, () -> engine.payPygameBail(2));
    }

    private void resolveIntermediateAuction(GameEngine engine) {
        String spaceId = engine.currentState().progress().pendingAuction().spaceId();
        // P2 bids $1; P1 is the only remaining unacted bidder and a bid exists,
        // so the auction auto-resolves in P1's favor at the current bid ($1).
        engine.placeAuctionBid(2, spaceId, 1);
    }

    @Test
    void insufficientThirdAttemptBailBankruptsWhenNoRaiseableAssets() {
        int[] values = {6, 6, 1, 1, 1, 2, 1, 2, 2, 3, 2, 3, 1, 2};
        AtomicInteger index = new AtomicInteger();
        GameEngine engine = new GameEngine(() -> values[index.getAndIncrement()], 2);
        engine.createInitialState(SETUP);
        engine.movePlayer(1, 12);
        engine.movePlayer(1, 12);
        engine.movePlayer(1, 6);
        engine.movePlayer(2, 12);
        engine.movePlayer(2, 12);
        engine.rollForTurnOrder(1);
        engine.rollForTurnOrder(2);
        assertEquals(2, player(engine.currentState(), 1).balance());

        engine.rollForTurn(1);
        engine.remainInPygame(1);
        engine.rollForTurn(2);
        engine.placeAuctionBid(1, engine.currentState().progress().pendingAuction().spaceId(), 1);
        engine.rollForTurn(1);
        engine.remainInPygame(1);
        engine.rollForTurn(2);
        engine.placeAuctionBid(1, engine.currentState().progress().pendingAuction().spaceId(), 1);
        TurnActionResult thirdAttempt = engine.rollForTurn(1);

        assertEquals("BANKRUPTCY", thirdAttempt.outcome());
        assertTrue(thirdAttempt.gameState().eliminatedPlayerIds().contains(1));
        assertEquals(0, player(thirdAttempt.gameState(), 1).balance());
        assertEquals(2, thirdAttempt.gameState().progress().activePlayerId());
        assertTrue(thirdAttempt.turnEnded());
    }

}
