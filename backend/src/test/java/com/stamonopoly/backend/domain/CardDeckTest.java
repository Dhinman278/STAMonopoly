package com.stamonopoly.backend.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class CardDeckTest {
    @Test
    void drawingTopCardRemovesItFromTheDeck() {
        CardDeck deck = CardDeck.chanceDeck();
        int sizeBefore = deck.size();

        Card card = deck.drawTopCard();

        assertNotNull(card);
        assertEquals(sizeBefore - 1, deck.size());
    }

    @Test
    void drawingThroughTheDeckReshufflesTheDiscardPile() {
        CardDeck deck = CardDeck.chanceDeck();
        int deckSize = deck.size();
        List<Card> drawn = new ArrayList<>();
        while (!deck.isEmpty()) {
            drawn.add(deck.drawTopCard());
        }
        drawn.forEach(deck::returnCardToBottom);

        Card card = deck.drawTopCard();

        assertNotNull(card);
        assertEquals(deckSize - 1, deck.size());
    }

    @Test
    void returningACardToTheDiscardKeepsTheDeckUsable() {
        CardDeck deck = CardDeck.chanceDeck();
        int sizeBefore = deck.size();
        Card card = deck.drawTopCard();

        deck.returnCardToBottom(card);

        assertEquals(sizeBefore - 1, deck.size());
        assertNotNull(deck.drawTopCard());
    }
}