package com.stamonopoly.backend.domain;

import java.util.Objects;

public record FinancialTransaction(
        TransactionParty payer,
        TransactionParty recipient,
        int amount,
        Reason reason) {
    public FinancialTransaction {
        Objects.requireNonNull(payer, "payer must not be null");
        Objects.requireNonNull(recipient, "recipient must not be null");
        Objects.requireNonNull(reason, "reason must not be null");
        if (amount < 1) {
            throw new IllegalArgumentException("Transaction amount must be positive.");
        }
        if (payer.equals(recipient)) {
            throw new IllegalArgumentException("Transaction payer and recipient must differ.");
        }
    }

    public enum Reason {
        GO_SALARY,
        PYGAME_BAIL,
        PROPERTY_PURCHASE,
        RENT,
        BUILDING_PURCHASE,
        COMPUTER_SOLD,
        SERVER_SOLD,
        MORTGAGE,
        UNMORTGAGE,
        TAX,
        CARD_PAYMENT,
        CARD_RECEIPT,
        PLAYER_PAYMENT,
        PROPERTY_TRANSFER,
        BANKRUPTCY
    }
}
