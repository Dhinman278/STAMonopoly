package com.stamonopoly.backend.domain;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class PieceInventory {
    private static final PieceInventory APPROVED = new PieceInventory(Map.ofEntries(
            Map.entry(new GamePiece("mouse"), "Mouse"),
            Map.entry(new GamePiece("keyboard"), "Keyboard"),
            Map.entry(new GamePiece("speaker"), "Speaker"),
            Map.entry(new GamePiece("headphones"), "Headphones"),
            Map.entry(new GamePiece("usb_stick"), "USB Stick"),
            Map.entry(new GamePiece("controller"), "Controller")));

    private final Map<GamePiece, String> displayNames;

    private PieceInventory(Map<GamePiece, String> displayNames) {
        this.displayNames = Map.copyOf(displayNames);
    }

    public static PieceInventory approved() {
        return APPROVED;
    }

    public Set<GamePiece> pieces() {
        return displayNames.keySet();
    }

    public boolean contains(GamePiece piece) {
        return displayNames.containsKey(piece);
    }

    public Optional<String> displayName(GamePiece piece) {
        return Optional.ofNullable(displayNames.get(piece));
    }
}
