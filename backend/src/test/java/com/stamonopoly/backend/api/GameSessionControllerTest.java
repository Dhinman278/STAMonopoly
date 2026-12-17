package com.stamonopoly.backend.api;

import com.stamonopoly.backend.domain.Card;
import com.stamonopoly.backend.domain.CardDeck;
import com.stamonopoly.backend.domain.GamePiece;
import com.stamonopoly.backend.domain.GameState;
import com.stamonopoly.backend.domain.HeldGoOutOfPygameCard;
import com.stamonopoly.backend.domain.PlayerSetup;
import com.stamonopoly.backend.engine.GameEngine;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GameSessionController.class)
@Import(ApiExceptionHandler.class)
class GameSessionControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GameSessionService sessions;

    @Test
    void createsSessionUsingDocumentedJsonAndExposesSetupState() throws Exception {
        GameState state = new GameEngine().createInitialState(List.of(
                new PlayerSetup("Ada", new GamePiece("mouse")),
                new PlayerSetup("Linus", new GamePiece("keyboard"))));
        when(sessions.createGame(List.of(
                new PlayerSetup("Ada", new GamePiece("mouse")),
                new PlayerSetup("Linus", new GamePiece("keyboard"))))).thenReturn(state);

        mockMvc.perform(post("/api/game")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"players":[
                                  {"name":"Ada","pieceId":"mouse"},
                                  {"name":"Linus","pieceId":"keyboard"}
                                ]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.phase").value("TURN_ORDER_PENDING"))
                .andExpect(jsonPath("$.players[0].name").value("Ada"))
                .andExpect(jsonPath("$.players[0].balance").value(1500))
                .andExpect(jsonPath("$.blocker").isNotEmpty())
                .andExpect(jsonPath("$.turnOrderRolls").isEmpty());
    }

    @Test
    void returnsStructuredNotFoundForMissingSession() throws Exception {
        when(sessions.currentState()).thenThrow(
                new GameSessionService.SessionNotFoundException("No game session has been created."));

        mockMvc.perform(get("/api/game"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SESSION_NOT_FOUND"));
    }

    @Test
    void rejectsMalformedSetupAsClientError() throws Exception {
        when(sessions.createGame(List.of())).thenThrow(
                new IllegalArgumentException("Player count must be between 2 and 6."));

        mockMvc.perform(post("/api/game")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"players\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void reportsUnresolvedTurnOrderWhenGameplayIsRequestedTooEarly() throws Exception {
        GameEngine engine = new GameEngine();
        GameState state = engine.createInitialState(List.of(
                new PlayerSetup("Ada", new GamePiece("mouse")),
                new PlayerSetup("Linus", new GamePiece("keyboard"))));
        when(sessions.rollForTurn(1)).thenThrow(new com.stamonopoly.backend.engine.GameActionException(
                "TURN_ORDER_UNRESOLVED", "Turn order must be complete and untied before gameplay."));

        mockMvc.perform(post("/api/game/turns/1/roll"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TURN_ORDER_UNRESOLVED"));
    }

    @Test
    void returnsResolvedNormalTurnAndUpdatedActivePlayer() throws Exception {
        int[] values = {6, 6, 1, 1, 4, 6};
        java.util.concurrent.atomic.AtomicInteger index = new java.util.concurrent.atomic.AtomicInteger();
        GameEngine engine = new GameEngine(() -> values[index.getAndIncrement()]);
        engine.createInitialState(List.of(
                new PlayerSetup("Ada", new GamePiece("mouse")),
                new PlayerSetup("Linus", new GamePiece("keyboard"))));
        engine.rollForTurnOrder(1);
        engine.rollForTurnOrder(2);
        when(sessions.rollForTurn(1)).thenReturn(engine.rollForTurn(1));

        mockMvc.perform(post("/api/game/turns/1/roll"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("SPACE_RESOLVED"))
                .andExpect(jsonPath("$.roll.total").value(10))
                .andExpect(jsonPath("$.game.players[0].position").value(10))
                .andExpect(jsonPath("$.game.activePlayerId").value(2))
                .andExpect(jsonPath("$.game.turnNumber").value(2));
    }

    @Test
    void returnsPendingLandingBlockerInsteadOfAllowingAnotherTurn() throws Exception {
        int[] values = {6, 6, 1, 1, 1, 2};
        java.util.concurrent.atomic.AtomicInteger index = new java.util.concurrent.atomic.AtomicInteger();
        GameEngine engine = new GameEngine(() -> values[index.getAndIncrement()]);
        engine.createInitialState(List.of(
                new PlayerSetup("Ada", new GamePiece("mouse")),
                new PlayerSetup("Linus", new GamePiece("keyboard"))));
        engine.rollForTurnOrder(1);
        engine.rollForTurnOrder(2);
        when(sessions.rollForTurn(1)).thenReturn(engine.rollForTurn(1));

        mockMvc.perform(post("/api/game/turns/1/roll"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("PENDING_LANDING"))
                .andExpect(jsonPath("$.game.phase").value("LANDING_BLOCKED"))
                .andExpect(jsonPath("$.game.pendingLanding.spaceType").value("PROPERTY"))
                .andExpect(jsonPath("$.game.blocker").isNotEmpty());
    }

    @Test
    void returnsPaidPygameReleaseAndUpdatedBalance() throws Exception {
        int[] values = {6, 6, 1, 1};
        java.util.concurrent.atomic.AtomicInteger index = new java.util.concurrent.atomic.AtomicInteger();
        GameEngine engine = new GameEngine(() -> values[index.getAndIncrement()]);
        engine.createInitialState(List.of(
                new PlayerSetup("Ada", new GamePiece("mouse")),
                new PlayerSetup("Linus", new GamePiece("keyboard"))));
        engine.movePlayer(1, 12);
        engine.movePlayer(1, 12);
        engine.movePlayer(1, 6);
        engine.rollForTurnOrder(1);
        engine.rollForTurnOrder(2);
        when(sessions.payPygameBail(1)).thenReturn(engine.payPygameBail(1));

        mockMvc.perform(post("/api/game/turns/1/pygame/pay-bail"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("BAIL_PAID_RELEASED"))
                .andExpect(jsonPath("$.transactions[0].payer.kind").value("PLAYER"))
                .andExpect(jsonPath("$.transactions[0].payer.playerId").value(1))
                .andExpect(jsonPath("$.transactions[0].recipient.kind").value("BANK"))
                .andExpect(jsonPath("$.transactions[0].amount").value(50))
                .andExpect(jsonPath("$.game.players[0].balance").value(1450))
                .andExpect(jsonPath("$.game.players[0].inPygame").value(false));
    }

    @Test
    void exposesBankToPlayerGoSalaryTransactionForAGameplayRoll() throws Exception {
        int[] values = {6, 6, 1, 1, 1, 1};
        java.util.concurrent.atomic.AtomicInteger index = new java.util.concurrent.atomic.AtomicInteger();
        GameEngine engine = new GameEngine(() -> values[index.getAndIncrement()]);
        engine.createInitialState(List.of(
                new PlayerSetup("Ada", new GamePiece("mouse")),
                new PlayerSetup("Linus", new GamePiece("keyboard"))));
        engine.movePlayer(1, 12);
        engine.movePlayer(1, 12);
        engine.movePlayer(1, 12);
        engine.movePlayer(1, 2); // Position 38, before initial turn-order rolls.
        engine.rollForTurnOrder(1);
        engine.rollForTurnOrder(2);
        when(sessions.rollForTurn(1)).thenReturn(engine.rollForTurn(1));

        mockMvc.perform(post("/api/game/turns/1/roll"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions[0].payer.kind").value("BANK"))
                .andExpect(jsonPath("$.transactions[0].recipient.kind").value("PLAYER"))
                .andExpect(jsonPath("$.transactions[0].recipient.playerId").value(1))
                .andExpect(jsonPath("$.transactions[0].amount").value(200))
                .andExpect(jsonPath("$.transactions[0].reason").value("GO_SALARY"));
    }

    @Test
    void recordsBackendTurnOrderRollAndReturnsUpdatedState() throws Exception {
        GameEngine engine = new GameEngine(() -> 2);
        engine.createInitialState(List.of(
                new PlayerSetup("Ada", new GamePiece("mouse")),
                new PlayerSetup("Linus", new GamePiece("keyboard"))));
        GameState rolledState = engine.rollForTurnOrder(1);
        when(sessions.rollForTurnOrder(1)).thenReturn(rolledState);

        mockMvc.perform(post("/api/game/turn-order-rolls/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("TURN_ORDER_PENDING"))
                .andExpect(jsonPath("$.turnOrderRolls['1'].firstDie").value(2))
                .andExpect(jsonPath("$.turnOrderRolls['1'].total").value(4));
    }

    @Test
    void exposesTieAsUnresolvedWithoutInventingAnOrder() throws Exception {
        GameEngine engine = new GameEngine(() -> 3);
        engine.createInitialState(List.of(
                new PlayerSetup("Ada", new GamePiece("mouse")),
                new PlayerSetup("Linus", new GamePiece("keyboard"))));
        engine.rollForTurnOrder(1);
        GameState tieState = engine.rollForTurnOrder(2);
        when(sessions.rollForTurnOrder(2)).thenReturn(tieState);

        mockMvc.perform(post("/api/game/turn-order-rolls/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("TURN_ORDER_TIE_UNRESOLVED"))
                .andExpect(jsonPath("$.turnOrderGroups[0].tied").value(true))
                .andExpect(jsonPath("$.blocker").value(
                        "The Rulebook does not define how tied initial rolls are resolved."));
    }

    @Test
    void exposesHeldGetOutOfPygameCardsInPlayerResponse() throws Exception {
        GameEngine engine = new GameEngine(() -> 2);
        engine.createInitialState(List.of(
                new PlayerSetup("Ada", new GamePiece("mouse")),
                new PlayerSetup("Linus", new GamePiece("keyboard"))));
        engine.rollForTurnOrder(1);
        engine.rollForTurnOrder(2);

        Card goToPygame = CardDeck.chanceDeck().cards().stream()
                .filter(Card::retainable)
                .findFirst()
                .orElseThrow();
        HeldGoOutOfPygameCard held = new HeldGoOutOfPygameCard(goToPygame, HeldGoOutOfPygameCard.RENO);
        GameState base = engine.currentState();
        GameState state = new GameState(
                base.players(),
                base.turnOrder(),
                base.progress(),
                base.propertyRegistry(),
                base.chanceDeck(),
                base.communityChestDeck(),
                base.bankBalance(),
                base.eliminatedPlayerIds(),
                Map.of(1, Set.of(held)));
        when(sessions.currentState()).thenReturn(state);

        mockMvc.perform(get("/api/game"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.players[0].heldCards").isArray())
                .andExpect(jsonPath("$.players[0].heldCards[0].deck").value("RENO"))
                .andExpect(jsonPath("$.players[0].heldCards[0].text").value("Get out of Pygame free."))
                .andExpect(jsonPath("$.players[1].heldCards").isEmpty());
    }

    @Test
    void returnsStableErrorForMalformedJson() throws Exception {
        mockMvc.perform(post("/api/game")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
