package com.stamonopoly.backend.domain;

import java.util.Objects;

public record PropertyState(
        String spaceId,
        Integer ownerId,
        int computers,
        int servers,
        boolean mortgaged) {

    /** The Bank owns properties with this ID; player IDs are positive. */
    public static final int BANK_OWNER = 0;

    public PropertyState {
        Objects.requireNonNull(spaceId, "spaceId must not be null");
        if (computers < 0 || computers > 4) {
            throw new IllegalArgumentException("Computer count must be between 0 and 4.");
        }
        if (servers < 0 || servers > 1) {
            throw new IllegalArgumentException("Server count must be 0 or 1.");
        }
        if (servers == 1 && computers != 0) {
            throw new IllegalArgumentException("A server replaces four computers and cannot coexist with them.");
        }
        if (ownerId != null && ownerId < BANK_OWNER) {
            throw new IllegalArgumentException("Owner ID must be zero (Bank) or positive.");
        }
        if (mortgaged && (computers > 0 || servers > 0)) {
            throw new IllegalArgumentException("A mortgaged property cannot have buildings.");
        }
    }

    public PropertyState withOwner(int ownerId) {
        return new PropertyState(spaceId, ownerId, computers, servers, mortgaged);
    }

    public PropertyState unowned() {
        return new PropertyState(spaceId, null, computers, servers, mortgaged);
    }

    public PropertyState withComputer() {
        return new PropertyState(spaceId, ownerId, computers + 1, servers, mortgaged);
    }

    public PropertyState withServer() {
        return new PropertyState(spaceId, ownerId, 0, 1, mortgaged);
    }

    public PropertyState withoutServer() {
        return new PropertyState(spaceId, ownerId, 4, 0, mortgaged);
    }

    public PropertyState withMortgaged(boolean mortgaged) {
        return new PropertyState(spaceId, ownerId, computers, servers, mortgaged);
    }

    public boolean isOwned() {
        return ownerId != null;
    }

    public boolean isBankOwned() {
        return ownerId != null && ownerId == BANK_OWNER;
    }

    public boolean isMortgaged() {
        return mortgaged;
    }
}
