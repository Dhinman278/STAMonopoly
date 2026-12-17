package com.stamonopoly.backend.domain;

import java.util.Objects;

/**
 * A Get Out of Pygame Free card held by a player, together with the deck it
 * originally came from so it can be returned there when used.
 */
public record HeldGoOutOfPygameCard(Card card, String deck) {
    public static final String RENO = "RENO";
    public static final String BUSTAMANTE = "BUSTAMANTE";

    public HeldGoOutOfPygameCard {
        Objects.requireNonNull(card, "card must not be null");
        Objects.requireNonNull(deck, "deck must not be null");
        if (!card.retainable()) {
            throw new IllegalArgumentException("Only retainable cards can be held.");
        }
        if (!(RENO.equals(deck) || BUSTAMANTE.equals(deck))) {
            throw new IllegalArgumentException("Unknown Get Out of Pygame deck: " + deck);
        }
    }
}