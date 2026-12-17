package com.stamonopoly.backend.domain;

import java.util.List;
import java.util.Objects;

/**
 * A proposed trade between two players. The proposer offers the listed
 * properties, cash, and/or a retained Get Out of Pygame Free card; the receiver
 * offers their own cash and/or card. A trade is complete only when both players
 * accept and all transfers are applied atomically.
 */
public record PendingTrade(
        String tradeId,
        int proposerId,
        int receiverId,
        List<String> propertySpaceIds,
        int moneyProposerPays,
        int moneyReceiverPays,
        HeldGoOutOfPygameCard proposerCard,
        HeldGoOutOfPygameCard receiverCard,
        int createdTurnNumber) {

    public PendingTrade {
        Objects.requireNonNull(tradeId, "tradeId must not be null");
        if (proposerId == receiverId) {
            throw new IllegalArgumentException("A player cannot trade with themselves.");
        }
        propertySpaceIds = List.copyOf(propertySpaceIds);
        if (moneyProposerPays < 0 || moneyReceiverPays < 0) {
            throw new IllegalArgumentException("Trade amounts cannot be negative.");
        }
        if (propertySpaceIds.isEmpty()
                && moneyProposerPays == 0
                && moneyReceiverPays == 0
                && proposerCard == null
                && receiverCard == null) {
            throw new IllegalArgumentException("A trade must include at least one property, cash, or card.");
        }
        if (proposerCard != null && receiverCard != null
                && proposerCard.card().id() == receiverCard.card().id()
                && proposerCard.deck().equals(receiverCard.deck())) {
            throw new IllegalArgumentException("The same card cannot be offered by both players.");
        }
    }

    public boolean includesProperty(String spaceId) {
        return propertySpaceIds.contains(spaceId);
    }
}