package com.stamonopoly.backend.domain;

public record BoardPosition(int index) {
    public static final int BOARD_SIZE = 40;
    public static final BoardPosition GO = new BoardPosition(0);
    public static final BoardPosition PYGAME = new BoardPosition(10);

    public BoardPosition {
        if (index < 0 || index >= BOARD_SIZE) {
            throw new IllegalArgumentException("Board position must be between 0 and 39.");
        }
    }
}
