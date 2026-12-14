package com.stamonopoly.backend.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardTest {
    private final Board board = Board.standard();

    @Test
    void standardBoardUsesTheApprovedFortySpaceOrderAndTypes() {
        List<String> expectedIds = List.of(
                "corner-se", "south-01", "south-02", "south-03", "south-04",
                "south-05", "south-06", "south-07", "south-08", "south-09",
                "corner-sw", "west-09", "west-08", "west-07", "west-06",
                "west-05", "west-04", "west-03", "west-02", "west-01",
                "corner-nw", "north-01", "north-02", "north-03", "north-04",
                "north-05", "north-06", "north-07", "north-08", "north-09",
                "corner-ne", "east-01", "east-02", "east-03", "east-04",
                "east-05", "east-06", "east-07", "east-08", "east-09");

        assertEquals(40, board.spaces().size());
        assertEquals(expectedIds, board.spaces().stream().map(BoardSpace::id).toList());
        assertEquals(40, board.spaces().stream().map(BoardSpace::id).collect(Collectors.toSet()).size());
        assertEquals(BoardSpaceType.GO, board.spaceAt(BoardPosition.GO).type());
        assertEquals(BoardSpaceType.JUST_VISITING, board.spaceAt(new BoardPosition(10)).type());
        assertEquals(BoardSpaceType.FREE_PARKING, board.spaceAt(new BoardPosition(20)).type());
        assertEquals(BoardSpaceType.GO_TO_PYGAME, board.spaceAt(new BoardPosition(30)).type());
        assertEquals(BoardSpaceType.COMMUNITY_CHEST, board.spaceAt(new BoardPosition(2)).type());
        assertEquals(BoardSpaceType.CHANCE, board.spaceAt(new BoardPosition(7)).type());
        assertEquals(BoardSpaceType.RAILROAD, board.spaceAt(new BoardPosition(5)).type());
        assertEquals(BoardSpaceType.UTILITY, board.spaceAt(new BoardPosition(12)).type());
        assertEquals("BREAK TIME", board.spaceAt(new BoardPosition(20)).label());
        assertEquals("FRANKLIN TAX", board.spaceAt(new BoardPosition(38)).label());
        assertEquals(22, countType(BoardSpaceType.PROPERTY));
        assertEquals(4, countType(BoardSpaceType.RAILROAD));
        assertEquals(2, countType(BoardSpaceType.UTILITY));
        assertEquals(2, countType(BoardSpaceType.TAX));
        assertEquals(3, countType(BoardSpaceType.CHANCE));
        assertEquals(3, countType(BoardSpaceType.COMMUNITY_CHEST));
        assertEquals(Set.of("corner-se", "corner-sw", "corner-nw", "corner-ne"),
                board.spaces().stream()
                        .filter(space -> space.id().startsWith("corner-"))
                        .map(BoardSpace::id)
                        .collect(Collectors.toSet()));
    }

    @Test
    void movementWrapsAndIdentifiesPassingOrLandingOnGo() {
        BoardMovement landingOnGo = board.move(new BoardPosition(38), 2);
        BoardMovement passingGo = board.move(new BoardPosition(39), 2);
        BoardMovement doesNotPassGo = board.move(BoardPosition.GO, 2);

        assertEquals(BoardPosition.GO, landingOnGo.destination());
        assertTrue(landingOnGo.passedGo());
        assertEquals(new BoardPosition(1), passingGo.destination());
        assertTrue(passingGo.passedGo());
        assertEquals(new BoardPosition(2), doesNotPassGo.destination());
        assertFalse(doesNotPassGo.passedGo());
    }

    @Test
    void rejectsInvalidMovementDistancesAndPositions() {
        assertThrows(IllegalArgumentException.class, () -> board.move(BoardPosition.GO, 1));
        assertThrows(IllegalArgumentException.class, () -> board.move(BoardPosition.GO, 13));
        assertThrows(IllegalArgumentException.class, () -> new BoardPosition(-1));
        assertThrows(IllegalArgumentException.class, () -> new BoardPosition(40));
    }

    private long countType(BoardSpaceType type) {
        return board.spaces().stream().filter(space -> space.type() == type).count();
    }
}
