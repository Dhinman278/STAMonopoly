package com.stamonopoly.backend.engine;

public final class GameActionException extends IllegalStateException {
    private final String code;

    public GameActionException(String code, String message) {
        super(message);
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Action error code must not be blank.");
        }
        this.code = code.strip();
    }

    public String code() {
        return code;
    }
}
