package com.stamonopoly.backend.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class CardDeck {
    private final List<Card> cards;
    private final List<Card> discardPile;
    private final boolean retainableCards;

    private CardDeck(List<Card> cards, List<Card> discardPile, boolean retainableCards) {
        this.cards = new ArrayList<>(cards);
        this.discardPile = new ArrayList<>(discardPile);
        this.retainableCards = retainableCards;
    }

    public static CardDeck chanceDeck() {
        List<Card> cards = new ArrayList<>();
        cards.add(new Card(1, "Advance to Random Tuesday.", CardEffect.ADVANCE_TO, 39, 0, null, false));
        cards.add(new Card(2, "Advance to GO. Collect $200.", CardEffect.ADVANCE_TO_GO, 0, 0, null, false));
        cards.add(new Card(3, "Advance to Dark Candyland. If you pass GO, collect $200.",
                CardEffect.ADVANCE_TO, 24, 0, null, false));
        cards.add(new Card(4, "Advance to Josh's Coffee Shop. If you pass GO, collect $200.",
                CardEffect.ADVANCE_TO, 26, 0, null, false));
        cards.add(new Card(5, "Advance to the nearest Sprint. If unowned, you may buy it; "
                + "otherwise, pay the owner twice the normal rent.",
                CardEffect.ADVANCE_TO_NEAREST_SPRINT, 0, 0, null, false));
        cards.add(new Card(6, "Advance to the furthest Sprint. If unowned, you may buy it; "
                + "otherwise, pay the owner twice the normal rent.",
                CardEffect.ADVANCE_TO_FURTHEST_SPRINT, 0, 0, null, false));
        cards.add(new Card(7, "Advance to the nearest Sprint. If unowned, you may buy it; "
                + "otherwise, pay the owner twice the normal fee.",
                CardEffect.ADVANCE_TO_NEAREST_SPRINT, 0, 0, null, false));
        cards.add(new Card(8, "The terminal outputs $50 to you.", CardEffect.RECEIVE_FROM_BANK, 50, 0, null, false));
        cards.add(new Card(9, "Get out of Pygame free.", CardEffect.GET_OUT_OF_PYGAME_FREE, 0, 0, null, true));
        cards.add(new Card(10, "Go back 3 spaces.", CardEffect.GO_BACK, 3, 0, null, false));
        cards.add(new Card(11, "Go directly to Pygame. Do not pass GO. Do not collect $200.",
                CardEffect.GO_TO_PYGAME, 0, 0, null, false));
        cards.add(new Card(12, "Upgrade your setups: for each computer, pay $25; for each server, pay $100.",
                CardEffect.BUILDING_CHARGE, 25, 100, null, false));
        cards.add(new Card(13, "Raise ValueError. Pay the terminal $15.", CardEffect.PAY_TO_BANK, 15, 0, null, false));
        cards.add(new Card(14, "Take a trip to Sprint One. If you pass GO, collect $200.",
                CardEffect.ADVANCE_TO, 5, 0, null, false));
        cards.add(new Card(15, "Your group is next to present. Pay each player $50.",
                CardEffect.PAY_TO_PLAYERS, 50, 0, null, false));
        cards.add(new Card(16, "You were able to merge without conflicts. Collect $150.",
                CardEffect.RECEIVE_FROM_BANK, 150, 0, null, false));
        return new CardDeck(cards, new ArrayList<>(), true);
    }

    public static CardDeck communityChestDeck() {
        List<Card> cards = new ArrayList<>();
        cards.add(new Card(1, "Advance to GO. Collect $200.", CardEffect.ADVANCE_TO_GO, 0, 0, null, false));
        cards.add(new Card(2, "Hard-coded assignments. Collect $200.", CardEffect.RECEIVE_FROM_BANK, 200, 0, null, false));
        cards.add(new Card(3, "Bought snack at vending kiosk. Pay $50.", CardEffect.PAY_TO_BANK, 50, 0, null, false));
        cards.add(new Card(4, "Test case passed. Collect $50.", CardEffect.RECEIVE_FROM_BANK, 50, 0, null, false));
        cards.add(new Card(5, "Get out of Pygame free.", CardEffect.GET_OUT_OF_PYGAME_FREE, 0, 0, null, true));
        cards.add(new Card(6, "Go directly to Pygame. Do not pass GO. Do not collect $200.",
                CardEffect.GO_TO_PYGAME, 0, 0, null, false));
        cards.add(new Card(7, "Project idea cultivated. Collect $100.", CardEffect.RECEIVE_FROM_BANK, 100, 0, null, false));
        cards.add(new Card(8, "Drafted baby with a plasma cannon. Collect $20.",
                CardEffect.RECEIVE_FROM_BANK, 20, 0, null, false));
        cards.add(new Card(9, "You got the token of appreciation. Collect $10 from each player.",
                CardEffect.RECEIVE_FROM_PLAYERS, 10, 0, null, false));
        cards.add(new Card(10, "If Seth is playing, he must pay you $200; otherwise, collect $25.",
                CardEffect.PLAYER_PAYMENT_CONDITIONAL, 200, 25, "Seth", false));
        cards.add(new Card(11, "Kivy reference. Pay $100.", CardEffect.PAY_TO_BANK, 100, 0, null, false));
        cards.add(new Card(12, "Logic error. Pay $50.", CardEffect.PAY_TO_BANK, 50, 0, null, false));
        cards.add(new Card(13, "Dorian gives you a random snack from his bag. Collect $75 "
                + "and your turn is skipped.", CardEffect.RECEIVE_FROM_BANK_AND_SKIP, 75, 0, null, false));
        cards.add(new Card(14, "Seth inserts exception handlers into your code. Pay $40 per computer "
                + "and $115 per server.", CardEffect.BUILDING_CHARGE, 40, 115, null, false));
        cards.add(new Card(15, "You won 1st place at Missouri Hacks. Collect $10.",
                CardEffect.RECEIVE_FROM_BANK, 10, 0, null, false));
        cards.add(new Card(16, "Completed Advent of Code. Collect $100.",
                CardEffect.RECEIVE_FROM_BANK, 100, 0, null, false));
        return new CardDeck(cards, new ArrayList<>(), true);
    }

    public int size() {
        return cards.size();
    }

    public boolean isEmpty() {
        return cards.isEmpty();
    }

    public Card drawTopCard() {
        if (cards.isEmpty()) {
            if (discardPile.isEmpty()) {
                throw new IllegalStateException("Card deck is empty.");
            }
            cards.addAll(discardPile);
            discardPile.clear();
            Collections.shuffle(cards);
        }
        return cards.remove(cards.size() - 1);
    }

    public void returnCardToBottom(Card card) {
        Objects.requireNonNull(card, "card must not be null");
        List<Card> updatedDiscard = new ArrayList<>(discardPile);
        updatedDiscard.add(0, card);
        this.discardPile.clear();
        this.discardPile.addAll(updatedDiscard);
    }

    public CardDeck withCardReturned(Card card) {
        List<Card> updatedDiscard = new ArrayList<>(discardPile);
        updatedDiscard.add(0, card);
        return new CardDeck(cards, updatedDiscard, retainableCards);
    }

    /**
     * Moves a drawn card into the separate, hidden discard pile.
     */
    public CardDeck discard(Card card) {
        Objects.requireNonNull(card, "card must not be null");
        List<Card> updatedDiscard = new ArrayList<>(discardPile);
        updatedDiscard.add(card);
        return new CardDeck(cards, updatedDiscard, retainableCards);
    }

    /**
     * Returns a new deck with the draw pile shuffled and the discard pile empty.
     */
    public CardDeck shuffled() {
        List<Card> shuffledCards = new ArrayList<>(cards);
        Collections.shuffle(shuffledCards);
        return new CardDeck(shuffledCards, List.of(), retainableCards);
    }

    public List<Card> discardPile() {
        return List.copyOf(discardPile);
    }

    public boolean isRetainable(Card card) {
        return retainableCards && card.retainable();
    }

    public List<Card> cards() {
        return cards;
    }
}
