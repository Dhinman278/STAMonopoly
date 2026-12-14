package com.stamonopoly.backend.engine;

import com.stamonopoly.backend.domain.Board;
import com.stamonopoly.backend.domain.BoardMovement;
import com.stamonopoly.backend.domain.BoardPosition;
import com.stamonopoly.backend.domain.BoardSpaceType;
import com.stamonopoly.backend.domain.DiceRoll;
import com.stamonopoly.backend.domain.GamePiece;
import com.stamonopoly.backend.domain.GameState;
import com.stamonopoly.backend.domain.PieceInventory;
import com.stamonopoly.backend.domain.Player;
import com.stamonopoly.backend.domain.PlayerSetup;
import com.stamonopoly.backend.domain.TurnOrder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntSupplier;

public final class GameEngine {
    private static final int MIN_PLAYERS = 2;
    private static final int MAX_PLAYERS = 6;
    private static final int STARTING_BALANCE = 1_500;
    private static final int DIE_MINIMUM = 1;
    private static final int DIE_MAXIMUM_EXCLUSIVE = 7;

    private final IntSupplier dieValueSource;
    private final Board board = Board.standard();
    private GameState currentGame;

    public GameEngine() {
        this(() -> ThreadLocalRandom.current().nextInt(DIE_MINIMUM, DIE_MAXIMUM_EXCLUSIVE));
    }

    public GameEngine(IntSupplier dieValueSource) {
        this.dieValueSource = Objects.requireNonNull(dieValueSource, "dieValueSource must not be null");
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
                    STARTING_BALANCE,
                    BoardPosition.GO));
            playerIds.add(playerId);
        }

        currentGame = new GameState(players, new TurnOrder(playerIds, Map.of()));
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
        currentGame = new GameState(players, currentGame.turnOrder());

        return new MovementResult(
                currentGame,
                movement.destination(),
                finalPosition,
                goSalaryAwarded,
                sentToPygame,
                sentToPygame);
    }
}
