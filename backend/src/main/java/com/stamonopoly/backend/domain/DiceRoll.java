package com.stamonopoly.backend.domain;

public record DiceRoll(int firstDie, int secondDie, int total) {
    private static final int MIN_DIE_VALUE = 1;
    private static final int MAX_DIE_VALUE = 6;

    public DiceRoll(int firstDie, int secondDie) {
        this(firstDie, secondDie, firstDie + secondDie);
    }

    public DiceRoll {
        if (!isValidDie(firstDie) || !isValidDie(secondDie)) {
            throw new IllegalArgumentException("Each die must have a value from 1 through 6.");
        }
        if (total != firstDie + secondDie) {
            throw new IllegalArgumentException("Dice total must equal the sum of both dice.");
        }
    }

    private static boolean isValidDie(int value) {
        return value >= MIN_DIE_VALUE && value <= MAX_DIE_VALUE;
    }
}
