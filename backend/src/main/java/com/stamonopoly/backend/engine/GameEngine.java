package com.stamonopoly.backend.engine;

import com.stamonopoly.backend.domain.Board;
import com.stamonopoly.backend.domain.BoardMovement;
import com.stamonopoly.backend.domain.BoardPosition;
import com.stamonopoly.backend.domain.BoardSpace;
import com.stamonopoly.backend.domain.BoardSpaceType;
import com.stamonopoly.backend.domain.Card;
import com.stamonopoly.backend.domain.CardDeck;
import com.stamonopoly.backend.domain.CardEffect;
import com.stamonopoly.backend.domain.ColorGroup;
import com.stamonopoly.backend.domain.DiceRoll;
import com.stamonopoly.backend.domain.FinancialTransaction;
import com.stamonopoly.backend.domain.GamePiece;
import com.stamonopoly.backend.domain.GameProgress;
import com.stamonopoly.backend.domain.GameState;
import com.stamonopoly.backend.domain.HeldGoOutOfPygameCard;
import com.stamonopoly.backend.domain.PendingAuction;
import com.stamonopoly.backend.domain.PendingLanding;
import com.stamonopoly.backend.domain.PendingPygameBail;
import com.stamonopoly.backend.domain.PendingTrade;
import com.stamonopoly.backend.domain.PieceInventory;
import com.stamonopoly.backend.domain.Player;
import com.stamonopoly.backend.domain.PlayerSetup;
import com.stamonopoly.backend.domain.PropertyData;
import com.stamonopoly.backend.domain.PropertyRegistry;
import com.stamonopoly.backend.domain.PropertyState;
import com.stamonopoly.backend.domain.TurnOrder;
import com.stamonopoly.backend.domain.TurnOrderGroup;
import com.stamonopoly.backend.domain.TransactionParty;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntSupplier;

public final class GameEngine {
    private static final int MIN_PLAYERS = 2;
    private static final int MAX_PLAYERS = 6;
    private static final int STARTING_BALANCE = 1_500;
    private static final int GO_SALARY = 200;
    private static final int PYGAME_BAIL = 50;
    private static final int DIE_MINIMUM = 1;
    private static final int DIE_MAXIMUM_EXCLUSIVE = 7;

    private final IntSupplier dieValueSource;
    private final int startingBalance;
    private final Board board = Board.standard();
    private GameState currentGame;

    public GameEngine() {
        this(() -> ThreadLocalRandom.current().nextInt(DIE_MINIMUM, DIE_MAXIMUM_EXCLUSIVE));
    }

    public GameEngine(IntSupplier dieValueSource) {
        this(dieValueSource, STARTING_BALANCE);
    }

    /**
     * Package-private balance seam keeps low-cash bail cases testable without
     * exposing non-Rulebook starting balances through the public API.
     */
    GameEngine(IntSupplier dieValueSource, int startingBalance) {
        this.dieValueSource = Objects.requireNonNull(dieValueSource, "dieValueSource must not be null");
        if (startingBalance < 0) {
            throw new IllegalArgumentException("Starting balance must not be negative.");
        }
        this.startingBalance = startingBalance;
    }

    public GameState createInitialState(List<PlayerSetup> setup) {
        if (setup == null || setup.size() < MIN_PLAYERS || setup.size() > MAX_PLAYERS) {
            throw new IllegalArgumentException(
                    "Player count must be between " + MIN_PLAYERS + " and " + MAX_PLAYERS + ".");
        }
        PieceInventory inventory = PieceInventory.approved();
        if (inventory.pieces().size() < setup.size()) {
            throw new IllegalArgumentException("Piece inventory does not contain enough unique pieces.");
        }

        List<Player> players = new ArrayList<>(setup.size());
        Set<GamePiece> selectedPieces = new HashSet<>();
        Set<Integer> playerIds = new HashSet<>();
        for (int index = 0; index < setup.size(); index++) {
            PlayerSetup playerSetup = setup.get(index);
            if (playerSetup == null) {
                throw new IllegalArgumentException("Player setup must not be null.");
            }
            GamePiece piece = playerSetup.piece();
            if (!inventory.contains(piece)) {
                throw new IllegalArgumentException("Selected game piece is not in the configured inventory.");
            }
            if (!selectedPieces.add(piece)) {
                throw new IllegalArgumentException("Each player must select a unique game piece.");
            }

            int playerId = index + 1;
            players.add(new Player(
                    playerId,
                    playerSetup.name(),
                    piece,
                    startingBalance,
                    BoardPosition.GO));
            playerIds.add(playerId);
        }

        currentGame = new GameState(players, new TurnOrder(playerIds, Map.of()));
        return currentGame;
    }

    public GameState currentState() {
        if (currentGame == null) {
            throw new IllegalStateException("Create a game before requesting its state.");
        }
        return currentGame;
    }

    public GameState rollForTurnOrder(int playerId) {
        if (currentGame == null) {
            throw new IllegalStateException("Create a game before rolling for turn order.");
        }
        if (!currentGame.turnOrder().playerIds().contains(playerId)) {
            throw new IllegalArgumentException("Player is not part of this game's turn order.");
        }
        if (currentGame.turnOrder().rolls().containsKey(playerId)) {
            throw new IllegalArgumentException("Player has already rolled for turn order.");
        }

        DiceRoll roll = new DiceRoll(dieValueSource.getAsInt(), dieValueSource.getAsInt());
        Map<Integer, DiceRoll> rolls = new HashMap<>(currentGame.turnOrder().rolls());
        rolls.put(playerId, roll);
        currentGame = new GameState(
                currentGame.players(),
                new TurnOrder(currentGame.turnOrder().playerIds(), rolls));
        return currentGame;
    }

    /**
     * Re-rolls for all players in tied turn-order groups. Tied players roll again
     * until the order is fully resolved.
     */
    public GameState reRollTiedTurnOrder() {
        requireCurrentGame();
        TurnOrder turnOrder = currentGame.turnOrder();
        if (!turnOrder.isComplete()) {
            throw new IllegalStateException("Cannot re-roll until every player has rolled.");
        }
        if (turnOrder.isResolved()) {
            throw new IllegalStateException("Turn order is already resolved; no ties to break.");
        }

        Map<Integer, DiceRoll> rolls = new HashMap<>(turnOrder.rolls());
        List<TurnOrderGroup> groups = turnOrder.groups();
        for (TurnOrderGroup group : groups) {
            if (group.isTied()) {
                for (Integer playerId : group.rolls().keySet()) {
                    DiceRoll roll = new DiceRoll(dieValueSource.getAsInt(), dieValueSource.getAsInt());
                    rolls.put(playerId, roll);
                }
            }
        }

        currentGame = new GameState(
                currentGame.players(),
                new TurnOrder(turnOrder.playerIds(), rolls));
        return currentGame;
    }

    /**
     * Rolls for the active turn using only backend-generated dice and resolves
     * the unambiguous landing effects supported by the Rulebook.
     */
    public TurnActionResult rollForTurn(int playerId) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress);

        // If the active player has been skipped, advance past them automatically
        if (progress.skippedTurnPlayerIds().contains(playerId)) {
            Set<Integer> remainingSkipped = new HashSet<>(progress.skippedTurnPlayerIds());
            remainingSkipped.remove(playerId);
            GameProgress next = new GameProgress(
                    progress.playerOrder(),
                    progress.activePlayerIndex(),
                    progress.turnNumber(),
                    progress.consecutiveDoubles(),
                    progress.pygameTurns(),
                    null,
                    null,
                    null,
                    remainingSkipped);
            GameState advanced = newGameState(
                    currentGame.players(),
                    currentGame.turnOrder(),
                    next);
            currentGame = advanced;
            return new TurnActionResult(
                    currentGame, null, "TURN_SKIPPED", false, false, false, List.of());
        }

        Player player = playerById(playerId);
        DiceRoll roll = generatedRoll();
        if (player.inPygame()) {
            return resolvePygameAttempt(player, roll, progress);
        }

        if (roll.firstDie() == roll.secondDie() && progress.consecutiveDoubles() == 2) {
            Player sentToPygame = copyPlayer(player, player.balance(), BoardPosition.PYGAME, true);
            List<Player> players = replacePlayer(currentGame.players(), sentToPygame);
            Map<Integer, Integer> pygameTurns = updatedPygameTurns(progress, playerId, 0);
            GameProgress next = advanceTurn(progress, 0, pygameTurns, null, null);
            currentGame = newGameState(players, currentGame.turnOrder(), next);
            return new TurnActionResult(currentGame, roll, "THREE_DOUBLES_TO_PYGAME", false, false, true);
        }

        int doubles = roll.firstDie() == roll.secondDie()
                ? progress.consecutiveDoubles() + 1
                : 0;
        return moveAndResolve(player, roll, doubles, false, false, currentGame, List.of());
    }

    /**
     * Pays the fixed bail. If this follows a failed third Pygame attempt,
     * the stored roll is then applied; otherwise the player rolls afterward.
     */
    public TurnActionResult payPygameBail(int playerId) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress, true);
        if (progress.pendingLanding() != null) {
            throw new GameActionException(
                    "PENDING_LANDING", "Resolve the pending landing before paying Pygame bail.");
        }
        Player player = playerById(playerId);
        if (!player.inPygame() && progress.pendingPygameBail() == null) {
            throw new GameActionException("NOT_IN_PYGAME", "Only a player in Pygame can pay bail.");
        }
        requireAffordable(player, PYGAME_BAIL, "Pygame bail");
        int balanceAfterBail = Math.subtractExact(player.balance(), PYGAME_BAIL);
        FinancialTransaction bailTransaction = bailTransaction(playerId);
        Player released = copyPlayer(player, balanceAfterBail, player.position(), false);
        List<Player> players = replacePlayer(currentGame.players(), released);
        Map<Integer, Integer> pygameTurns = updatedPygameTurns(progress, playerId, 0);

        PendingPygameBail pending = progress.pendingPygameBail();
        if (pending == null) {
            GameProgress next = progressWith(progress, progress.consecutiveDoubles(),
                    pygameTurns, null, null);
            currentGame = newGameState(players, currentGame.turnOrder(), next);
            return new TurnActionResult(
                    currentGame,
                    null,
                    "BAIL_PAID_RELEASED",
                    false,
                    false,
                    false,
                    List.of(bailTransaction));
        }

        GameState releasedState = newGameState(
                players,
                currentGame.turnOrder(),
                progressWith(progress, 0, pygameTurns, null, null));
        return moveAndResolve(
                released, pending.roll(), 0, true, true, releasedState, List.of(bailTransaction));
    }

    /**
     * Declines a non-mandatory Pygame bail and remains in Pygame, ending the turn.
     */
    public TurnActionResult remainInPygame(int playerId) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress, true, false);

        PendingPygameBail pending = progress.pendingPygameBail();
        if (pending == null) {
            throw new GameActionException("NO_PENDING_BAIL", "There is no pending Pygame bail.");
        }
        if (pending.mandatory()) {
            throw new GameActionException(
                    "MANDATORY_BAIL",
                    "This bail is mandatory; pay it or use a Get Out of Pygame Free card.");
        }
        if (!playerById(playerId).inPygame()) {
            throw new GameActionException("NOT_IN_PYGAME", "Only a player in Pygame can remain in Pygame.");
        }

        GameProgress next = advanceTurn(progress, 0, progress.pygameTurns(), null, null);
        currentGame = newGameState(currentGame.players(), currentGame.turnOrder(), next);
        return new TurnActionResult(currentGame, null, "PYGAME_REMAINED", false, false, true, List.of());
    }

    /**
     * Uses a held Get Out of Pygame Free card, returning it to its original deck.
     * If a bail attempt is pending, the player moves with that roll; otherwise the
     * turn passes after release.
     */
    public TurnActionResult useGetOutOfPygameFree(int playerId) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress, true, false);

        Player player = playerById(playerId);
        if (!player.inPygame()) {
            throw new GameActionException("NOT_IN_PYGAME", "Only a player in Pygame can use a Get Out of Pygame Free card.");
        }
        Set<HeldGoOutOfPygameCard> held = heldCardsFor(currentGame.heldGoOutOfPygameCards(), playerId);
        if (held.isEmpty()) {
            throw new GameActionException("NO_HELD_CARD", "Player does not hold a Get Out of Pygame Free card.");
        }
        HeldGoOutOfPygameCard used = held.iterator().next();
        Map<Integer, Set<HeldGoOutOfPygameCard>> updatedHeld =
                removeHeldCard(currentGame.heldGoOutOfPygameCards(), playerId, used);
        CardDeck chance = currentGame.chanceDeck();
        CardDeck community = currentGame.communityChestDeck();
        if (HeldGoOutOfPygameCard.RENO.equals(used.deck())) {
            chance = chance.withCardReturned(used.card());
        } else {
            community = community.withCardReturned(used.card());
        }

        Player released = copyPlayer(player, player.balance(), player.position(), false);
        if (progress.pendingPygameBail() != null) {
            PendingPygameBail pending = progress.pendingPygameBail();
            GameState releasedState = new GameState(
                    replacePlayer(currentGame.players(), released),
                    currentGame.turnOrder(),
                    progressWith(progress, 0, updatedPygameTurns(progress, playerId, 0), null, null),
                    currentGame.propertyRegistry(),
                    chance,
                    community,
                    currentGame.bankBalance(),
                    currentGame.eliminatedPlayerIds(),
                    updatedHeld);
            return moveAndResolve(released, pending.roll(), 0, true, true, releasedState, List.of());
        }

        GameProgress next = advanceTurn(progress, 0, updatedPygameTurns(progress, playerId, 0), null, null);
        currentGame = new GameState(
                replacePlayer(currentGame.players(), released),
                currentGame.turnOrder(),
                next,
                currentGame.propertyRegistry(),
                chance,
                community,
                currentGame.bankBalance(),
                currentGame.eliminatedPlayerIds(),
                updatedHeld);
        return new TurnActionResult(currentGame, null, "PYGAME_CARD_USED", false, false, true, List.of());
    }

    /**
     * Eliminates a player who cannot raise the required funds, returning their
     * property and card assets to the Bank and clearing their cash.
     */
    private TurnActionResult bankruptToBank(int playerId, DiceRoll roll) {
        return executeBankruptcy(playerId, null, roll, "BANKRUPTCY");
    }

    /**
     * Purchases the property from the pending landing, deducting the price from
     * the active player's balance and paying it to the bank.
     */
    public TurnActionResult purchaseProperty(int playerId) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress, false, true);

        PendingLanding pending = progress.pendingLanding();
        if (pending == null) {
            throw new GameActionException("NO_PENDING_LANDING", "No pending landing to resolve.");
        }
        if (!pending.isPurchaseAvailable()) {
            throw new GameActionException("NOT_PURCHASABLE", "This space is not available for purchase.");
        }

        if (currentGame.eliminatedPlayerIds().contains(playerId)) {
            throw new GameActionException("PLAYER_ELIMINATED", "Eliminated players cannot purchase property.");
        }

        Player player = playerById(playerId);
        String spaceId = pending.space().id();
        if (!currentGame.propertyRegistry().isPurchasable(spaceId)) {
            throw new GameActionException("NOT_PURCHASABLE", "This space cannot be purchased.");
        }
        if (currentGame.propertyRegistry().isOwned(spaceId)) {
            throw new GameActionException("ALREADY_OWNED", "This property is already owned.");
        }

        int price = pending.purchasePrice();
        requireAffordable(player, price, "property purchase");

        int balanceAfterPurchase = Math.subtractExact(player.balance(), price);
        int bankBalanceAfter = currentGame.bankBalance() + price;

        FinancialTransaction purchaseTransaction = new FinancialTransaction(
                TransactionParty.player(playerId),
                TransactionParty.bank(),
                price,
                FinancialTransaction.Reason.PROPERTY_PURCHASE);

        Player owner = copyPlayer(player, balanceAfterPurchase, pending.position(), false);
        List<Player> players = replacePlayer(currentGame.players(), owner);

        PropertyState purchasedState = currentGame.propertyRegistry().stateFor(spaceId).withOwner(playerId);
        PropertyRegistry updatedRegistry = currentGame.propertyRegistry().withState(spaceId, purchasedState);

        List<FinancialTransaction> transactions = new ArrayList<>();
        transactions.add(purchaseTransaction);

        GameProgress next = resolveTurnAfterDecision(progress, pending.roll());
        currentGame = new GameState(
                players,
                currentGame.turnOrder(),
                next,
                updatedRegistry,
                currentGame.chanceDeck(),
                currentGame.communityChestDeck(),
                bankBalanceAfter,
                currentGame.eliminatedPlayerIds(),
                currentGame.heldGoOutOfPygameCards());

        boolean extraRoll = pending.roll().firstDie() == pending.roll().secondDie();
        return new TurnActionResult(
                currentGame, pending.roll(), "PROPERTY_PURCHASED", false,
                extraRoll, !extraRoll, transactions);
    }

    /**
     * Declines to purchase the property from the pending landing. No money changes
     * hands and ownership is unchanged.
     */
    public TurnActionResult declinePropertyPurchase(int playerId) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress, false, true);

        PendingLanding pending = progress.pendingLanding();
        if (pending == null) {
            throw new GameActionException("NO_PENDING_LANDING", "No pending landing to resolve.");
        }
        if (!pending.isPurchaseAvailable()) {
            throw new GameActionException("NOT_PURCHASABLE", "This space is not available for purchase.");
        }

        startAuction(pending.space().id(), playerId, pending.roll(), "DECLINE");
        return new TurnActionResult(currentGame, pending.roll(), "AUCTION_STARTED", false, false, false, List.of());
    }

    /**
     * Places a bid in an active property auction. Bids must raise the current
     * bid (or meet the $1 starting bid) and the bidder must have the cash.
     */
    public TurnActionResult placeAuctionBid(int playerId, String spaceId, int amount) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        PendingAuction auction = progress.pendingAuction();
        if (auction == null) {
            throw new GameActionException("NO_PENDING_AUCTION", "There is no active property auction.");
        }
        if (!auction.spaceId().equals(spaceId)) {
            throw new GameActionException("NOT_AUCTION_SPACE", "That space is not the active auction.");
        }
        if (!auction.requiredPlayerIds().contains(playerId)) {
            throw new GameActionException("NOT_AUCTION_PARTICIPANT", "That player cannot bid in this auction.");
        }
        if (auction.actedPlayerIds().contains(playerId)) {
            throw new GameActionException("AUCTION_ALREADY_ACTED", "That player has already bid or dropped.");
        }
        if (auction.isComplete()) {
            throw new GameActionException("AUCTION_COMPLETE", "This auction has already finished.");
        }
        if (currentGame.eliminatedPlayerIds().contains(playerId)) {
            throw new GameActionException("PLAYER_ELIMINATED", "Eliminated players cannot bid.");
        }

        int minimum = auction.hasBid() ? auction.currentBid() + 1 : auction.startingBid();
        if (amount < minimum) {
            throw new GameActionException(
                    "INVALID_BID",
                    "The bid must be at least $" + minimum + " (current bid $" + auction.currentBid() + ").");
        }
        Player player = playerById(playerId);
        requireAffordable(player, amount, "auction bid");

        PendingAuction updated = new PendingAuction(
                auction.spaceId(),
                auction.landerPlayerId(),
                auction.landingRoll(),
                auction.startingBid(),
                amount,
                playerId,
                auction.lastDropperId(),
                withActor(auction.actedPlayerIds(), playerId),
                auction.requiredPlayerIds(),
                auction.reason());
        if (updated.isComplete() || (updated.hasBid() && updated.remainingBidderId() != null)) {
            return resolveAuction(updated, updated.remainingBidderId());
        }
        GameProgress next = progressWith(
                progress, progress.consecutiveDoubles(), progress.pygameTurns(), null, null, updated);
        currentGame = newGameState(currentGame.players(), currentGame.turnOrder(), next);
        return new TurnActionResult(currentGame, auction.landingRoll(), "AUCTION_BID", false, false, false, List.of());
    }

    /**
     * Drops out of an active property auction. Dropping is permanent. If every
     * player has now acted, the auction resolves immediately.
     */
    public TurnActionResult dropAuctionBid(int playerId, String spaceId) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        PendingAuction auction = progress.pendingAuction();
        if (auction == null) {
            throw new GameActionException("NO_PENDING_AUCTION", "There is no active property auction.");
        }
        if (!auction.spaceId().equals(spaceId)) {
            throw new GameActionException("NOT_AUCTION_SPACE", "That space is not the active auction.");
        }
        if (!auction.requiredPlayerIds().contains(playerId)) {
            throw new GameActionException("NOT_AUCTION_PARTICIPANT", "That player cannot drop in this auction.");
        }
        if (auction.actedPlayerIds().contains(playerId)) {
            throw new GameActionException("AUCTION_ALREADY_ACTED", "That player has already bid or dropped.");
        }
        if (auction.isComplete()) {
            throw new GameActionException("AUCTION_COMPLETE", "This auction has already finished.");
        }
        if (auction.hasBid() && Objects.equals(auction.highestBidderId(), playerId)) {
            throw new GameActionException(
                    "CANNOT_DROP_HIGH_BIDDER", "The high bidder must win or the auction needs another high bidder.");
        }
        if (currentGame.eliminatedPlayerIds().contains(playerId)) {
            throw new GameActionException("PLAYER_ELIMINATED", "Eliminated players cannot drop.");
        }

        PendingAuction updated = new PendingAuction(
                auction.spaceId(),
                auction.landerPlayerId(),
                auction.landingRoll(),
                auction.startingBid(),
                auction.currentBid(),
                auction.highestBidderId(),
                playerId,
                withActor(auction.actedPlayerIds(), playerId),
                auction.requiredPlayerIds(),
                auction.reason());
        if (updated.isComplete() || (updated.hasBid() && updated.remainingBidderId() != null)) {
            return resolveAuction(updated, updated.remainingBidderId());
        }
        GameProgress next = progressWith(
                progress, progress.consecutiveDoubles(), progress.pygameTurns(), null, null, updated);
        currentGame = newGameState(currentGame.players(), currentGame.turnOrder(), next);
        return new TurnActionResult(currentGame, auction.landingRoll(), "AUCTION_DROPPED", false, false, false, List.of());
    }

    private PendingAuction startAuction(String spaceId, int landerId, DiceRoll roll, String reason) {
        Set<Integer> required = currentGame.players().stream()
                .filter(player -> !currentGame.eliminatedPlayerIds().contains(player.id()))
                .map(Player::id)
                .collect(java.util.stream.Collectors.toSet());
        PendingAuction auction = new PendingAuction(
                spaceId, landerId, roll, 1, 1, null, null, Set.of(), required, reason);
        GameProgress next = progressWith(
                currentGame.progress(),
                currentGame.progress().consecutiveDoubles(),
                currentGame.progress().pygameTurns(),
                null,
                null,
                auction);
        currentGame = newGameState(currentGame.players(), currentGame.turnOrder(), next);
        return auction;
    }

    private TurnActionResult resolveAuction(PendingAuction auction) {
        return resolveAuction(auction, null);
    }

    private TurnActionResult resolveAuction(PendingAuction auction, Integer overrideWinnerId) {
        Integer winnerId = overrideWinnerId != null ? overrideWinnerId : auction.winningBidderId();
        if (winnerId == null) {
            boolean extraRoll = auction.landingRoll().firstDie() == auction.landingRoll().secondDie();
            int nextDoubles = extraRoll
                    ? currentGame.progress().consecutiveDoubles()
                    : 0;
            GameProgress next = extraRoll
                    ? progressWith(currentGame.progress(), nextDoubles, currentGame.progress().pygameTurns(), null, null, null)
                    : advanceTurn(currentGame.progress(), 0, currentGame.progress().pygameTurns(), null, null);
            currentGame = new GameState(
                    currentGame.players(),
                    currentGame.turnOrder(),
                    next,
                    currentGame.propertyRegistry(),
                    currentGame.chanceDeck(),
                    currentGame.communityChestDeck(),
                    currentGame.bankBalance(),
                    currentGame.eliminatedPlayerIds(),
                    currentGame.heldGoOutOfPygameCards());
            return new TurnActionResult(
                    currentGame, auction.landingRoll(), "AUCTION_NO_BIDS", false,
                    extraRoll, !extraRoll, List.of());
        }
        int price = auction.winningPrice();
        Player winner = playerById(winnerId);
        requireAffordable(winner, price, "auction winning bid");

        PropertyRegistry registry = currentGame.propertyRegistry().withState(
                auction.spaceId(),
                new PropertyState(auction.spaceId(), winnerId, 0, 0, false));
        int balanceAfter = Math.subtractExact(winner.balance(), price);
        Player winnerPlayer = copyPlayer(winner, balanceAfter, winner.position(), winner.inPygame());
        List<Player> players = replacePlayer(currentGame.players(), winnerPlayer);
        int bankAfter = Math.addExact(currentGame.bankBalance(), price);
        FinancialTransaction transaction = new FinancialTransaction(
                TransactionParty.player(winnerId),
                TransactionParty.bank(),
                price,
                FinancialTransaction.Reason.PROPERTY_PURCHASE);

        boolean extraRoll = auction.landingRoll().firstDie() == auction.landingRoll().secondDie();
        int nextDoubles = extraRoll
                ? currentGame.progress().consecutiveDoubles()
                : 0;
        GameProgress next = extraRoll
                ? progressWith(currentGame.progress(), nextDoubles, currentGame.progress().pygameTurns(), null, null, null)
                : advanceTurn(currentGame.progress(), 0, currentGame.progress().pygameTurns(), null, null);
        currentGame = new GameState(
                players,
                currentGame.turnOrder(),
                next,
                registry,
                currentGame.chanceDeck(),
                currentGame.communityChestDeck(),
                bankAfter,
                currentGame.eliminatedPlayerIds(),
                currentGame.heldGoOutOfPygameCards());

        return new TurnActionResult(
                currentGame, auction.landingRoll(), "AUCTION_RESOLVED", false,
                extraRoll, !extraRoll, List.of(transaction));
    }

    private Set<Integer> withActor(Set<Integer> actors, int playerId) {
        Set<Integer> updated = new HashSet<>(actors);
        updated.add(playerId);
        return updated;
    }

    private GameProgress progressWith(
            GameProgress progress,
            int doubles,
            Map<Integer, Integer> pygameTurns,
            PendingLanding pendingLanding,
            PendingPygameBail pendingBail,
            PendingAuction pendingAuction) {
        return new GameProgress(
                progress.playerOrder(),
                progress.activePlayerIndex(),
                progress.turnNumber(),
                doubles,
                pygameTurns,
                pendingLanding,
                pendingBail,
                pendingAuction,
                progress.skippedTurnPlayerIds());
    }

    /**
     * Purchases a computer for an owned property. Enforces even-building rule:
     * no property in a color group may have more than one computer more than any
     * other owned property in the same group.
     */
    public TurnActionResult buyComputer(int playerId, String spaceId) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress);

        if (currentGame.eliminatedPlayerIds().contains(playerId)) {
            throw new GameActionException("PLAYER_ELIMINATED", "Eliminated players cannot buy computers.");
        }
        if (spaceId == null || spaceId.isBlank()) {
            throw new IllegalArgumentException("Space ID must not be blank.");
        }
        PropertyRegistry registry = currentGame.propertyRegistry();
        PropertyData data = registry.dataFor(spaceId);
        if (data.isSprint() || data.isUtility()) {
            throw new GameActionException("NOT_DEVELOPABLE", "Sprints and Dev Tools cannot have buildings.");
        }
        if (!registry.isOwned(spaceId) || registry.ownerFor(spaceId) != playerId) {
            throw new GameActionException("NOT_OWNER", "Only the owner can build on a property.");
        }
        if (registry.isMortgaged(spaceId)) {
            throw new GameActionException("MORTGAGED", "Cannot build on a mortgaged property.");
        }
        int currentComputers = registry.computerCount(spaceId);
        if (currentComputers >= 4) {
            throw new GameActionException("MAX_COMPUTERS", "A property already has four computers.");
        }
        assertBuildAllowed(playerId, spaceId, registry, data);
        assertEvenDistributionAfterComputer(registry, data, spaceId);

        int cost = data.computerCost();
        Player player = playerById(playerId);
        requireAffordable(player, cost, "computer purchase");

        int balanceAfter = Math.subtractExact(player.balance(), cost);
        int bankBalanceAfter = currentGame.bankBalance() + cost;

        FinancialTransaction transaction = new FinancialTransaction(
                TransactionParty.player(playerId),
                TransactionParty.bank(),
                cost,
                FinancialTransaction.Reason.BUILDING_PURCHASE);

        Player owner = copyPlayer(player, balanceAfter, player.position(), player.inPygame());
        List<Player> players = replacePlayer(currentGame.players(), owner);

        PropertyState updated = registry.stateFor(spaceId).withComputer();
        PropertyRegistry updatedRegistry = registry.withState(spaceId, updated);

        List<FinancialTransaction> transactions = List.of(transaction);
        GameState nextState = new GameState(
                players,
                currentGame.turnOrder(),
                progress,
                updatedRegistry,
                currentGame.chanceDeck(),
                currentGame.communityChestDeck(),
                bankBalanceAfter,
                currentGame.eliminatedPlayerIds(),
                currentGame.heldGoOutOfPygameCards());
        currentGame = nextState;

        return new TurnActionResult(
                currentGame, null, "COMPUTER_PURCHASED", false, false, false, transactions);
    }

    /**
     * Purchases a server for an owned property. Requires four computers already
     * on the property and enforces the even-building rule across the color group.
     */
    public TurnActionResult buyServer(int playerId, String spaceId) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress);

        if (currentGame.eliminatedPlayerIds().contains(playerId)) {
            throw new GameActionException("PLAYER_ELIMINATED", "Eliminated players cannot buy servers.");
        }
        if (spaceId == null || spaceId.isBlank()) {
            throw new IllegalArgumentException("Space ID must not be blank.");
        }
        PropertyRegistry registry = currentGame.propertyRegistry();
        PropertyData data = registry.dataFor(spaceId);
        if (data.isSprint() || data.isUtility()) {
            throw new GameActionException("NOT_DEVELOPABLE", "Sprints and Dev Tools cannot have buildings.");
        }
        if (!registry.isOwned(spaceId) || registry.ownerFor(spaceId) != playerId) {
            throw new GameActionException("NOT_OWNER", "Only the owner can build on a property.");
        }
        if (registry.isMortgaged(spaceId)) {
            throw new GameActionException("MORTGAGED", "Cannot build on a mortgaged property.");
        }
        if (registry.serverCount(spaceId) >= 1) {
            throw new GameActionException("HAS_SERVER", "A property already has a server.");
        }
        if (registry.computerCount(spaceId) < 4) {
            throw new GameActionException("NEED_COMPUTERS", "Four computers are required before buying a server.");
        }
        assertBuildAllowed(playerId, spaceId, registry, data);
        for (PropertyData member : groupProperties(registry, data)) {
            if (registry.computerCount(member.spaceId()) != 4 || registry.serverCount(member.spaceId()) != 0) {
                throw new GameActionException(
                        "NEED_COMPUTERS",
                        "Every property in the color group must have four computers and no server before buying a server.");
            }
        }

        int cost = data.serverCost();
        Player player = playerById(playerId);
        requireAffordable(player, cost, "server purchase");

        int balanceAfter = Math.subtractExact(player.balance(), cost);
        int bankBalanceAfter = currentGame.bankBalance() + cost;

        FinancialTransaction transaction = new FinancialTransaction(
                TransactionParty.player(playerId),
                TransactionParty.bank(),
                cost,
                FinancialTransaction.Reason.BUILDING_PURCHASE);

        Player owner = copyPlayer(player, balanceAfter, player.position(), player.inPygame());
        List<Player> players = replacePlayer(currentGame.players(), owner);

        PropertyState updated = registry.stateFor(spaceId).withServer();
        PropertyRegistry updatedRegistry = registry.withState(spaceId, updated);

        List<FinancialTransaction> transactions = List.of(transaction);
        GameState nextState = new GameState(
                players,
                currentGame.turnOrder(),
                progress,
                updatedRegistry,
                currentGame.chanceDeck(),
                currentGame.communityChestDeck(),
                bankBalanceAfter,
                currentGame.eliminatedPlayerIds(),
                currentGame.heldGoOutOfPygameCards());
        currentGame = nextState;

        return new TurnActionResult(
                currentGame, null, "SERVER_PURCHASED", false, false, false, transactions);
    }

    /**
     * Sells one computer for 50% of its original cost. Selling can make a group
     * uneven; building remains blocked until the even-distribution rule is met.
     */
    public TurnActionResult sellComputer(int playerId, String spaceId) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress);
        if (currentGame.eliminatedPlayerIds().contains(playerId)) {
            throw new GameActionException("PLAYER_ELIMINATED", "Eliminated players cannot sell computers.");
        }
        PropertyRegistry registry = currentGame.propertyRegistry();
        PropertyData data = registry.dataFor(spaceId);
        if (!registry.isOwned(spaceId) || registry.ownerFor(spaceId) != playerId) {
            throw new GameActionException("NOT_OWNER", "Only the owner can sell computers.");
        }
        if (registry.isMortgaged(spaceId)) {
            throw new GameActionException("MORTGAGED", "Cannot sell computers on a mortgaged property.");
        }
        if (registry.serverCount(spaceId) > 0) {
            throw new GameActionException("HAS_SERVER", "Sell the server to convert it back to computers.");
        }
        if (registry.computerCount(spaceId) <= 0) {
            throw new GameActionException("NO_COMPUTERS", "The property has no computers to sell.");
        }

        int proceeds = Math.round(data.computerCost() * 0.5f);
        Player player = playerById(playerId);
        int balanceAfter = Math.addExact(player.balance(), proceeds);
        int bankBalanceAfter = Math.subtractExact(currentGame.bankBalance(), proceeds);
        Player updatedPlayer = copyPlayer(player, balanceAfter, player.position(), player.inPygame());
        List<Player> players = replacePlayer(currentGame.players(), updatedPlayer);
        PropertyState updated = new PropertyState(
                spaceId, playerId, registry.computerCount(spaceId) - 1, 0, false);
        PropertyRegistry updatedRegistry = registry.withState(spaceId, updated);
        FinancialTransaction transaction = new FinancialTransaction(
                TransactionParty.bank(),
                TransactionParty.player(playerId),
                proceeds,
                FinancialTransaction.Reason.COMPUTER_SOLD);

        currentGame = new GameState(
                players,
                currentGame.turnOrder(),
                progress,
                updatedRegistry,
                currentGame.chanceDeck(),
                currentGame.communityChestDeck(),
                bankBalanceAfter,
                currentGame.eliminatedPlayerIds(),
                currentGame.heldGoOutOfPygameCards());
        return new TurnActionResult(
                currentGame, null, "COMPUTER_SOLD", false, false, false, List.of(transaction));
    }

    /**
     * Sells a server for 50% of its original cost and converts it back to four
     * computers.
     */
    public TurnActionResult sellServer(int playerId, String spaceId) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress);
        if (currentGame.eliminatedPlayerIds().contains(playerId)) {
            throw new GameActionException("PLAYER_ELIMINATED", "Eliminated players cannot sell servers.");
        }
        PropertyRegistry registry = currentGame.propertyRegistry();
        PropertyData data = registry.dataFor(spaceId);
        if (!registry.isOwned(spaceId) || registry.ownerFor(spaceId) != playerId) {
            throw new GameActionException("NOT_OWNER", "Only the owner can sell servers.");
        }
        if (registry.isMortgaged(spaceId)) {
            throw new GameActionException("MORTGAGED", "Cannot sell a server on a mortgaged property.");
        }
        if (registry.serverCount(spaceId) != 1 || registry.computerCount(spaceId) != 0) {
            throw new GameActionException("HAS_NO_SERVER", "The property does not have a server.");
        }

        int proceeds = Math.round(data.serverCost() * 0.5f);
        Player player = playerById(playerId);
        int balanceAfter = Math.addExact(player.balance(), proceeds);
        int bankBalanceAfter = Math.subtractExact(currentGame.bankBalance(), proceeds);
        Player updatedPlayer = copyPlayer(player, balanceAfter, player.position(), player.inPygame());
        List<Player> players = replacePlayer(currentGame.players(), updatedPlayer);
        PropertyState updated = new PropertyState(spaceId, playerId, 4, 0, false);
        PropertyRegistry updatedRegistry = registry.withState(spaceId, updated);
        FinancialTransaction transaction = new FinancialTransaction(
                TransactionParty.bank(),
                TransactionParty.player(playerId),
                proceeds,
                FinancialTransaction.Reason.SERVER_SOLD);

        currentGame = new GameState(
                players,
                currentGame.turnOrder(),
                progress,
                updatedRegistry,
                currentGame.chanceDeck(),
                currentGame.communityChestDeck(),
                bankBalanceAfter,
                currentGame.eliminatedPlayerIds(),
                currentGame.heldGoOutOfPygameCards());
        return new TurnActionResult(
                currentGame, null, "SERVER_SOLD", false, false, false, List.of(transaction));
    }

    private List<PropertyData> groupProperties(PropertyRegistry registry, PropertyData data) {
        if (data.colorGroup() == null) {
            return List.of(data);
        }
        return registry.data().stream()
                .filter(member -> data.colorGroup().equals(member.colorGroup()))
                .toList();
    }

    private void assertBuildAllowed(int playerId, String spaceId, PropertyRegistry registry, PropertyData data) {
        if (data.isSprint() || data.isUtility()) {
            throw new GameActionException("NOT_DEVELOPABLE", "Sprints and Dev Tools cannot have buildings.");
        }
        Integer owner = registry.ownerFor(spaceId);
        if (owner == null || owner != playerId) {
            throw new GameActionException("NOT_OWNER", "Only the owner can build on a property.");
        }
        if (registry.isMortgaged(spaceId)) {
            throw new GameActionException("MORTGAGED", "Cannot build on a mortgaged property.");
        }
        for (PropertyData member : groupProperties(registry, data)) {
            Integer memberOwner = registry.ownerFor(member.spaceId());
            if (memberOwner == null || memberOwner != playerId) {
                throw new GameActionException(
                        "INCOMPLETE_COLOR_GROUP", "All properties in the color group must be owned.");
            }
            if (registry.isMortgaged(member.spaceId())) {
                throw new GameActionException(
                        "GROUP_MORTGAGED",
                        "Cannot build while any property in the color group is mortgaged.");
            }
        }
    }

    private void assertEvenDistributionAfterComputer(
            PropertyRegistry registry, PropertyData data, String targetSpaceId) {
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (PropertyData member : groupProperties(registry, data)) {
            int count = registry.serverCount(member.spaceId()) > 0
                    ? 4
                    : registry.computerCount(member.spaceId());
            if (member.spaceId().equals(targetSpaceId)) {
                count++;
            }
            min = Math.min(min, count);
            max = Math.max(max, count);
        }
        if (max - min > 1) {
            throw new GameActionException(
                    "EVEN_BUILDING_REQUIRED",
                    "Computers must be distributed evenly across the color group.");
        }
    }

    /**
     * Mortgages an owned property. The bank pays the mortgage value to the player.
     * A property with buildings cannot be mortgaged.
     */
    public TurnActionResult mortgageProperty(int playerId, String spaceId) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress);

        if (currentGame.eliminatedPlayerIds().contains(playerId)) {
            throw new GameActionException("PLAYER_ELIMINATED", "Eliminated players cannot mortgage property.");
        }
        if (spaceId == null || spaceId.isBlank()) {
            throw new IllegalArgumentException("Space ID must not be blank.");
        }
        PropertyRegistry registry = currentGame.propertyRegistry();
        PropertyData data = registry.dataFor(spaceId);
        if (!registry.isOwned(spaceId) || registry.ownerFor(spaceId) != playerId) {
            throw new GameActionException("NOT_OWNER", "Only the owner can mortgage a property.");
        }
        if (registry.isMortgaged(spaceId)) {
            throw new GameActionException("ALREADY_MORTGAGED", "This property is already mortgaged.");
        }
        if (registry.computerCount(spaceId) > 0 || registry.serverCount(spaceId) > 0) {
            throw new GameActionException("HAS_BUILDINGS", "Cannot mortgage a property with buildings.");
        }
        if (data.mortgageValue() < 0) {
            throw new GameActionException("NO_MORTGAGE_VALUE", "This property's mortgage value is not yet approved.");
        }

        int mortgageValue = data.mortgageValue();
        Player player = playerById(playerId);
        int balanceAfter = Math.addExact(player.balance(), mortgageValue);
        int bankBalanceAfter = Math.subtractExact(currentGame.bankBalance(), mortgageValue);

        FinancialTransaction transaction = new FinancialTransaction(
                TransactionParty.bank(),
                TransactionParty.player(playerId),
                mortgageValue,
                FinancialTransaction.Reason.MORTGAGE);

        Player owner = copyPlayer(player, balanceAfter, player.position(), player.inPygame());
        List<Player> players = replacePlayer(currentGame.players(), owner);

        PropertyState updated = registry.stateFor(spaceId).withMortgaged(true);
        PropertyRegistry updatedRegistry = registry.withState(spaceId, updated);

        List<FinancialTransaction> transactions = List.of(transaction);
        GameState nextState = new GameState(
                players,
                currentGame.turnOrder(),
                progress,
                updatedRegistry,
                currentGame.chanceDeck(),
                currentGame.communityChestDeck(),
                bankBalanceAfter,
                currentGame.eliminatedPlayerIds(),
                currentGame.heldGoOutOfPygameCards());
        currentGame = nextState;

        return new TurnActionResult(
                currentGame, null, "PROPERTY_MORTGAGED", false, false, false, transactions);
    }

    /**
     * Unmortgages a mortgaged property. The player pays mortgage value plus 10% interest.
     */
    public TurnActionResult unmortgageProperty(int playerId, String spaceId) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress);

        if (currentGame.eliminatedPlayerIds().contains(playerId)) {
            throw new GameActionException("PLAYER_ELIMINATED", "Eliminated players cannot unmortgage property.");
        }
        if (spaceId == null || spaceId.isBlank()) {
            throw new IllegalArgumentException("Space ID must not be blank.");
        }
        PropertyRegistry registry = currentGame.propertyRegistry();
        PropertyData data = registry.dataFor(spaceId);
        if (!registry.isOwned(spaceId) || registry.ownerFor(spaceId) != playerId) {
            throw new GameActionException("NOT_OWNER", "Only the owner can unmortgage a property.");
        }
        if (!registry.isMortgaged(spaceId)) {
            throw new GameActionException("NOT_MORTGAGED", "This property is not mortgaged.");
        }
        if (data.mortgageValue() < 0) {
            throw new GameActionException("NO_MORTGAGE_VALUE", "This property's mortgage value is not yet approved.");
        }

        int interest = Math.round(data.mortgageValue() * 0.10f);
        int totalCost = data.mortgageValue() + interest;
        Player player = playerById(playerId);
        requireAffordable(player, totalCost, "unmortgage");

        int balanceAfter = Math.subtractExact(player.balance(), totalCost);
        int bankBalanceAfter = Math.addExact(currentGame.bankBalance(), totalCost);

        FinancialTransaction transaction = new FinancialTransaction(
                TransactionParty.player(playerId),
                TransactionParty.bank(),
                totalCost,
                FinancialTransaction.Reason.UNMORTGAGE);

        Player owner = copyPlayer(player, balanceAfter, player.position(), player.inPygame());
        List<Player> players = replacePlayer(currentGame.players(), owner);

        PropertyState updated = registry.stateFor(spaceId).withMortgaged(false);
        PropertyRegistry updatedRegistry = registry.withState(spaceId, updated);

        List<FinancialTransaction> transactions = List.of(transaction);
        GameState nextState = new GameState(
                players,
                currentGame.turnOrder(),
                progress,
                updatedRegistry,
                currentGame.chanceDeck(),
                currentGame.communityChestDeck(),
                bankBalanceAfter,
                currentGame.eliminatedPlayerIds(),
                currentGame.heldGoOutOfPygameCards());
        currentGame = nextState;

        return new TurnActionResult(
                currentGame, null, "PROPERTY_UNMORTGAGED", false, false, false, transactions);
    }

    /**
     * Resolves a SYN-TAX pending landing. The player chooses between paying $200 flat
     * or 10% of their current money.
     *
     * @param playerId the player paying the tax
     * @param payFlat  true to pay $200 flat, false to pay 10% of current money
     */
    public TurnActionResult paySynTax(int playerId, boolean payFlat) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress, false, true);

        PendingLanding pending = progress.pendingLanding();
        if (pending == null) {
            throw new GameActionException("NO_PENDING_LANDING", "No pending landing to resolve.");
        }
        if (!"south-04".equals(pending.space().id())) {
            throw new GameActionException("NOT_SYN_TAX", "This pending landing is not SYN-TAX.");
        }

        Player player = playerById(playerId);
        int amount;
        if (payFlat) {
            amount = 200;
        } else {
            amount = Math.round(player.balance() * 0.10f);
        }
        requireAffordable(player, amount, "SYN-TAX");

        int balanceAfter = Math.subtractExact(player.balance(), amount);
        int bankBalanceAfter = Math.addExact(currentGame.bankBalance(), amount);

        FinancialTransaction transaction = new FinancialTransaction(
                TransactionParty.player(playerId),
                TransactionParty.bank(),
                amount,
                FinancialTransaction.Reason.TAX);

        Player payer = copyPlayer(player, balanceAfter, pending.position(), player.inPygame());
        List<Player> players = replacePlayer(currentGame.players(), payer);

        GameProgress next = resolveTurnAfterDecision(progress, pending.roll());
        currentGame = new GameState(
                players,
                currentGame.turnOrder(),
                next,
                currentGame.propertyRegistry(),
                currentGame.chanceDeck(),
                currentGame.communityChestDeck(),
                bankBalanceAfter,
                currentGame.eliminatedPlayerIds(),
                currentGame.heldGoOutOfPygameCards());

        boolean extraRoll = pending.roll().firstDie() == pending.roll().secondDie();
        List<FinancialTransaction> transactions = List.of(transaction);
        return new TurnActionResult(
                currentGame, pending.roll(), "SYN_TAX_PAID", false,
                extraRoll, !extraRoll, transactions);
    }

    /**
     * Resolves a pending FRANKLIN TAX. The player raises funds if needed and then
     * pays the flat $75; the turn advances (or stays active on doubles).
     */
    public TurnActionResult payFranklinTax(int playerId) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress, false, true);

        PendingLanding pending = progress.pendingLanding();
        if (pending == null) {
            throw new GameActionException("NO_PENDING_LANDING", "No pending landing to resolve.");
        }
        if (!"east-08".equals(pending.space().id())) {
            throw new GameActionException("NOT_FRANKLIN_TAX", "This pending landing is not FRANKLIN TAX.");
        }

        Player player = playerById(playerId);
        int amount = 75;
        requireAffordable(player, amount, "FRANKLIN TAX");

        int balanceAfter = Math.subtractExact(player.balance(), amount);
        int bankBalanceAfter = Math.addExact(currentGame.bankBalance(), amount);

        FinancialTransaction transaction = new FinancialTransaction(
                TransactionParty.player(playerId),
                TransactionParty.bank(),
                amount,
                FinancialTransaction.Reason.TAX);

        Player payer = copyPlayer(player, balanceAfter, pending.position(), player.inPygame());
        List<Player> players = replacePlayer(currentGame.players(), payer);

        GameProgress next = resolveTurnAfterDecision(progress, pending.roll());
        currentGame = new GameState(
                players,
                currentGame.turnOrder(),
                next,
                currentGame.propertyRegistry(),
                currentGame.chanceDeck(),
                currentGame.communityChestDeck(),
                bankBalanceAfter,
                currentGame.eliminatedPlayerIds(),
                currentGame.heldGoOutOfPygameCards());

        boolean extraRoll = pending.roll().firstDie() == pending.roll().secondDie();
        return new TurnActionResult(
                currentGame, pending.roll(), "FRANKLIN_TAX_PAID", false,
                extraRoll, !extraRoll, List.of(transaction));
    }

    /**
     * Draws and resolves the top Chance (RENO) card for the active player.
     */
    public TurnActionResult drawChanceCard(int playerId) {
        return drawCard(playerId, currentGame.chanceDeck(), true);
    }

    /**
     * Draws and resolves the top Community Chest (BUSTAMANTE) card for the active player.
     */
    public TurnActionResult drawCommunityChestCard(int playerId) {
        return drawCard(playerId, currentGame.communityChestDeck(), false);
    }

    private TurnActionResult drawCard(int playerId, CardDeck deck, boolean isChance) {
        requireCurrentGame();
        GameProgress progress = currentGame.progress();
        requireActivePlayer(playerId, progress, false, true);

        PendingLanding pending = progress.pendingLanding();
        if (pending == null) {
            throw new GameActionException("NO_PENDING_LANDING", "No pending landing to resolve.");
        }
        BoardSpaceType expectedType = isChance ? BoardSpaceType.CHANCE : BoardSpaceType.COMMUNITY_CHEST;
        if (pending.space().type() != expectedType) {
            throw new GameActionException("WRONG_DECK", "This pending landing is not a " + expectedType + " space.");
        }

        Card card = deck.drawTopCard();
        CardDeck updatedDeck = card.retainable() ? deck : deck.discard(card);
        Map<Integer, Set<HeldGoOutOfPygameCard>> held = currentGame.heldGoOutOfPygameCards();
        if (card.retainable()) {
            held = addHeldCard(held, playerId,
                    new HeldGoOutOfPygameCard(card,
                            isChance ? HeldGoOutOfPygameCard.RENO : HeldGoOutOfPygameCard.BUSTAMANTE));
        }
        GameState drawnState = new GameState(
                currentGame.players(), currentGame.turnOrder(), progress,
                currentGame.propertyRegistry(),
                isChance ? updatedDeck : currentGame.chanceDeck(),
                isChance ? currentGame.communityChestDeck() : updatedDeck,
                currentGame.bankBalance(), currentGame.eliminatedPlayerIds(), held);
        currentGame = drawnState;
        return resolveCard(playerId, card, isChance, progress, pending);
    }

    private TurnActionResult resolveCard(int playerId, Card card, boolean isChance, GameProgress progress, PendingLanding pending) {
        Player player = playerById(playerId);
        List<FinancialTransaction> transactions = new ArrayList<>();
        GameState state = currentGame;

        switch (card.effect()) {
            case ADVANCE_TO -> {
                int targetPosition = card.param1();
                return resolveAdvanceTo(playerId, card, targetPosition, progress, pending, transactions);
            }
            case ADVANCE_TO_GO -> {
                return resolveAdvanceToGo(playerId, progress, pending, transactions);
            }
            case ADVANCE_TO_NEAREST_SPRINT -> {
                return resolveAdvanceToNearestSprint(playerId, card, progress, pending, transactions);
            }
            case ADVANCE_TO_FURTHEST_SPRINT -> {
                return resolveAdvanceToFurthestSprint(playerId, card, progress, pending, transactions);
            }
            case GO_BACK -> {
                return resolveGoBack(playerId, card.param1(), progress, pending, transactions);
            }
            case GO_TO_PYGAME -> {
                return resolveGoToPygame(playerId, progress, pending, transactions);
            }
            case RECEIVE_FROM_BANK -> {
                int amount = card.param1();
                requireAffordable(player, amount, "card payment from bank");
                int balanceAfter = Math.addExact(player.balance(), amount);
                int bankBalanceAfter = Math.subtractExact(state.bankBalance(), amount);
                Player recipient = copyPlayer(player, balanceAfter, player.position(), player.inPygame());
                List<Player> players = replacePlayer(state.players(), recipient);
                transactions.add(new FinancialTransaction(
                        TransactionParty.bank(),
                        TransactionParty.player(playerId),
                        amount,
                        FinancialTransaction.Reason.CARD_RECEIPT));
                state = new GameState(
                        players, state.turnOrder(), progress,
                        state.propertyRegistry(), state.chanceDeck(), state.communityChestDeck(),
                        bankBalanceAfter, state.eliminatedPlayerIds(), state.heldGoOutOfPygameCards());
                return finalizeCardResolution(
                    resolveNonMovingCard(state, progress, pending.roll()),
                    card, progress, pending, transactions, playerId);
            }
            case PAY_TO_BANK -> {
                int amount = card.param1();
                requireAffordable(player, amount, "card payment to bank");
                int balanceAfter = Math.subtractExact(player.balance(), amount);
                int bankBalanceAfter = Math.addExact(state.bankBalance(), amount);
                Player payer = copyPlayer(player, balanceAfter, player.position(), player.inPygame());
                List<Player> players = replacePlayer(state.players(), payer);
                transactions.add(new FinancialTransaction(
                        TransactionParty.player(playerId),
                        TransactionParty.bank(),
                        amount,
                        FinancialTransaction.Reason.CARD_PAYMENT));
                state = new GameState(
                        players, state.turnOrder(), progress,
                        state.propertyRegistry(), state.chanceDeck(), state.communityChestDeck(),
                        bankBalanceAfter, state.eliminatedPlayerIds(), state.heldGoOutOfPygameCards());
                return finalizeCardResolution(
                    resolveNonMovingCard(state, progress, pending.roll()),
                    card, progress, pending, transactions, playerId);
            }
            case PAY_TO_PLAYERS -> {
                int amount = card.param1();
                List<Integer> otherPlayers = state.players().stream()
                        .map(Player::id)
                        .filter(id -> id != playerId)
                        .toList();
                int totalPayable = amount * otherPlayers.size();
                requireAffordable(player, totalPayable, "card payment to players");
                int balanceAfter = Math.subtractExact(player.balance(), totalPayable);
                Player payer = copyPlayer(player, balanceAfter, player.position(), player.inPygame());
                List<Player> players = new ArrayList<>(state.players());
                int payerIndex = java.util.stream.IntStream.range(0, players.size())
                        .filter(i -> players.get(i).id() == playerId)
                        .findFirst()
                        .orElseThrow();
                players.set(payerIndex, payer);
                for (int otherId : otherPlayers) {
                    Player other = playerById(otherId);
                    Player payee = copyPlayer(other, other.balance() + amount, other.position(), other.inPygame());
                    int payeeIndex = java.util.stream.IntStream.range(0, players.size())
                            .filter(i -> players.get(i).id() == otherId)
                            .findFirst()
                            .orElseThrow();
                    players.set(payeeIndex, payee);
                    transactions.add(new FinancialTransaction(
                            TransactionParty.player(playerId),
                            TransactionParty.player(otherId),
                            amount,
                            FinancialTransaction.Reason.PLAYER_PAYMENT));
                }
                state = new GameState(
                        players, state.turnOrder(), progress,
                        state.propertyRegistry(), state.chanceDeck(), state.communityChestDeck(),
                        state.bankBalance(), state.eliminatedPlayerIds(), state.heldGoOutOfPygameCards());
                return finalizeCardResolution(
                    resolveNonMovingCard(state, progress, pending.roll()),
                    card, progress, pending, transactions, playerId);
            }
            case RECEIVE_FROM_PLAYERS -> {
                int amount = card.param1();
                List<Integer> otherPlayers = state.players().stream()
                        .map(Player::id)
                        .filter(id -> id != playerId)
                        .toList();
                for (int otherId : otherPlayers) {
                    requireAffordable(playerById(otherId), amount, "card payment from player");
                }
                int total = amount * otherPlayers.size();
                int balanceAfter = Math.addExact(player.balance(), total);
                Player recipient = copyPlayer(player, balanceAfter, player.position(), player.inPygame());
                List<Player> players = new ArrayList<>(state.players());
                int recipientIndex = java.util.stream.IntStream.range(0, players.size())
                        .filter(i -> players.get(i).id() == playerId)
                        .findFirst()
                        .orElseThrow();
                players.set(recipientIndex, recipient);
                for (int otherId : otherPlayers) {
                    Player other = playerById(otherId);
                    Player poorer = copyPlayer(other, other.balance() - amount,
                            other.position(), other.inPygame());
                    int payerIndex = java.util.stream.IntStream.range(0, players.size())
                            .filter(i -> players.get(i).id() == otherId)
                            .findFirst()
                            .orElseThrow();
                    players.set(payerIndex, poorer);
                    transactions.add(new FinancialTransaction(
                            TransactionParty.player(otherId),
                            TransactionParty.player(playerId),
                            amount,
                            FinancialTransaction.Reason.PLAYER_PAYMENT));
                }
                state = new GameState(
                        players, state.turnOrder(), progress,
                        state.propertyRegistry(), state.chanceDeck(), state.communityChestDeck(),
                        state.bankBalance(), state.eliminatedPlayerIds(), state.heldGoOutOfPygameCards());
                return finalizeCardResolution(
                    resolveNonMovingCard(state, progress, pending.roll()),
                    card, progress, pending, transactions, playerId);
            }
            case PLAYER_PAYMENT_CONDITIONAL -> {
                // Check if a player named "Seth" is playing
                Optional<Player> seth = state.players().stream()
                        .filter(p -> "Seth".equals(p.name()))
                        .findFirst();
                if (seth.isPresent()) {
                    int sethId = seth.get().id();
                    int amount = card.param1(); // $200
                    requireAffordable(state.players().stream()
                            .filter(p -> p.id() == sethId).findFirst().orElseThrow(), amount, "Seth payment");
                    Player sethPlayer = playerById(sethId);
                    int sethBalanceAfter = Math.subtractExact(sethPlayer.balance(), amount);
                    int playerBalanceAfter = Math.addExact(player.balance(), amount);
                    Player updatedSeth = copyPlayer(sethPlayer, sethBalanceAfter, sethPlayer.position(), sethPlayer.inPygame());
                    Player updatedPlayer = copyPlayer(player, playerBalanceAfter, player.position(), player.inPygame());
                    List<Player> players = new ArrayList<>(state.players());
                    int sethIndex = java.util.stream.IntStream.range(0, players.size())
                            .filter(i -> players.get(i).id() == sethId)
                            .findFirst()
                            .orElseThrow();
                    int playerIndex = java.util.stream.IntStream.range(0, players.size())
                            .filter(i -> players.get(i).id() == playerId)
                            .findFirst()
                            .orElseThrow();
                    players.set(sethIndex, updatedSeth);
                    players.set(playerIndex, updatedPlayer);
                    transactions.add(new FinancialTransaction(
                            TransactionParty.player(sethId),
                            TransactionParty.player(playerId),
                            amount,
                            FinancialTransaction.Reason.PLAYER_PAYMENT));
                    state = new GameState(
                            players, state.turnOrder(), progress,
                            state.propertyRegistry(), state.chanceDeck(), state.communityChestDeck(),
                            state.bankBalance(), state.eliminatedPlayerIds(), state.heldGoOutOfPygameCards());
                } else {
                    int amount = card.param2(); // $25
                    requireAffordable(player, amount, "card payment from bank");
                    int balanceAfter = Math.addExact(player.balance(), amount);
                    int bankBalanceAfter = Math.subtractExact(state.bankBalance(), amount);
                    Player recipient = copyPlayer(player, balanceAfter, player.position(), player.inPygame());
                    List<Player> players = replacePlayer(state.players(), recipient);
                    transactions.add(new FinancialTransaction(
                            TransactionParty.bank(),
                            TransactionParty.player(playerId),
                            amount,
                            FinancialTransaction.Reason.CARD_RECEIPT));
                    state = new GameState(
                            players, state.turnOrder(), progress,
                            state.propertyRegistry(), state.chanceDeck(), state.communityChestDeck(),
                            bankBalanceAfter, state.eliminatedPlayerIds(), state.heldGoOutOfPygameCards());
                }
                return finalizeCardResolution(
                    resolveNonMovingCard(state, progress, pending.roll()),
                    card, progress, pending, transactions, playerId);
            }
            case BUILDING_CHARGE -> {
                int computerCost = card.param1();
                int serverCost = card.param2();
                int totalComputers = state.propertyRegistry().totalComputersForOwner(playerId);
                int totalServers = state.propertyRegistry().totalServersForOwner(playerId);
                int totalCharge = totalComputers * computerCost + totalServers * serverCost;
                requireAffordable(player, totalCharge, "building charge from card");
                int balanceAfter = Math.subtractExact(player.balance(), totalCharge);
                int bankBalanceAfter = Math.addExact(state.bankBalance(), totalCharge);
                Player payer = copyPlayer(player, balanceAfter, player.position(), player.inPygame());
                List<Player> players = replacePlayer(state.players(), payer);
                if (totalCharge > 0) {
                    transactions.add(new FinancialTransaction(
                            TransactionParty.player(playerId),
                            TransactionParty.bank(),
                            totalCharge,
                            FinancialTransaction.Reason.CARD_PAYMENT));
                }
                state = new GameState(
                        players, state.turnOrder(), progress,
                        state.propertyRegistry(), state.chanceDeck(), state.communityChestDeck(),
                        bankBalanceAfter, state.eliminatedPlayerIds(), state.heldGoOutOfPygameCards());
                return finalizeCardResolution(
                    resolveNonMovingCard(state, progress, pending.roll()),
                    card, progress, pending, transactions, playerId);
            }
            case GET_OUT_OF_PYGAME_FREE -> {
                // The card is held by the player; it returns to its original deck
                // only when the player chooses to use it.
                return finalizeCardResolution(
                    resolveNonMovingCard(currentGame, progress, pending.roll()),
                    card, progress, pending, transactions, playerId);
            }
            case SKIP_TURN -> {
                Set<Integer> updatedSkipped = new HashSet<>(progress.skippedTurnPlayerIds());
                updatedSkipped.add(playerId);
                GameProgress next = new GameProgress(
                        progress.playerOrder(), progress.activePlayerIndex(), progress.turnNumber(),
                        progress.consecutiveDoubles(), progress.pygameTurns(),
                        null, null, null, updatedSkipped);
                state = new GameState(
                        state.players(), state.turnOrder(), next,
                        state.propertyRegistry(), state.chanceDeck(), state.communityChestDeck(),
                        state.bankBalance(), state.eliminatedPlayerIds(), state.heldGoOutOfPygameCards());
                return finalizeCardResolution(state, card, progress, pending, transactions, playerId);
            }
            case RECEIVE_FROM_BANK_AND_SKIP -> {
                int amount = card.param1();
                int balanceAfter = Math.addExact(player.balance(), amount);
                int bankBalanceAfter = Math.subtractExact(state.bankBalance(), amount);
                Player recipient = copyPlayer(player, balanceAfter, player.position(), player.inPygame());
                List<Player> players = replacePlayer(state.players(), recipient);
                transactions.add(new FinancialTransaction(
                        TransactionParty.bank(),
                        TransactionParty.player(playerId),
                        amount,
                        FinancialTransaction.Reason.CARD_RECEIPT));
                Set<Integer> updatedSkipped = new HashSet<>(progress.skippedTurnPlayerIds());
                updatedSkipped.add(playerId);
                GameProgress next = new GameProgress(
                        progress.playerOrder(), progress.activePlayerIndex(), progress.turnNumber(),
                        progress.consecutiveDoubles(), progress.pygameTurns(),
                        null, null, null, updatedSkipped);
                state = new GameState(
                        players, state.turnOrder(), next,
                        state.propertyRegistry(), state.chanceDeck(), state.communityChestDeck(),
                        bankBalanceAfter, state.eliminatedPlayerIds(), state.heldGoOutOfPygameCards());
                return finalizeCardResolution(state, card, progress, pending, transactions, playerId);
            }
            default -> throw new IllegalArgumentException("Unknown card effect: " + card.effect());
        }
    }

    private TurnActionResult resolveAdvanceTo(int playerId, Card card, int targetPosition,
                                              GameProgress progress, PendingLanding pending,
                                              List<FinancialTransaction> transactions) {
        Player player = playerById(playerId);
        int currentPosition = player.position().index();
        boolean passedGo = currentPosition > targetPosition;
        int balance = player.balance();
        if (passedGo) {
            balance = Math.addExact(balance, GO_SALARY);
            transactions.add(new FinancialTransaction(
                    TransactionParty.bank(), TransactionParty.player(playerId),
                    GO_SALARY, FinancialTransaction.Reason.GO_SALARY));
        }
        int bankBalanceAfter = currentGame.bankBalance();
        if (passedGo) {
            bankBalanceAfter = Math.subtractExact(bankBalanceAfter, GO_SALARY);
        }
        BoardPosition target = new BoardPosition(targetPosition);
        Player moved = copyPlayer(player, balance, target, false);
        List<Player> players = replacePlayer(currentGame.players(), moved);
        GameState state = new GameState(
                players, currentGame.turnOrder(), progress,
                currentGame.propertyRegistry(), currentGame.chanceDeck(), currentGame.communityChestDeck(),
                bankBalanceAfter, currentGame.eliminatedPlayerIds(), currentGame.heldGoOutOfPygameCards());
        currentGame = state;
        // Resolve landing on target space
        return moveAndResolve(moved, pending.roll(), progress.consecutiveDoubles(),
                false, false, state, transactions);
    }

    private TurnActionResult resolveAdvanceToGo(int playerId, GameProgress progress,
                                                PendingLanding pending,
                                                List<FinancialTransaction> transactions) {
        Player player = playerById(playerId);
        int balance = Math.addExact(player.balance(), GO_SALARY);
        int bankBalanceAfter = Math.subtractExact(currentGame.bankBalance(), GO_SALARY);
        Player moved = copyPlayer(player, balance, BoardPosition.GO, false);
        List<Player> players = replacePlayer(currentGame.players(), moved);
        GameState state = new GameState(
                players, currentGame.turnOrder(), progress,
                currentGame.propertyRegistry(), currentGame.chanceDeck(), currentGame.communityChestDeck(),
                bankBalanceAfter, currentGame.eliminatedPlayerIds(), currentGame.heldGoOutOfPygameCards());
        currentGame = state;
        return moveAndResolve(moved, pending.roll(), progress.consecutiveDoubles(),
                false, false, state, transactions);
    }

    private TurnActionResult resolveAdvanceToNearestSprint(int playerId, Card card,
                                                            GameProgress progress, PendingLanding pending,
                                                            List<FinancialTransaction> transactions) {
        return resolveAdvanceToSprint(playerId, card, progress, pending, transactions, true);
    }

    private TurnActionResult resolveAdvanceToFurthestSprint(int playerId, Card card,
                                                             GameProgress progress, PendingLanding pending,
                                                             List<FinancialTransaction> transactions) {
        return resolveAdvanceToSprint(playerId, card, progress, pending, transactions, false);
    }

    private TurnActionResult resolveAdvanceToSprint(int playerId, Card card,
                                                    GameProgress progress, PendingLanding pending,
                                                    List<FinancialTransaction> transactions, boolean nearest) {
        Player player = playerById(playerId);
        int currentPosition = player.position().index();
        List<String> sprintSpaceIds = List.of("south-05", "west-05", "north-05", "east-05");
        List<Integer> sprintPositions = sprintSpaceIds.stream()
                .map(id -> {
                    for (int i = 0; i < BoardPosition.BOARD_SIZE; i++) {
                        if (board.spaceAt(new BoardPosition(i)).id().equals(id)) {
                            return i;
                        }
                    }
                    return -1;
                })
                .filter(pos -> pos >= 0)
                .toList();

        int targetPosition;
        if (nearest) {
            targetPosition = sprintPositions.stream()
                    .min((a, b) -> {
                        int distA = Math.floorMod(a - currentPosition, 40);
                        int distB = Math.floorMod(b - currentPosition, 40);
                        return Integer.compare(distA, distB);
                    })
                    .orElse(currentPosition);
        } else {
            targetPosition = sprintPositions.stream()
                    .max((a, b) -> {
                        int distA = Math.floorMod(a - currentPosition, 40);
                        int distB = Math.floorMod(b - currentPosition, 40);
                        return Integer.compare(distA, distB);
                    })
                    .orElse(currentPosition);
        }

        boolean passedGo = currentPosition > targetPosition;
        int balance = player.balance();
        int bankBalanceAfter = currentGame.bankBalance();
        if (passedGo) {
            balance = Math.addExact(balance, GO_SALARY);
            bankBalanceAfter = Math.subtractExact(bankBalanceAfter, GO_SALARY);
            transactions.add(new FinancialTransaction(
                    TransactionParty.bank(), TransactionParty.player(playerId),
                    GO_SALARY, FinancialTransaction.Reason.GO_SALARY));
        }
        BoardPosition target = new BoardPosition(targetPosition);
        Player moved = copyPlayer(player, balance, target, false);
        List<Player> players = replacePlayer(currentGame.players(), moved);
        GameState state = new GameState(
                players, currentGame.turnOrder(), progress,
                currentGame.propertyRegistry(), currentGame.chanceDeck(), currentGame.communityChestDeck(),
                bankBalanceAfter, currentGame.eliminatedPlayerIds(), currentGame.heldGoOutOfPygameCards());
        currentGame = state;
        return moveAndResolve(moved, pending.roll(), progress.consecutiveDoubles(),
                false, false, state, transactions);
    }

    private TurnActionResult resolveGoBack(int playerId, int spaces, GameProgress progress,
                                           PendingLanding pending,
                                           List<FinancialTransaction> transactions) {
        Player player = playerById(playerId);
        int currentPosition = player.position().index();
        int targetPosition = Math.floorMod(currentPosition - spaces, 40);
        BoardPosition target = new BoardPosition(targetPosition);
        Player moved = copyPlayer(player, player.balance(), target, false);
        List<Player> players = replacePlayer(currentGame.players(), moved);
        GameState state = new GameState(
                players, currentGame.turnOrder(), progress,
                currentGame.propertyRegistry(), currentGame.chanceDeck(), currentGame.communityChestDeck(),
                currentGame.bankBalance(), currentGame.eliminatedPlayerIds(), currentGame.heldGoOutOfPygameCards());
        currentGame = state;
        return moveAndResolve(moved, pending.roll(), progress.consecutiveDoubles(),
                false, false, state, transactions);
    }

    private TurnActionResult resolveGoToPygame(int playerId, GameProgress progress,
                                               PendingLanding pending,
                                               List<FinancialTransaction> transactions) {
        Player player = playerById(playerId);
        Player moved = copyPlayer(player, player.balance(), BoardPosition.PYGAME, true);
        List<Player> players = replacePlayer(currentGame.players(), moved);
        boolean doubles = pending.roll().firstDie() == pending.roll().secondDie();
        GameProgress next = doubles
                ? progressWith(progress, progress.consecutiveDoubles(), progress.pygameTurns(), null, null)
                : advanceTurn(progress, 0, progress.pygameTurns(), null, null);
        GameState state = new GameState(
                players, currentGame.turnOrder(), next,
                currentGame.propertyRegistry(), currentGame.chanceDeck(), currentGame.communityChestDeck(),
                currentGame.bankBalance(), currentGame.eliminatedPlayerIds(), currentGame.heldGoOutOfPygameCards());
        currentGame = state;
        return new TurnActionResult(
                currentGame, pending.roll(), "SENT_TO_PYGAME", false, doubles, !doubles, transactions);
    }

    private GameState resolveNonMovingCard(GameState state, GameProgress progress, DiceRoll roll) {
        if (roll.firstDie() == roll.secondDie()) {
            GameProgress next = progressWith(progress, progress.consecutiveDoubles(),
                    progress.pygameTurns(), null, null);
            return new GameState(
                    state.players(), state.turnOrder(), next,
                    state.propertyRegistry(), state.chanceDeck(), state.communityChestDeck(),
                    state.bankBalance(), state.eliminatedPlayerIds(), state.heldGoOutOfPygameCards());
        }
        GameProgress advanced = advanceTurn(progress, progress.consecutiveDoubles(),
                progress.pygameTurns(), null, null);
        return new GameState(
                state.players(), state.turnOrder(), advanced,
                state.propertyRegistry(), state.chanceDeck(), state.communityChestDeck(),
                state.bankBalance(), state.eliminatedPlayerIds(), state.heldGoOutOfPygameCards());
    }

    private TurnActionResult finalizeCardResolution(GameState state, Card card, GameProgress progress,
                                                    PendingLanding pending, List<FinancialTransaction> transactions,
                                                    int playerId) {
        currentGame = state;
        boolean extraRoll = pending.roll().firstDie() == pending.roll().secondDie();
        return new TurnActionResult(
                currentGame, pending.roll(), "CARD_RESOLVED", false,
                extraRoll, !extraRoll, transactions);
    }

    private GameProgress resolveTurnAfterDecision(GameProgress progress, DiceRoll roll) {
        if (roll.firstDie() == roll.secondDie()) {
            return progressWith(progress, progress.consecutiveDoubles(),
                    progress.pygameTurns(), null, null);
        }
        return advanceTurn(progress, 0, progress.pygameTurns(), null, null);
    }

    private GameState newGameState(List<Player> players, TurnOrder turnOrder, GameProgress progress) {
        return newGameState(players, turnOrder, progress, null);
    }

    private GameState newGameState(List<Player> players, TurnOrder turnOrder, GameProgress progress,
                                   Integer nextBankBalance) {
        return new GameState(
                players,
                turnOrder,
                progress,
                currentGame.propertyRegistry(),
                currentGame.chanceDeck(),
                currentGame.communityChestDeck(),
                nextBankBalance != null ? nextBankBalance : currentGame.bankBalance(),
                currentGame.eliminatedPlayerIds(),
                currentGame.heldGoOutOfPygameCards());
    }

    private TurnActionResult resolvePygameAttempt(Player player, DiceRoll roll, GameProgress progress) {
        int failedAttempts = progress.pygameTurnsFor(player.id());
        if (roll.firstDie() == roll.secondDie()) {
            Player released = copyPlayer(player, player.balance(), player.position(), false);
            GameState releasedState = newGameState(
                    replacePlayer(currentGame.players(), released),
                    currentGame.turnOrder(),
                    progressWith(progress, 0, updatedPygameTurns(progress, player.id(), 0), null, null));
            return moveAndResolve(released, roll, 0, true, true, releasedState, List.of());
        }

        int attempt = failedAttempts + 1;
        if (attempt < 3) {
            PendingPygameBail pending = new PendingPygameBail(player.id(), roll, false);
            GameProgress next = progressWith(
                    progress,
                    0,
                    updatedPygameTurns(progress, player.id(), attempt),
                    null,
                    pending);
            currentGame = newGameState(currentGame.players(), currentGame.turnOrder(), next);
            return new TurnActionResult(currentGame, roll, "PYGAME_ATTEMPT_FAILED", false, false, false, List.of());
        }

        if (player.balance() >= PYGAME_BAIL) {
            int balanceAfterBail = Math.subtractExact(player.balance(), PYGAME_BAIL);
            FinancialTransaction bailTransaction = bailTransaction(player.id());
            Player released = copyPlayer(player, balanceAfterBail, player.position(), false);
            GameState releasedState = newGameState(
                    replacePlayer(currentGame.players(), released),
                    currentGame.turnOrder(),
                    progressWith(progress, 0, updatedPygameTurns(progress, player.id(), 0), null, null));
            return moveAndResolve(
                    released, roll, 0, true, true, releasedState, List.of(bailTransaction));
        }

        if (hasRaiseableAssets(player.id()) || holdsFreeCard(player.id())) {
            PendingPygameBail pending = new PendingPygameBail(player.id(), roll, true);
            GameProgress next = progressWith(
                    progress,
                    0,
                    updatedPygameTurns(progress, player.id(), 3),
                    null,
                    pending);
            currentGame = newGameState(currentGame.players(), currentGame.turnOrder(), next);
            return new TurnActionResult(currentGame, roll, "PYGAME_BAIL_REQUIRED", false, false, false, List.of());
        }

        return bankruptToBank(player.id(), roll);
    }

    /**
     * Moves, applies GO salary atomically, and either resolves a known no-effect
     * space or freezes the turn at a source-data-dependent landing.
     */
    private TurnActionResult moveAndResolve(
            Player player,
            DiceRoll roll,
            int doubles,
            boolean endTurnAfterLanding,
            boolean releasedFromPygame,
            GameState baseState,
            List<FinancialTransaction> priorTransactions) {
        BoardMovement movement = board.move(player.position(), roll.total());
        BoardSpace space = board.spaceAt(movement.destination());
        boolean sentToPygame = space.type() == BoardSpaceType.GO_TO_PYGAME;
        boolean salary = movement.passedGo() && !sentToPygame;
        int balance = salary ? Math.addExact(player.balance(), GO_SALARY) : player.balance();
        List<FinancialTransaction> transactions = new ArrayList<>(priorTransactions);
        if (salary) {
            transactions.add(new FinancialTransaction(
                    TransactionParty.bank(),
                    TransactionParty.player(player.id()),
                    GO_SALARY,
                    FinancialTransaction.Reason.GO_SALARY));
        }
        BoardPosition finalPosition = sentToPygame ? BoardPosition.PYGAME : movement.destination();
        Player moved = copyPlayer(player, balance, finalPosition, sentToPygame);
        List<Player> players = replacePlayer(baseState.players(), moved);
        GameProgress progress = baseState.progress();
        Map<Integer, Integer> pygameTurns = updatedPygameTurns(
                progress, player.id(), sentToPygame ? 0 : releasedFromPygame ? 0 : progress.pygameTurnsFor(player.id()));

        if (space.type() == BoardSpaceType.PROPERTY
                || space.type() == BoardSpaceType.RAILROAD
                || space.type() == BoardSpaceType.UTILITY) {
            String spaceId = space.id();
            PropertyRegistry registry = baseState.propertyRegistry();
            if (registry.isPurchasable(spaceId) && !registry.isOwned(spaceId)) {
                int price = registry.dataFor(spaceId).purchasePrice();
                if (balance < price) {
                    startAuction(spaceId, player.id(), roll, "INSUFFICIENT_FUNDS");
                    return new TurnActionResult(
                            currentGame, roll, "AUCTION_STARTED", salary, false, false, transactions);
                }
                PendingLanding pending = new PendingLanding(
                        player.id(),
                        movement.destination(),
                        space,
                        roll,
                        "Decide whether to purchase " + space.label() + " for $" + price + ".",
                        price);
                GameProgress next = progressWith(progress, doubles, pygameTurns, pending, null);
                GameState nextState = newGameState(players, baseState.turnOrder(), next);
                currentGame = nextState;
                return new TurnActionResult(
                        currentGame, roll, "PENDING_LANDING", salary, false, false, transactions);
            }
            if (registry.isOwned(spaceId) && !registry.isMortgaged(spaceId)
                    && !registry.stateFor(spaceId).isBankOwned()) {
                int rent = calculateRent(spaceId, player.id(), roll.total(), registry);
                Integer ownerId = registry.ownerFor(spaceId);
                if (ownerId != null && ownerId > 0 && ownerId != player.id()) {
                    requireAffordable(player, rent, "rent");
                    int balanceAfterRent = Math.subtractExact(balance, rent);
                    Player payer = copyPlayer(player, balanceAfterRent, finalPosition, sentToPygame);
                    players = replacePlayer(players, payer);
                    Player owner = playerById(ownerId);
                    Player payee = copyPlayer(owner, owner.balance() + rent, owner.position(), owner.inPygame());
                    players = replacePlayer(players, payee);
                    transactions.add(new FinancialTransaction(
                            TransactionParty.player(player.id()),
                            TransactionParty.player(ownerId),
                            rent,
                            FinancialTransaction.Reason.RENT));
                }
            }
        }
        Integer nextBankBalance = currentGame.bankBalance();
        if (space.type() == BoardSpaceType.TAX) {
            String spaceId = space.id();
            if ("south-04".equals(spaceId)) {
                // SYN-TAX: player chooses between $200 flat or 10% of current money
                int currentBalance = moved.balance();
                int tenPercent = Math.round(currentBalance * 0.10f);
                PendingLanding pending = new PendingLanding(
                        player.id(),
                        movement.destination(),
                        space,
                        roll,
                        "SYN-TAX: Pay $200 flat or 10% of your money ($" + tenPercent + ").",
                        null);
                GameProgress next = progressWith(progress, doubles, pygameTurns, pending, null);
                GameState nextState = newGameState(players, baseState.turnOrder(), next, null);
                currentGame = nextState;
                return new TurnActionResult(
                        currentGame, roll, "PENDING_LANDING", salary, false, false, transactions);
            } else if ("east-08".equals(spaceId)) {
                // FRANKLIN TAX: flat $75. If the player cannot pay yet, the landing
                // stays pending so they can mortgage, sell, or raise funds first.
                if (moved.balance() < 75) {
                    PendingLanding pending = new PendingLanding(
                            player.id(),
                            movement.destination(),
                            space,
                            roll,
                            "FRANKLIN TAX: Pay $75. Raise funds, then pay.",
                            null);
                    GameProgress next = progressWith(progress, doubles, pygameTurns, pending, null);
                    GameState nextState = newGameState(players, baseState.turnOrder(), next, nextBankBalance);
                    currentGame = nextState;
                    return new TurnActionResult(
                            currentGame, roll, "PENDING_LANDING", salary, false, false, transactions);
                }
                int balanceAfterTax = Math.subtractExact(moved.balance(), 75);
                nextBankBalance = Math.addExact(currentGame.bankBalance(), 75);
                Player payer = copyPlayer(moved, balanceAfterTax, finalPosition, sentToPygame);
                players = replacePlayer(players, payer);
                transactions.add(new FinancialTransaction(
                        TransactionParty.player(player.id()),
                        TransactionParty.bank(),
                        75,
                        FinancialTransaction.Reason.TAX));
            }
        } else if (requiresApprovedResolution(space.type())
                && space.type() != BoardSpaceType.PROPERTY
                && space.type() != BoardSpaceType.UTILITY
                && space.type() != BoardSpaceType.RAILROAD) {
            // Railroads are Sprint spaces handled by the property block above
            // (purchase when unowned, rent when owned).
            PendingLanding pending = new PendingLanding(
                    player.id(),
                    movement.destination(),
                    space,
                    roll,
                    blockerFor(space.type()),
                    null);
            GameProgress next = progressWith(progress, doubles, pygameTurns, pending, null);
            GameState nextState = newGameState(players, baseState.turnOrder(), next, nextBankBalance);
            currentGame = nextState;
            return new TurnActionResult(
                    currentGame, roll, "PENDING_LANDING", salary, false, false, transactions);
        }

        if (sentToPygame) {
            GameProgress next = advanceTurn(progress, 0, pygameTurns, null, null);
            GameState nextState = newGameState(players, baseState.turnOrder(), next, nextBankBalance);
            currentGame = nextState;
            return new TurnActionResult(
                    currentGame, roll, "SENT_TO_PYGAME", salary, false, true, transactions);
        }

        if (endTurnAfterLanding || roll.firstDie() != roll.secondDie()) {
            GameProgress next = advanceTurn(progress, 0, pygameTurns, null, null);
            GameState nextState = newGameState(players, baseState.turnOrder(), next, nextBankBalance);
            currentGame = nextState;
            return new TurnActionResult(
                    currentGame, roll, "SPACE_RESOLVED", salary, false, true, transactions);
        }

        GameProgress next = progressWith(progress, doubles, pygameTurns, null, null);
        GameState nextState = newGameState(players, baseState.turnOrder(), next, nextBankBalance);
        currentGame = nextState;
        return new TurnActionResult(
                currentGame, roll, "SPACE_RESOLVED", salary, true, false, transactions);
    }

    private FinancialTransaction bailTransaction(int playerId) {
        return new FinancialTransaction(
                TransactionParty.player(playerId),
                TransactionParty.bank(),
                PYGAME_BAIL,
                FinancialTransaction.Reason.PYGAME_BAIL);
    }

    private boolean requiresApprovedResolution(BoardSpaceType type) {
        return switch (type) {
            case PROPERTY, RAILROAD, UTILITY, TAX, CHANCE, COMMUNITY_CHEST -> true;
            default -> false;
        };
    }

    private String blockerFor(BoardSpaceType type) {
        return switch (type) {
            case PROPERTY -> "This property requires a purchase or decline decision.";
            case RAILROAD -> "Approved Sprint purchase and rent semantics are unresolved.";
            case UTILITY -> "Approved utility purchase and mortgage values are unavailable.";
            case TAX -> "Approved tax amount and payment rule are unavailable.";
            case CHANCE, COMMUNITY_CHEST -> "Approved card effects and payer details are unavailable.";
            default -> throw new IllegalArgumentException("This board space does not require blocked resolution.");
        };
    }

    private int calculateRent(String spaceId, int landingPlayerId, int diceTotal, PropertyRegistry registry) {
        PropertyData data = registry.dataFor(spaceId);
        if (registry.stateFor(spaceId).isBankOwned() || registry.isMortgaged(spaceId)) {
            return 0;
        }
        if (data.isSprint()) {
            int sprintsOwned = registry.sprintsByOwner(registry.ownerFor(spaceId)).size();
            return switch (sprintsOwned) {
                case 1 -> 25;
                case 2 -> 50;
                case 3 -> 100;
                case 4 -> 200;
                default -> 0;
            };
        }
        if (data.isUtility()) {
            int utilitiesOwned = registry.utilitiesOwnedBy(registry.ownerFor(spaceId));
            return utilitiesOwned >= 2 ? 10 * diceTotal : 4 * diceTotal;
        }
        // Property
        int ownerId = registry.ownerFor(spaceId);
        boolean anyGroupMortgaged = data.colorGroup() != null
                && groupProperties(registry, data).stream()
                        .anyMatch(member -> registry.isMortgaged(member.spaceId()));
        boolean completeGroup = data.colorGroup() != null
                && registry.ownsCompleteColorGroup(ownerId, data.colorGroup())
                && !anyGroupMortgaged;
        return data.rentForBuildings(registry.computerCount(spaceId),
                registry.serverCount(spaceId), completeGroup);
    }

    private DiceRoll generatedRoll() {
        return new DiceRoll(dieValueSource.getAsInt(), dieValueSource.getAsInt());
    }

    private void requireCurrentGame() {
        if (currentGame == null) {
            throw new IllegalStateException("Create a game before taking a turn.");
        }
    }

    private void requireActivePlayer(int playerId, GameProgress progress) {
        requireActivePlayer(playerId, progress, false, false);
    }

    private void requireActivePlayer(
            int playerId, GameProgress progress, boolean allowPendingBail) {
        requireActivePlayer(playerId, progress, allowPendingBail, false);
    }

    private void requireActivePlayer(
            int playerId, GameProgress progress, boolean allowPendingBail, boolean allowPendingLanding) {
        if (!progress.hasResolvedOrder()) {
            throw new GameActionException(
                    "TURN_ORDER_UNRESOLVED", "Turn order must be complete and untied before gameplay.");
        }
        if (progress.pendingLanding() != null && !allowPendingLanding) {
            throw new GameActionException(
                    "PENDING_LANDING", progress.pendingLanding().blocker());
        }
        if (!allowPendingBail && progress.pendingPygameBail() != null) {
            throw new GameActionException(
                    "PYGAME_BAIL_REQUIRED", "Pay the required $50 bail before taking another action.");
        }
        if (!progress.playerOrder().contains(playerId)) {
            throw new IllegalArgumentException("Player is not part of this game's turn order.");
        }
        if (!Objects.equals(progress.activePlayerId(), playerId)) {
            throw new GameActionException("NOT_ACTIVE_PLAYER", "It is not this player's turn.");
        }
    }

    private Player playerById(int playerId) {
        return currentGame.players().stream()
                .filter(player -> player.id() == playerId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Player is not part of this game."));
    }

    private void requireAffordable(Player player, int amount, String purpose) {
        if (player.balance() < amount) {
            throw new GameActionException(
                    "INSUFFICIENT_FUNDS", "Insufficient funds to pay " + purpose + ".");
        }
    }

    private Map<Integer, Set<HeldGoOutOfPygameCard>> addHeldCard(
            Map<Integer, Set<HeldGoOutOfPygameCard>> held, int playerId,
            HeldGoOutOfPygameCard card) {
        Map<Integer, Set<HeldGoOutOfPygameCard>> updated = new HashMap<>(held);
        Set<HeldGoOutOfPygameCard> cards = new HashSet<>(updated.getOrDefault(playerId, Set.of()));
        cards.add(card);
        updated.put(playerId, cards);
        return updated;
    }

    private Map<Integer, Set<HeldGoOutOfPygameCard>> removeHeldCard(
            Map<Integer, Set<HeldGoOutOfPygameCard>> held, int playerId,
            HeldGoOutOfPygameCard card) {
        Map<Integer, Set<HeldGoOutOfPygameCard>> updated = new HashMap<>(held);
        Set<HeldGoOutOfPygameCard> cards = new HashSet<>(updated.getOrDefault(playerId, Set.of()));
        if (!cards.remove(card)) {
            throw new GameActionException("NO_HELD_CARD", "Player does not hold that Get Out of Pygame Free card.");
        }
        if (cards.isEmpty()) {
            updated.remove(playerId);
        } else {
            updated.put(playerId, cards);
        }
        return updated;
    }

    private Set<HeldGoOutOfPygameCard> heldCardsFor(
            Map<Integer, Set<HeldGoOutOfPygameCard>> held, int playerId) {
        return Set.copyOf(held.getOrDefault(playerId, Set.of()));
    }

    private boolean holdsFreeCard(int playerId) {
        return !heldCardsFor(currentGame.heldGoOutOfPygameCards(), playerId).isEmpty();
    }

    private boolean hasRaiseableAssets(int playerId) {
        PropertyRegistry registry = currentGame.propertyRegistry();
        for (String spaceId : registry.propertiesByOwner(playerId)) {
            PropertyState state = registry.stateFor(spaceId);
            if (state.isMortgaged()) {
                continue;
            }
            if (state.computers() > 0 || state.servers() > 0
                    || registry.dataFor(spaceId).mortgageValue() > 0) {
                return true;
            }
        }
        return false;
    }

    private int playerIndex(List<Player> players, int playerId) {
        return java.util.stream.IntStream.range(0, players.size())
                .filter(index -> players.get(index).id() == playerId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Player is not part of this game."));
    }

    private GameProgress advancePastEliminated(GameProgress progress) {
        int size = progress.playerOrder().size();
        if (size == 0) {
            return progress;
        }
        int nextIndex = (progress.activePlayerIndex() + 1) % size;
        Set<Integer> eliminated = currentGame.eliminatedPlayerIds();
        int guard = 0;
        while (guard++ < size
                && eliminated.contains(progress.playerOrder().get(nextIndex))) {
            nextIndex = (nextIndex + 1) % size;
        }
        return new GameProgress(
                progress.playerOrder(), nextIndex,
                Math.addExact(progress.turnNumber(), 1), 0,
                progress.pygameTurns(), null, null, null, Set.of());
    }

    private Player copyPlayer(Player player, int balance, BoardPosition position, boolean inPygame) {
        return new Player(player.id(), player.name(), player.piece(), balance, position, inPygame);
    }

    private List<Player> replacePlayer(List<Player> players, Player replacement) {
        List<Player> updated = new ArrayList<>(players);
        int index = java.util.stream.IntStream.range(0, players.size())
                .filter(candidate -> players.get(candidate).id() == replacement.id())
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Player is not part of this game."));
        updated.set(index, replacement);
        return updated;
    }

    private Map<Integer, Integer> updatedPygameTurns(
            GameProgress progress, int playerId, int turns) {
        Map<Integer, Integer> updated = new HashMap<>(progress.pygameTurns());
        updated.put(playerId, turns);
        return updated;
    }

    private GameProgress progressWith(
            GameProgress progress,
            int doubles,
            Map<Integer, Integer> pygameTurns,
            PendingLanding pendingLanding,
            PendingPygameBail pendingBail) {
        return new GameProgress(
                progress.playerOrder(),
                progress.activePlayerIndex(),
                progress.turnNumber(),
                doubles,
                pygameTurns,
                pendingLanding,
                pendingBail,
                null,
                progress.skippedTurnPlayerIds());
    }

    private GameProgress advanceTurn(
            GameProgress progress,
            int doubles,
            Map<Integer, Integer> pygameTurns,
            PendingLanding pendingLanding,
            PendingPygameBail pendingBail) {
        int size = progress.playerOrder().size();
        int nextIndex = (progress.activePlayerIndex() + 1) % size;
        // Skip players whose turns have been skipped (e.g., by card effects)
        while (progress.skippedTurnPlayerIds().contains(progress.playerOrder().get(nextIndex))) {
            nextIndex = (nextIndex + 1) % size;
        }
        Set<Integer> clearedSkipped = new HashSet<>();
        return new GameProgress(
                progress.playerOrder(),
                nextIndex,
                Math.addExact(progress.turnNumber(), 1),
                doubles,
                pygameTurns,
                pendingLanding,
                pendingBail,
                null,
                clearedSkipped);
    }

    public MovementResult movePlayer(int playerId, int movementDistance) {
        if (currentGame == null) {
            throw new IllegalStateException("Create a game before moving a player.");
        }

        int playerIndex = -1;
        for (int index = 0; index < currentGame.players().size(); index++) {
            if (currentGame.players().get(index).id() == playerId) {
                playerIndex = index;
                break;
            }
        }
        if (playerIndex < 0) {
            throw new IllegalArgumentException("Player is not part of this game.");
        }
        if (!currentGame.turnOrder().rolls().isEmpty()) {
            throw new IllegalStateException(
                    "movePlayer is a deterministic setup/Issue #11 movement primitive; "
                            + "use rollForTurn after initial turn-order rolls begin.");
        }

        Player player = currentGame.players().get(playerIndex);
        if (player.inPygame()) {
            throw new IllegalStateException("A player in Pygame cannot move before being released.");
        }

        BoardMovement movement = board.move(player.position(), movementDistance);
        BoardSpaceType landedType = board.spaceAt(movement.destination()).type();
        boolean sentToPygame = landedType == BoardSpaceType.GO_TO_PYGAME;
        BoardPosition finalPosition = sentToPygame
                ? board.positionOf("corner-sw")
                : movement.destination();
        boolean goSalaryAwarded = movement.passedGo() && !sentToPygame;
        int updatedBalance = goSalaryAwarded
                ? Math.addExact(player.balance(), 200)
                : player.balance();
        Player movedPlayer = new Player(
                player.id(),
                player.name(),
                player.piece(),
                updatedBalance,
                finalPosition,
                sentToPygame);

        List<Player> players = new ArrayList<>(currentGame.players());
        players.set(playerIndex, movedPlayer);
        currentGame = new GameState(players, currentGame.turnOrder(), currentGame.progress());

        return new MovementResult(
                currentGame,
                movement.destination(),
                finalPosition,
                goSalaryAwarded,
                sentToPygame,
                sentToPygame,
                goSalaryAwarded
                        ? List.of(new FinancialTransaction(
                                TransactionParty.bank(),
                                TransactionParty.player(playerId),
                                GO_SALARY,
                                FinancialTransaction.Reason.GO_SALARY))
                        : List.of());
    }

    public TurnActionResult offerTrade(
            int proposerId,
            int receiverId,
            List<String> propertySpaceIds,
            int moneyProposerPays,
            int moneyReceiverPays,
            String proposerCardDeck,
            String receiverCardDeck) {
        HeldGoOutOfPygameCard proposerCard = proposerCardDeck == null
                ? null
                : heldCardForDeck(proposerId, proposerCardDeck);
        HeldGoOutOfPygameCard receiverCard = receiverCardDeck == null
                ? null
                : heldCardForDeck(receiverId, receiverCardDeck);
        return offerTradeWithCards(
                proposerId,
                receiverId,
                propertySpaceIds,
                moneyProposerPays,
                moneyReceiverPays,
                proposerCard,
                receiverCard);
    }

    /**
     * Core trade offer. Properties must be owned by the proposer and must have
     * no buildings; either player may offer a retained Get Out of Pygame Free
     * card; both players must be able to cover their cash outflows and any 10%
     * mortgage interest on properties they receive. The trade is stored as the
     * pending trade and is applied only on acceptance.
     */
    public TurnActionResult offerTradeWithCards(
            int proposerId,
            int receiverId,
            List<String> propertySpaceIds,
            int moneyProposerPays,
            int moneyReceiverPays,
            HeldGoOutOfPygameCard proposerCard,
            HeldGoOutOfPygameCard receiverCard) {
        requireCurrentGame();
        if (currentGame.pendingTrade() != null) {
            throw new GameActionException("TRADE_IN_PROGRESS", "Another trade is already pending.");
        }
        GameProgress progress = currentGame.progress();
        if (progress.pendingLanding() != null
                || progress.pendingPygameBail() != null
                || progress.pendingAuction() != null) {
            throw new GameActionException("PENDING_ACTION", "Resolve the current pending action before trading.");
        }
        if (isGameOver()) {
            throw new GameActionException("GAME_OVER", "The game is over.");
        }
        Player proposer = playerById(proposerId);
        Player receiver = playerById(receiverId);
        if (proposerId == receiverId) {
            throw new GameActionException("INVALID_TRADE", "A player cannot trade with themselves.");
        }
        if (currentGame.eliminatedPlayerIds().contains(proposerId)
                || currentGame.eliminatedPlayerIds().contains(receiverId)) {
            throw new GameActionException("PLAYER_ELIMINATED", "Eliminated players cannot trade.");
        }

        PropertyRegistry registry = currentGame.propertyRegistry();
        List<String> properties = new ArrayList<>();
        for (String spaceId : propertySpaceIds) {
            if (properties.contains(spaceId)) {
                throw new GameActionException("DUPLICATE_PROPERTY", "A property cannot be offered twice.");
            }
            PropertyState state = registry.stateFor(spaceId);
            if (state.ownerId() != proposerId) {
                throw new GameActionException("NOT_OWNER", "You can only offer properties you own.");
            }
            if (state.computers() > 0 || state.servers() > 0) {
                throw new GameActionException("BUILDINGS_PRESENT", "Sell buildings before trading a property.");
            }
            properties.add(spaceId);
        }

        if (proposerCard != null
                && !heldCardsFor(currentGame.heldGoOutOfPygameCards(), proposerId).contains(proposerCard)) {
            throw new GameActionException("NO_HELD_CARD", "The proposer does not hold the offered card.");
        }
        if (receiverCard != null
                && !heldCardsFor(currentGame.heldGoOutOfPygameCards(), receiverId).contains(receiverCard)) {
            throw new GameActionException("NO_HELD_CARD", "The receiver does not hold the offered card.");
        }

        int totalInterest = 0;
        for (String spaceId : properties) {
            PropertyState state = registry.stateFor(spaceId);
            if (state.isMortgaged()) {
                totalInterest += Math.round(registry.dataFor(spaceId).mortgageValue() * 0.10f);
            }
        }
        int proposerOutflow = moneyProposerPays - moneyReceiverPays;
        int receiverOutflow = moneyReceiverPays - moneyProposerPays + totalInterest;
        if (proposerOutflow > proposer.balance()) {
            throw new GameActionException("INSUFFICIENT_FUNDS", "The proposer cannot afford the trade.");
        }
        if (receiverOutflow > receiver.balance()) {
            throw new GameActionException("INSUFFICIENT_FUNDS", "The receiver cannot afford the trade.");
        }

        PendingTrade trade = new PendingTrade(
                java.util.UUID.randomUUID().toString(),
                proposerId,
                receiverId,
                List.copyOf(properties),
                moneyProposerPays,
                moneyReceiverPays,
                proposerCard,
                receiverCard,
                progress.turnNumber());
        GameState next = new GameState(
                currentGame.players(),
                currentGame.turnOrder(),
                progress,
                registry,
                currentGame.chanceDeck(),
                currentGame.communityChestDeck(),
                currentGame.bankBalance(),
                currentGame.eliminatedPlayerIds(),
                currentGame.heldGoOutOfPygameCards(),
                trade);
        currentGame = next;
        return new TurnActionResult(next, null, "TRADE_PROPOSED", false, false, false, List.of());
    }

    private HeldGoOutOfPygameCard heldCardForDeck(int playerId, String deck) {
        for (HeldGoOutOfPygameCard held : heldCardsFor(currentGame.heldGoOutOfPygameCards(), playerId)) {
            if (held.deck().equals(deck)) {
                return held;
            }
        }
        throw new GameActionException(
                "NO_HELD_CARD",
                "The player does not hold a Get Out of Pygame Free card from deck " + deck + ".");
    }

    /**
     * Accepts a pending trade and applies all property, cash, and card transfers
     * atomically. The receiver pays the 10% mortgage interest on any mortgaged
     * property received, and both players must still be able to cover their
     * outflows. The turn is not consumed by a trade.
     */
    public TurnActionResult acceptTrade(String tradeId, int playerId) {
        requireCurrentGame();
        PendingTrade trade = currentGame.pendingTrade();
        if (trade == null) {
            throw new GameActionException("NO_PENDING_TRADE", "There is no pending trade.");
        }
        if (!trade.tradeId().equals(tradeId)) {
            throw new GameActionException("INVALID_TRADE", "That trade is no longer pending.");
        }
        if (playerId != trade.proposerId() && playerId != trade.receiverId()) {
            throw new GameActionException("NOT_INVOLVED", "Only the traders can accept this trade.");
        }
        if (currentGame.eliminatedPlayerIds().contains(playerId)) {
            throw new GameActionException("PLAYER_ELIMINATED", "Eliminated players cannot trade.");
        }
        GameProgress progress = currentGame.progress();
        if (progress.pendingLanding() != null
                || progress.pendingPygameBail() != null
                || progress.pendingAuction() != null) {
            throw new GameActionException("PENDING_ACTION", "Resolve the current pending action before trading.");
        }
        if (isGameOver()) {
            throw new GameActionException("GAME_OVER", "The game is over.");
        }
        return applyTrade(trade);
    }

    /**
     * Rejects a pending trade, clearing it without changing any assets.
     */
    public TurnActionResult rejectTrade(String tradeId, int playerId) {
        return resolveTradeDecision(tradeId, playerId, "TRADE_REJECTED");
    }

    /**
     * Cancels a pending trade, clearing it without changing any assets.
     */
    public TurnActionResult cancelTrade(String tradeId, int playerId) {
        return resolveTradeDecision(tradeId, playerId, "TRADE_CANCELED");
    }

    private TurnActionResult resolveTradeDecision(String tradeId, int playerId, String outcome) {
        requireCurrentGame();
        PendingTrade trade = currentGame.pendingTrade();
        if (trade == null) {
            throw new GameActionException("NO_PENDING_TRADE", "There is no pending trade.");
        }
        if (!trade.tradeId().equals(tradeId)) {
            throw new GameActionException("INVALID_TRADE", "That trade is no longer pending.");
        }
        if (playerId != trade.proposerId() && playerId != trade.receiverId()) {
            throw new GameActionException("NOT_INVOLVED", "Only the traders can reject or cancel this trade.");
        }
        GameState next = new GameState(
                currentGame.players(),
                currentGame.turnOrder(),
                currentGame.progress(),
                currentGame.propertyRegistry(),
                currentGame.chanceDeck(),
                currentGame.communityChestDeck(),
                currentGame.bankBalance(),
                currentGame.eliminatedPlayerIds(),
                currentGame.heldGoOutOfPygameCards(),
                null);
        currentGame = next;
        return new TurnActionResult(next, null, outcome, false, false, false, List.of());
    }

    private TurnActionResult applyTrade(PendingTrade trade) {
        PropertyRegistry registry = currentGame.propertyRegistry();
        int totalInterest = 0;
        for (String spaceId : trade.propertySpaceIds()) {
            PropertyState state = registry.stateFor(spaceId);
            if (state.isMortgaged()) {
                totalInterest += Math.round(registry.dataFor(spaceId).mortgageValue() * 0.10f);
            }
        }

        Player proposer = playerById(trade.proposerId());
        Player receiver = playerById(trade.receiverId());
        int proposerOutflow = trade.moneyProposerPays() - trade.moneyReceiverPays();
        int receiverOutflow = trade.moneyReceiverPays() - trade.moneyProposerPays() + totalInterest;
        if (proposerOutflow > proposer.balance()) {
            throw new GameActionException("INSUFFICIENT_FUNDS", "The proposer cannot afford the trade.");
        }
        if (receiverOutflow > receiver.balance()) {
            throw new GameActionException("INSUFFICIENT_FUNDS", "The receiver cannot afford the trade.");
        }

        for (String spaceId : trade.propertySpaceIds()) {
            PropertyState state = registry.stateFor(spaceId);
            registry = registry.withState(spaceId,
                    new PropertyState(spaceId, trade.receiverId(), 0, 0, state.isMortgaged()));
        }

        Map<Integer, Set<HeldGoOutOfPygameCard>> updatedHeld =
                new HashMap<>(currentGame.heldGoOutOfPygameCards());
        if (trade.proposerCard() != null) {
            updatedHeld = removeHeldCard(updatedHeld, trade.proposerId(), trade.proposerCard());
            updatedHeld = addHeldCard(updatedHeld, trade.receiverId(), trade.proposerCard());
        }
        if (trade.receiverCard() != null) {
            updatedHeld = removeHeldCard(updatedHeld, trade.receiverId(), trade.receiverCard());
            updatedHeld = addHeldCard(updatedHeld, trade.proposerId(), trade.receiverCard());
        }

        Player updatedProposer = copyPlayer(
                proposer,
                proposer.balance() - trade.moneyProposerPays() + trade.moneyReceiverPays(),
                proposer.position(),
                proposer.inPygame());
        Player updatedReceiver = copyPlayer(
                receiver,
                receiver.balance() + trade.moneyProposerPays() - trade.moneyReceiverPays() - totalInterest,
                receiver.position(),
                receiver.inPygame());
        List<Player> players = new ArrayList<>(currentGame.players());
        players.set(playerIndex(players, trade.proposerId()), updatedProposer);
        players.set(playerIndex(players, trade.receiverId()), updatedReceiver);

        List<FinancialTransaction> transactions = new ArrayList<>();
        int netCash = trade.moneyProposerPays() - trade.moneyReceiverPays();
        if (netCash != 0) {
            TransactionParty payer = netCash > 0
                    ? TransactionParty.player(trade.proposerId())
                    : TransactionParty.player(trade.receiverId());
            TransactionParty recipient = netCash > 0
                    ? TransactionParty.player(trade.receiverId())
                    : TransactionParty.player(trade.proposerId());
            transactions.add(new FinancialTransaction(
                    payer, recipient, Math.abs(netCash), FinancialTransaction.Reason.PLAYER_PAYMENT));
        }
        if (totalInterest > 0) {
            transactions.add(new FinancialTransaction(
                    TransactionParty.player(trade.receiverId()),
                    TransactionParty.bank(),
                    totalInterest,
                    FinancialTransaction.Reason.MORTGAGE));
        }

        GameState next = new GameState(
                players,
                currentGame.turnOrder(),
                currentGame.progress(),
                registry,
                currentGame.chanceDeck(),
                currentGame.communityChestDeck(),
                currentGame.bankBalance() + totalInterest,
                currentGame.eliminatedPlayerIds(),
                updatedHeld,
                null);
        currentGame = next;
        return new TurnActionResult(next, null, "TRADE_COMPLETE", false, false, false, transactions);
    }

    /**
     * Eliminates an active player who cannot satisfy a debt, transferring their
     * remaining assets to the bank or a creditor. Buildings are liquidated first,
     * mortgaged properties transfer with the 10% new-owner interest to the bank,
     * retained Get Out of Pygame Free cards transfer to the creditor, and all
     * remaining cash goes to the creditor (or the bank). The eliminated player is
     * skipped in the turn order and the game ends when one active player remains.
     */
    public TurnActionResult eliminatePlayer(int playerId, Integer creditorId) {
        requireCurrentGame();
        if (currentGame.eliminatedPlayerIds().contains(playerId)) {
            throw new GameActionException("PLAYER_ELIMINATED", "Player " + playerId + " is already eliminated.");
        }
        if (creditorId != null) {
            if (creditorId == playerId) {
                throw new GameActionException("INVALID_CREDITOR", "A player cannot be their own creditor.");
            }
            if (currentGame.eliminatedPlayerIds().contains(creditorId)) {
                throw new GameActionException("INVALID_CREDITOR", "The creditor is eliminated.");
            }
            boolean exists = currentGame.players().stream().anyMatch(p -> p.id() == creditorId);
            if (!exists) {
                throw new GameActionException("INVALID_CREDITOR", "The creditor is not a player in this game.");
            }
        }

        TurnActionResult bankruptcy = executeBankruptcy(playerId, creditorId, null, "BANKRUPTCY");
        long activePlayers = bankruptcy.gameState().players().stream()
                .filter(player -> !bankruptcy.gameState().eliminatedPlayerIds().contains(player.id()))
                .count();
        String outcome = activePlayers <= 1 ? "GAME_OVER" : "PLAYER_ELIMINATED";
        return new TurnActionResult(
                bankruptcy.gameState(),
                null,
                outcome,
                false,
                false,
                false,
                bankruptcy.transactions());
    }

    /**
     * Core bankruptcy transfer. Buildings are sold back to the bank at half cost,
     * mortgaged properties transfer to the creditor with the 10% new-owner interest
     * (or to the bank unmortgaged), retained GO-PY-FREE cards transfer to the
     * creditor or return to their decks, and all remaining cash goes to the
     * creditor or the bank. The player is eliminated and the turn advances past
     * eliminated players.
     */
    private TurnActionResult executeBankruptcy(
            int playerId,
            Integer creditorId,
            DiceRoll roll,
            String outcome) {
        Player player = playerById(playerId);
        PropertyRegistry registry = currentGame.propertyRegistry();
        List<FinancialTransaction> transactions = new ArrayList<>();

        LiquidatedBuildings liquidated = liquidateBuildings(playerId, registry, transactions);
        registry = liquidated.registry();
        int buildingProceeds = liquidated.proceeds();

        int totalInterest = 0;
        if (creditorId != null) {
            for (String spaceId : registry.propertiesByOwner(playerId)) {
                PropertyState state = registry.stateFor(spaceId);
                if (!state.mortgaged()) {
                    continue;
                }
                int interest = Math.round(registry.dataFor(spaceId).mortgageValue() * 0.10f);
                if (interest > 0) {
                    totalInterest += interest;
                }
            }
            Player creditor = playerById(creditorId);
            int cashToTransfer = player.balance() + buildingProceeds;
            if (creditor.balance() + cashToTransfer - totalInterest < 0) {
                throw new GameActionException(
                        "INSUFFICIENT_FUNDS",
                        "The creditor cannot cover the mortgage interest on the transferred properties.");
            }
        }

        for (String spaceId : registry.propertiesByOwner(playerId)) {
            PropertyState state = registry.stateFor(spaceId);
            if (state.mortgaged() && creditorId != null) {
                registry = registry.withState(spaceId, state.withOwner(creditorId));
            } else if (state.mortgaged()) {
                registry = registry.withState(spaceId,
                        new PropertyState(spaceId, PropertyState.BANK_OWNER, 0, 0, false));
            } else {
                Integer newOwner = creditorId != null ? creditorId : PropertyState.BANK_OWNER;
                registry = registry.withState(spaceId,
                        new PropertyState(spaceId, newOwner, 0, 0, false));
            }
        }

        int cashToTransfer = player.balance() + buildingProceeds;
        int bankAfter = currentGame.bankBalance()
                - buildingProceeds
                + (creditorId == null ? cashToTransfer : 0)
                + (creditorId != null ? totalInterest : 0);

        List<Player> players = new ArrayList<>(currentGame.players());
        for (int i = 0; i < players.size(); i++) {
            Player current = players.get(i);
            if (current.id() == playerId) {
                players.set(i, copyPlayer(current, 0, BoardPosition.PYGAME, false));
            } else if (creditorId != null && current.id() == creditorId) {
                players.set(i, copyPlayer(
                        current,
                        current.balance() + cashToTransfer - totalInterest,
                        current.position(),
                        current.inPygame()));
            }
        }

        if (cashToTransfer > 0) {
            TransactionParty recipient = creditorId != null
                    ? TransactionParty.player(creditorId)
                    : TransactionParty.bank();
            transactions.add(new FinancialTransaction(
                    TransactionParty.player(playerId), recipient, cashToTransfer,
                    FinancialTransaction.Reason.BANKRUPTCY));
        }
        if (creditorId != null && totalInterest > 0) {
            transactions.add(new FinancialTransaction(
                    TransactionParty.player(creditorId), TransactionParty.bank(), totalInterest,
                    FinancialTransaction.Reason.MORTGAGE));
        }

        Map<Integer, Set<HeldGoOutOfPygameCard>> updatedHeld =
                new HashMap<>(currentGame.heldGoOutOfPygameCards());
        CardDeck chance = currentGame.chanceDeck();
        CardDeck community = currentGame.communityChestDeck();
        Set<HeldGoOutOfPygameCard> held = updatedHeld.get(playerId);
        if (held != null) {
            if (creditorId != null) {
                Set<HeldGoOutOfPygameCard> creditorCards =
                        new HashSet<>(updatedHeld.getOrDefault(creditorId, Set.of()));
                creditorCards.addAll(held);
                updatedHeld.put(creditorId, Set.copyOf(creditorCards));
            } else {
                for (HeldGoOutOfPygameCard card : held) {
                    if (HeldGoOutOfPygameCard.RENO.equals(card.deck())) {
                        chance = chance.withCardReturned(card.card());
                    } else {
                        community = community.withCardReturned(card.card());
                    }
                }
                updatedHeld.remove(playerId);
            }
        }

        return finishBankruptcy(
                playerId, roll, outcome, registry, players, bankAfter,
                chance, community, updatedHeld, transactions);
    }

    private TurnActionResult finishBankruptcy(
            int playerId,
            DiceRoll roll,
            String outcome,
            PropertyRegistry registry,
            List<Player> players,
            int bankAfter,
            CardDeck chance,
            CardDeck community,
            Map<Integer, Set<HeldGoOutOfPygameCard>> updatedHeld,
            List<FinancialTransaction> transactions) {
        Set<Integer> eliminated = new HashSet<>(currentGame.eliminatedPlayerIds());
        eliminated.add(playerId);

        GameProgress progress = currentGame.progress();
        int size = progress.playerOrder().size();
        int nextIndex = (progress.activePlayerIndex() + 1) % size;
        while (eliminated.contains(progress.playerOrder().get(nextIndex))) {
            nextIndex = (nextIndex + 1) % size;
        }
        Map<Integer, Integer> pygameTurns = new HashMap<>(progress.pygameTurns());
        pygameTurns.put(playerId, 0);
        GameProgress next = new GameProgress(
                progress.playerOrder(),
                nextIndex,
                Math.addExact(progress.turnNumber(), 1),
                0,
                pygameTurns,
                null,
                null,
                null,
                Set.of());

        currentGame = new GameState(
                players,
                currentGame.turnOrder(),
                next,
                registry,
                chance,
                community,
                bankAfter,
                eliminated,
                updatedHeld);

        long activePlayers = currentGame.players().stream()
                .filter(candidate -> !eliminated.contains(candidate.id()))
                .count();
        return new TurnActionResult(
                currentGame, roll, outcome, false, false, activePlayers <= 1, transactions);
    }

    private record LiquidatedBuildings(PropertyRegistry registry, int proceeds) {
    }

    private LiquidatedBuildings liquidateBuildings(
            int playerId,
            PropertyRegistry registry,
            List<FinancialTransaction> transactions) {
        int proceeds = 0;
        for (String spaceId : registry.propertiesByOwner(playerId)) {
            PropertyState state = registry.stateFor(spaceId);
            int computers = state.computers();
            int servers = state.servers();
            if (computers == 0 && servers == 0) {
                continue;
            }
            PropertyData data = registry.dataFor(spaceId);
            if (computers > 0) {
                int amount = Math.round(data.computerCost() * 0.5f) * computers;
                if (amount > 0) {
                    transactions.add(new FinancialTransaction(
                            TransactionParty.bank(),
                            TransactionParty.player(playerId),
                            amount,
                            FinancialTransaction.Reason.COMPUTER_SOLD));
                    proceeds += amount;
                }
            }
            if (servers > 0) {
                int amount = Math.round(data.serverCost() * 0.5f) * servers;
                if (amount > 0) {
                    transactions.add(new FinancialTransaction(
                            TransactionParty.bank(),
                            TransactionParty.player(playerId),
                            amount,
                            FinancialTransaction.Reason.SERVER_SOLD));
                    proceeds += amount;
                }
            }
            registry = registry.withState(spaceId,
                    new PropertyState(spaceId, state.ownerId(), 0, 0, state.mortgaged()));
        }
        return new LiquidatedBuildings(registry, proceeds);
    }

    /**
     * Returns true if the game has ended (only one active player remains).
     */
    public boolean isGameOver() {
        if (currentGame == null) {
            return false;
        }
        Set<Integer> eliminated = currentGame.eliminatedPlayerIds();
        long activeCount = currentGame.players().stream()
                .map(Player::id)
                .filter(id -> !eliminated.contains(id))
                .count();
        return activeCount <= 1;
    }

    /**
     * Returns the ID of the winning player, or null if the game is not over.
     */
    public Integer getWinner() {
        if (!isGameOver()) {
            return null;
        }
        return currentGame.players().stream()
                .map(Player::id)
                .filter(id -> !currentGame.eliminatedPlayerIds().contains(id))
                .findFirst()
                .orElse(null);
    }
}
