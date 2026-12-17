package com.stamonopoly.backend.api;

import com.stamonopoly.backend.domain.CardDeck;
import com.stamonopoly.backend.domain.GameState;
import com.stamonopoly.backend.domain.GamePiece;
import com.stamonopoly.backend.domain.PlayerSetup;
import com.stamonopoly.backend.engine.TurnActionResult;
import com.stamonopoly.backend.engine.GameEngine;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntSupplier;

/**
 * Owns the application's single, process-local game session.
 */
@Service
public final class GameSessionService {
    private final IntSupplier dieValueSource;
    private GameEngine engine;

    public GameSessionService() {
        this(() -> ThreadLocalRandom.current().nextInt(1, 7));
    }

    GameSessionService(IntSupplier dieValueSource) {
        this.dieValueSource = Objects.requireNonNull(dieValueSource, "dieValueSource must not be null");
    }

    public synchronized GameState createGame(List<PlayerSetup> players) {
        if (engine != null) {
            throw new SessionConflictException("A game session already exists.");
        }
        GameEngine newEngine = new GameEngine(dieValueSource);
        GameState state = newEngine.createInitialState(players);
        engine = newEngine;
        return state;
    }

    public synchronized GameState currentState() {
        return requireEngine().currentState();
    }

    public synchronized void reset() {
        engine = null;
    }

    public synchronized GameState rollForTurnOrder(int playerId) {
        return requireEngine().rollForTurnOrder(playerId);
    }

    public synchronized GameState reRollTiedTurnOrder() {
        return requireEngine().reRollTiedTurnOrder();
    }

    public synchronized TurnActionResult rollForTurn(int playerId) {
        return requireEngine().rollForTurn(playerId);
    }

    public synchronized TurnActionResult payPygameBail(int playerId) {
        return requireEngine().payPygameBail(playerId);
    }

    public synchronized TurnActionResult remainInPygame(int playerId) {
        return requireEngine().remainInPygame(playerId);
    }

    public synchronized TurnActionResult useGetOutOfPygameFree(int playerId) {
        return requireEngine().useGetOutOfPygameFree(playerId);
    }

    public synchronized TurnActionResult purchaseProperty(int playerId) {
        return requireEngine().purchaseProperty(playerId);
    }

    public synchronized TurnActionResult declinePropertyPurchase(int playerId) {
        return requireEngine().declinePropertyPurchase(playerId);
    }

    public synchronized TurnActionResult buyComputer(int playerId, String spaceId) {
        return requireEngine().buyComputer(playerId, spaceId);
    }

    public synchronized TurnActionResult buyServer(int playerId, String spaceId) {
        return requireEngine().buyServer(playerId, spaceId);
    }

    public synchronized TurnActionResult sellComputer(int playerId, String spaceId) {
        return requireEngine().sellComputer(playerId, spaceId);
    }

    public synchronized TurnActionResult sellServer(int playerId, String spaceId) {
        return requireEngine().sellServer(playerId, spaceId);
    }

    public synchronized TurnActionResult mortgageProperty(int playerId, String spaceId) {
        return requireEngine().mortgageProperty(playerId, spaceId);
    }

    public synchronized TurnActionResult unmortgageProperty(int playerId, String spaceId) {
        return requireEngine().unmortgageProperty(playerId, spaceId);
    }

    public synchronized TurnActionResult placeAuctionBid(int playerId, String spaceId, int amount) {
        return requireEngine().placeAuctionBid(playerId, spaceId, amount);
    }

    public synchronized TurnActionResult dropAuctionBid(int playerId, String spaceId) {
        return requireEngine().dropAuctionBid(playerId, spaceId);
    }

    public synchronized TurnActionResult offerTrade(
            int proposerId,
            int receiverId,
            List<String> propertySpaceIds,
            int moneyProposerPays,
            int moneyReceiverPays,
            String proposerCardDeck,
            String receiverCardDeck) {
        return requireEngine().offerTrade(
                proposerId,
                receiverId,
                propertySpaceIds,
                moneyProposerPays,
                moneyReceiverPays,
                proposerCardDeck,
                receiverCardDeck);
    }

    public synchronized TurnActionResult acceptTrade(String tradeId, int playerId) {
        return requireEngine().acceptTrade(tradeId, playerId);
    }

    public synchronized TurnActionResult rejectTrade(String tradeId, int playerId) {
        return requireEngine().rejectTrade(tradeId, playerId);
    }

    public synchronized TurnActionResult cancelTrade(String tradeId, int playerId) {
        return requireEngine().cancelTrade(tradeId, playerId);
    }

    public synchronized TurnActionResult payFranklinTax(int playerId) {
        return requireEngine().payFranklinTax(playerId);
    }

    public synchronized TurnActionResult paySynTax(int playerId, boolean payFlat) {
        return requireEngine().paySynTax(playerId, payFlat);
    }

    public synchronized TurnActionResult drawChanceCard(int playerId) {
        return requireEngine().drawChanceCard(playerId);
    }

    public synchronized TurnActionResult drawCommunityChestCard(int playerId) {
        return requireEngine().drawCommunityChestCard(playerId);
    }

    public synchronized TurnActionResult eliminatePlayer(int playerId, Integer creditorId) {
        return requireEngine().eliminatePlayer(playerId, creditorId);
    }

    public synchronized boolean isGameOver() {
        return requireEngine().isGameOver();
    }

    public synchronized Integer getWinner() {
        return requireEngine().getWinner();
    }

    private GameEngine requireEngine() {
        if (engine == null) {
            throw new SessionNotFoundException("No game session has been created.");
        }
        return engine;
    }

    public static final class SessionNotFoundException extends RuntimeException {
        public SessionNotFoundException(String message) {
            super(message);
        }
    }

    public static final class SessionConflictException extends RuntimeException {
        public SessionConflictException(String message) {
            super(message);
        }
    }

}
