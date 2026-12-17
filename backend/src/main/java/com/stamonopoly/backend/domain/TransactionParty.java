package com.stamonopoly.backend.domain;

import java.util.Objects;

public record TransactionParty(Kind kind, Integer playerId) {
    public TransactionParty {
        Objects.requireNonNull(kind, "transaction party kind must not be null");
        if (kind == Kind.BANK && playerId != null) {
            throw new IllegalArgumentException("Bank transaction party must not have a player ID.");
        }
        if (kind == Kind.PLAYER && (playerId == null || playerId < 1)) {
            throw new IllegalArgumentException("Player transaction party needs a positive player ID.");
        }
    }

    public static TransactionParty bank() {
        return new TransactionParty(Kind.BANK, null);
    }

    public static TransactionParty player(int playerId) {
        return new TransactionParty(Kind.PLAYER, playerId);
    }

    public enum Kind {
        BANK,
        PLAYER
    }
}
