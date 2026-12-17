package com.stamonopoly.backend.domain;

import java.util.Objects;

public record Card(
        int id,
        String text,
        CardEffect effect,
        int param1,
        int param2,
        String targetName,
        boolean retainable) {

    public Card {
        Objects.requireNonNull(text, "card text must not be null");
        Objects.requireNonNull(effect, "card effect must not be null");
    }
}
