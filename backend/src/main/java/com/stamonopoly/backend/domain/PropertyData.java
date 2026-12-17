package com.stamonopoly.backend.domain;

import java.util.List;
import java.util.Objects;

public record PropertyData(
        String spaceId,
        String name,
        ColorGroup colorGroup,
        int purchasePrice,
        int baseRent,
        int rentOneComputer,
        int rentTwoComputers,
        int rentThreeComputers,
        int rentFourComputers,
        int serverRent,
        int computerCost,
        int serverCost,
        int mortgageValue,
        boolean isSprint,
        boolean isUtility) {

    public PropertyData {
        Objects.requireNonNull(spaceId, "spaceId must not be null");
        Objects.requireNonNull(name, "name must not be null");
        if (purchasePrice < 0) {
            throw new IllegalArgumentException("Purchase price must not be negative.");
        }
        if (baseRent < 0) {
            throw new IllegalArgumentException("Base rent must not be negative.");
        }
    }

    public int rentForBuildings(int computers, int servers, boolean completeColorGroup) {
        if (servers > 0) {
            return serverRent;
        }
        if (computers > 0) {
            return switch (computers) {
                case 1 -> rentOneComputer;
                case 2 -> rentTwoComputers;
                case 3 -> rentThreeComputers;
                case 4 -> rentFourComputers;
                default -> throw new IllegalArgumentException("Invalid computer count: " + computers);
            };
        }
        if (completeColorGroup) {
            return baseRent * 2;
        }
        return baseRent;
    }
}
