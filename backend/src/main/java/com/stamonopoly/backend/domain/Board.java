package com.stamonopoly.backend.domain;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class Board {
    public static final int MIN_MOVEMENT_DISTANCE = 2;
    public static final int MAX_MOVEMENT_DISTANCE = 12;

    private static final Board STANDARD = new Board(List.of(
            new BoardSpace("corner-se", "GO", BoardSpaceType.GO),
            new BoardSpace("south-01", "Coffee Clicker w/ Friends", BoardSpaceType.PROPERTY),
            new BoardSpace("south-02", "BUSTAMANTE", BoardSpaceType.COMMUNITY_CHEST),
            new BoardSpace("south-03", "Stock Image Coffee Clicker", BoardSpaceType.PROPERTY),
            new BoardSpace("south-04", "SYN-TAX", BoardSpaceType.TAX),
            new BoardSpace("south-05", "SPRINT ONE", BoardSpaceType.RAILROAD),
            new BoardSpace("south-06", "Rebooted Coffee Clicker", BoardSpaceType.PROPERTY),
            new BoardSpace("south-07", "RENO", BoardSpaceType.CHANCE),
            new BoardSpace("south-08", "Kivy Clicker", BoardSpaceType.PROPERTY),
            new BoardSpace("south-09", "Coffee Clicker Reloaded", BoardSpaceType.PROPERTY),
            new BoardSpace("corner-sw", "Just Visiting", BoardSpaceType.JUST_VISITING),
            new BoardSpace("west-09", "Josh's Coffee Shop", BoardSpaceType.PROPERTY),
            new BoardSpace("west-08", "Github Desktop", BoardSpaceType.UTILITY),
            new BoardSpace("west-07", "Thought Clicker", BoardSpaceType.PROPERTY),
            new BoardSpace("west-06", "Injury History App", BoardSpaceType.PROPERTY),
            new BoardSpace("west-05", "SPRINT TWO", BoardSpaceType.RAILROAD),
            new BoardSpace("west-04", "Duck Clicker", BoardSpaceType.PROPERTY),
            new BoardSpace("west-03", "BUSTAMANTE", BoardSpaceType.COMMUNITY_CHEST),
            new BoardSpace("west-02", "Kiddie Crawler", BoardSpaceType.PROPERTY),
            new BoardSpace("west-01", "Carnivore Candyland", BoardSpaceType.PROPERTY),
            new BoardSpace("corner-nw", "BREAK TIME", BoardSpaceType.FREE_PARKING),
            new BoardSpace("north-01", "Candyland: The Reckoning", BoardSpaceType.PROPERTY),
            new BoardSpace("north-02", "RENO", BoardSpaceType.CHANCE),
            new BoardSpace("north-03", "Sound Breaker", BoardSpaceType.PROPERTY),
            new BoardSpace("north-04", "Dark Candyland", BoardSpaceType.PROPERTY),
            new BoardSpace("north-05", "SPRINT THREE", BoardSpaceType.RAILROAD),
            new BoardSpace("north-06", "SKAM RPG", BoardSpaceType.PROPERTY),
            new BoardSpace("north-07", "Chicken Land", BoardSpaceType.PROPERTY),
            new BoardSpace("north-08", "VISUAL STUDIO CODE", BoardSpaceType.UTILITY),
            new BoardSpace("north-09", "Pizza Clicker", BoardSpaceType.PROPERTY),
            new BoardSpace("corner-ne", "Go to Pygame", BoardSpaceType.GO_TO_PYGAME),
            new BoardSpace("east-01", "President Clicker", BoardSpaceType.PROPERTY),
            new BoardSpace("east-02", "Monopoly Clicker", BoardSpaceType.PROPERTY),
            new BoardSpace("east-03", "BUSTAMANTE", BoardSpaceType.COMMUNITY_CHEST),
            new BoardSpace("east-04", "AI Pizza Adventure", BoardSpaceType.PROPERTY),
            new BoardSpace("east-05", "SPRINT FOUR", BoardSpaceType.RAILROAD),
            new BoardSpace("east-06", "RENO", BoardSpaceType.CHANCE),
            new BoardSpace("east-07", "Oregon Trail Clicker", BoardSpaceType.PROPERTY),
            new BoardSpace("east-08", "FRANKLIN TAX", BoardSpaceType.TAX),
            new BoardSpace("east-09", "Random Tuesday", BoardSpaceType.PROPERTY)));

    private final List<BoardSpace> spaces;
    private final Map<String, BoardPosition> positionsById;

    private Board(List<BoardSpace> spaces) {
        this.spaces = List.copyOf(spaces);
        if (this.spaces.size() != BoardPosition.BOARD_SIZE) {
            throw new IllegalArgumentException("The board must contain exactly 40 spaces.");
        }

        Set<String> ids = new HashSet<>();
        Map<String, BoardPosition> positions = new HashMap<>();
        for (int index = 0; index < this.spaces.size(); index++) {
            String id = this.spaces.get(index).id();
            if (!ids.add(id)) {
                throw new IllegalArgumentException("Board-space IDs must be unique.");
            }
            positions.put(id, new BoardPosition(index));
        }
        if (this.spaces.get(0).type() != BoardSpaceType.GO) {
            throw new IllegalArgumentException("GO must be the first board space.");
        }
        this.positionsById = Map.copyOf(positions);
    }

    public static Board standard() {
        return STANDARD;
    }

    public List<BoardSpace> spaces() {
        return spaces;
    }

    public BoardSpace spaceAt(BoardPosition position) {
        Objects.requireNonNull(position, "position must not be null");
        return spaces.get(position.index());
    }

    public BoardPosition positionOf(String id) {
        BoardPosition position = positionsById.get(id);
        if (position == null) {
            throw new IllegalArgumentException("Unknown board-space ID: " + id);
        }
        return position;
    }

    public BoardMovement move(BoardPosition start, int movementDistance) {
        Objects.requireNonNull(start, "start must not be null");
        if (movementDistance < MIN_MOVEMENT_DISTANCE || movementDistance > MAX_MOVEMENT_DISTANCE) {
            throw new IllegalArgumentException("Movement distance must be between 2 and 12.");
        }

        int unwrappedIndex = start.index() + movementDistance;
        int destinationIndex = unwrappedIndex % spaces.size();
        return new BoardMovement(new BoardPosition(destinationIndex), unwrappedIndex >= spaces.size());
    }
}
