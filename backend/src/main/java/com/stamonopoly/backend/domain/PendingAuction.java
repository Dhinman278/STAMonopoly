package com.stamonopoly.backend.domain;

import java.util.Objects;
import java.util.Set;

/**
 * An active property auction. Every active player must either bid or drop once.
 * The first bid starts at $1; later bids must raise the current bid. If every
 * player drops without a bid, the last player to drop wins for $1.
 */
public record PendingAuction(
        String spaceId,
        int landerPlayerId,
        DiceRoll landingRoll,
        int startingBid,
        int currentBid,
        Integer highestBidderId,
        Integer lastDropperId,
        Set<Integer> actedPlayerIds,
        Set<Integer> requiredPlayerIds,
        String reason) {

    public PendingAuction {
        Objects.requireNonNull(spaceId, "spaceId must not be null");
        Objects.requireNonNull(landingRoll, "landingRoll must not be null");
        Objects.requireNonNull(actedPlayerIds, "actedPlayerIds must not be null");
        Objects.requireNonNull(requiredPlayerIds, "requiredPlayerIds must not be null");
        if (startingBid < 1) {
            throw new IllegalArgumentException("Starting bid must be at least $1.");
        }
        if (currentBid < startingBid) {
            throw new IllegalArgumentException("Current bid cannot be below the starting bid.");
        }
        if (requiredPlayerIds.isEmpty()) {
            throw new IllegalArgumentException("An auction needs at least one participant.");
        }
        if (actedPlayerIds.stream().anyMatch(id -> id < 1)) {
            throw new IllegalArgumentException("Auction participant IDs must be positive.");
        }
        if (!requiredPlayerIds.containsAll(actedPlayerIds)) {
            throw new IllegalArgumentException("Only required players can act in an auction.");
        }
        if (highestBidderId != null && !requiredPlayerIds.contains(highestBidderId)) {
            throw new IllegalArgumentException("The high bidder must be a required participant.");
        }
        if (lastDropperId != null && !requiredPlayerIds.contains(lastDropperId)) {
            throw new IllegalArgumentException("The last dropper must be a required participant.");
        }
        actedPlayerIds = Set.copyOf(actedPlayerIds);
        requiredPlayerIds = Set.copyOf(requiredPlayerIds);
    }

    public boolean isComplete() {
        return requiredPlayerIds.containsAll(actedPlayerIds)
                && actedPlayerIds.size() == requiredPlayerIds.size();
    }

    public boolean hasBid() {
        return highestBidderId != null;
    }

    public int winningPrice() {
        return hasBid() ? currentBid : startingBid;
    }

    public Integer winningBidderId() {
        return hasBid() ? highestBidderId : lastDropperId;
    }
}