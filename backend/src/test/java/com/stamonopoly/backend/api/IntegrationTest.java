package com.stamonopoly.backend.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class IntegrationTest {
    private static final ObjectMapper JSON = new ObjectMapper();

    @Autowired
    private TestRestTemplate rest;

    @BeforeEach
    void resetSession() {
        rest.exchange("/api/game/reset", HttpMethod.POST, HttpEntity.EMPTY, String.class);
    }

    @Test
    void rootServesGamePageStaticAssetsAndMissingSessionError() {
        ResponseEntity<String> root = rest.getForEntity("/", String.class);
        assertEquals(HttpStatus.OK, root.getStatusCode());
        assertTrue(root.getBody().contains("STAMonopoly Board"));
        assertTrue(root.getBody().contains("src/game-ui.js"));
        assertTrue(root.getBody().contains("menu.html"));

        ResponseEntity<String> menu = rest.getForEntity("/menu.html", String.class);
        assertEquals(HttpStatus.OK, menu.getStatusCode());
        assertTrue(menu.getBody().contains("Play Game"));

        ResponseEntity<String> gameScript = rest.getForEntity("/src/game-ui.js", String.class);
        assertEquals(HttpStatus.OK, gameScript.getStatusCode());
        assertTrue(gameScript.getBody().contains("api/game"));
        assertTrue(gameScript.getBody().contains("api/game/trades"));

        ResponseEntity<String> styles = rest.getForEntity("/styles.css", String.class);
        assertEquals(HttpStatus.OK, styles.getStatusCode());
        assertTrue(styles.getBody().contains(".trade-form"));

        ResponseEntity<byte[]> boardImage = rest.getForEntity(
            "/assets/raw/Monopoly Board.png", byte[].class);
        assertEquals(HttpStatus.OK, boardImage.getStatusCode());
        assertNotNull(boardImage.getBody());
        assertTrue(boardImage.getBody().length > 0);

        ResponseEntity<String> missingSession = rest.getForEntity("/api/game", String.class);
        assertEquals(HttpStatus.NOT_FOUND, missingSession.getStatusCode());
        assertEquals("SESSION_NOT_FOUND",
            json(missingSession.getBody()).get("code").asText());
    }

    @Test
    void completeBasicGameFlowWorksThroughIntegratedApplication() {
        for (int attempt = 0; attempt < 5; attempt++) {
            resetSession();
            assertEquals(HttpStatus.CREATED, createGame().getStatusCode());
            JsonNode state = resolveTurnOrder();
            assertFalse(state.get("properties").isEmpty());

            JsonNode finalState = playBasicFlow(state);
            if (finalState != null) {
                assertTrue(finalState.get("turnNumber").asInt() > 1);
                assertEquals(2, finalState.get("players").size());
                return;
            }
        }
        fail("could not complete a basic game without hitting an unresolved Sprint blocker");
    }

    private JsonNode playBasicFlow(JsonNode initialState) {
        JsonNode state = initialState;
        int initialTurn = state.get("turnNumber").asInt();
        boolean sawFinancialAction = false;

        for (int attempt = 0; attempt < 300; attempt++) {
            state = getState();
            String phase = state.get("phase").asText();
            assertTrue(List.of("IN_PROGRESS", "LANDING_BLOCKED", "PYGAME_BAIL_REQUIRED")
                .contains(phase), "unexpected phase: " + phase);

            if ("LANDING_BLOCKED".equals(phase)) {
                JsonNode pending = state.get("pendingLanding");
                String spaceType = pending.get("spaceType").asText();
                String spaceId = pending.get("spaceId").asText();
                int activeId = state.get("activePlayerId").asInt();

                if ("TAX".equals(spaceType) && "south-04".equals(spaceId)) {
                    if (isInsufficientFunds(postJson(
                        "/api/game/turns/" + activeId + "/tax/syn-tax",
                        "{\"payFlat\":true}"))) {
                        return null;
                    }
                    sawFinancialAction = true;
                } else if ("CHANCE".equals(spaceType)) {
                    if (isInsufficientFunds(postJson(
                        "/api/game/turns/" + activeId + "/cards/chance", "{}"))) {
                        return null;
                    }
                    sawFinancialAction = true;
                } else if ("COMMUNITY_CHEST".equals(spaceType)) {
                    if (isInsufficientFunds(postJson(
                        "/api/game/turns/" + activeId + "/cards/community-chest",
                        "{}"))) {
                        return null;
                    }
                    sawFinancialAction = true;
                } else if ("RAILROAD".equals(spaceType) || "TAX".equals(spaceType)) {
                    // Only SYN-TAX (south-04) has an approved payment choice; other
                    // tax landings and railroads remain blocked by unresolved rules.
                    return null;
                } else {
                    JsonNode property = findProperty(state, spaceId);
                    assertNotNull(property, "pending landing property not found: " + spaceId);
                    int balance = playerBalance(state, activeId);
                    ResponseEntity<String> result;
                    if (property.get("ownerId").isNull()
                        && balance >= property.get("purchasePrice").asInt()) {
                        result = postJson(
                            "/api/game/turns/" + activeId + "/purchase-property",
                            "{}");
                    } else {
                        result = postJson(
                            "/api/game/turns/" + activeId + "/decline-property",
                            "{}");
                    }
                    if (isInsufficientFunds(result)) {
                        return null;
                    }
                    assertEquals(HttpStatus.OK, result.getStatusCode(), result.getBody());
                    sawFinancialAction = true;
                }
            } else if ("PYGAME_BAIL_REQUIRED".equals(phase)) {
                ResponseEntity<String> bail = postJson(
                    "/api/game/turns/" + state.get("activePlayerId").asInt() +
                        "/pygame/pay-bail", "{}");
                if (isInsufficientFunds(bail)) {
                    return null;
                }
                assertEquals(HttpStatus.OK, bail.getStatusCode(), bail.getBody());
                sawFinancialAction = true;
            } else {
                ResponseEntity<String> roll = rest.postForEntity(
                    "/api/game/turns/" + state.get("activePlayerId").asInt() + "/roll",
                    null, String.class);
                if (isInsufficientFunds(roll)) {
                    return null;
                }
                assertEquals(HttpStatus.OK, roll.getStatusCode(), roll.getBody());
                if (!json(roll.getBody()).get("transactions").isEmpty()) {
                    sawFinancialAction = true;
                }
            }

            state = getState();
            if (state.get("turnNumber").asInt() > initialTurn + 1 && sawFinancialAction) {
                return state;
            }
        }

        fail("basic game flow did not advance past the first turn");
        return null;
    }

    @Test
    void invalidPurchaseWithoutPendingLandingLeavesStateUnchanged() {
        assertEquals(HttpStatus.CREATED, createGame().getStatusCode());
        JsonNode before = resolveTurnOrder();
        int activePlayerId = before.get("activePlayerId").asInt();

        ResponseEntity<String> invalid = postJson(
            "/api/game/turns/" + activePlayerId + "/purchase-property", "{}");
        assertEquals(HttpStatus.CONFLICT, invalid.getStatusCode());
        assertEquals("NO_PENDING_LANDING",
            json(invalid.getBody()).get("code").asText());
        assertEquals(before, getState());
    }

    @Test
    void nonActivePlayerRollIsRejectedWithoutStateChange() {
        assertEquals(HttpStatus.CREATED, createGame().getStatusCode());
        JsonNode before = resolveTurnOrder();
        int activePlayerId = before.get("activePlayerId").asInt();
        int otherPlayerId = activePlayerId == 1 ? 2 : 1;

        ResponseEntity<String> invalid = postJson(
            "/api/game/turns/" + otherPlayerId + "/roll", "{}");
        assertEquals(HttpStatus.CONFLICT, invalid.getStatusCode());
        assertEquals("NOT_ACTIVE_PLAYER",
            json(invalid.getBody()).get("code").asText());
        assertEquals(before, getState());
    }

    @Test
    void gameResponseExposesHeldCards() {
        assertEquals(HttpStatus.CREATED, createGame().getStatusCode());
        JsonNode state = resolveTurnOrder();
        JsonNode player = state.get("players").get(0);
        assertTrue(player.has("heldCards"));
        assertTrue(player.get("heldCards").isArray());
        assertTrue(player.get("heldCards").isEmpty());
        assertTrue(player.has("hasGetOutOfPygameFree"));
    }

    @Test
    void resetAllowsANewGame() {
        assertEquals(HttpStatus.CREATED, createGame().getStatusCode());
        rest.exchange("/api/game/reset", HttpMethod.POST, HttpEntity.EMPTY, String.class);
        assertEquals(HttpStatus.NOT_FOUND, rest.getForEntity("/api/game", String.class).getStatusCode());
        assertEquals(HttpStatus.CREATED, createGame().getStatusCode());
    }

    private ResponseEntity<String> createGame() {
        String body;
        try {
            body = JSON.writeValueAsString(Map.of("players", List.of(
                Map.of("name", "Ada", "pieceId", "mouse"),
                Map.of("name", "Linus", "pieceId", "keyboard"))));
        } catch (JsonProcessingException exception) {
            throw new AssertionError(exception);
        }
        return postJson("/api/game", body);
    }

    private ResponseEntity<String> postJson(String url, String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return rest.exchange(url, HttpMethod.POST,
            new HttpEntity<>(body, headers), String.class);
    }

    private boolean isInsufficientFunds(ResponseEntity<String> response) {
        if (response.getStatusCode() != HttpStatus.CONFLICT) {
            return false;
        }
        try {
            return "INSUFFICIENT_FUNDS".equals(json(response.getBody()).get("code").asText());
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private JsonNode getState() {
        ResponseEntity<String> response = rest.getForEntity("/api/game", String.class);
        assertEquals(HttpStatus.OK, response.getStatusCode(), response.getBody());
        return json(response.getBody());
    }

    private JsonNode resolveTurnOrder() {
        for (int attempt = 0; attempt < 100; attempt++) {
            JsonNode state = getState();
            String phase = state.get("phase").asText();
            if (!"TURN_ORDER_PENDING".equals(phase)
                && !"TURN_ORDER_TIE_UNRESOLVED".equals(phase)) {
                return state;
            }
            if ("TURN_ORDER_TIE_UNRESOLVED".equals(phase)) {
                assertEquals(HttpStatus.OK, postJson(
                    "/api/game/turn-order-rolls/re-roll-tied", "{}").getStatusCode());
            } else {
                JsonNode rolls = state.get("turnOrderRolls");
                int playerId = -1;
                for (JsonNode player : state.get("players")) {
                    int id = player.get("id").asInt();
                    if (!rolls.has(String.valueOf(id))) {
                        playerId = id;
                        break;
                    }
                }
                assertTrue(playerId > 0, "expected a player without a turn-order roll");
                assertEquals(HttpStatus.OK, postJson(
                    "/api/game/turn-order-rolls/" + playerId, "{}").getStatusCode());
            }
        }
        fail("turn order did not resolve");
        return null;
    }

    private JsonNode findProperty(JsonNode state, String spaceId) {
        for (JsonNode property : state.get("properties")) {
            if (property.get("spaceId").asText().equals(spaceId)) {
                return property;
            }
        }
        return null;
    }

    private int playerBalance(JsonNode state, int playerId) {
        for (JsonNode player : state.get("players")) {
            if (player.get("id").asInt() == playerId) {
                return player.get("balance").asInt();
            }
        }
        fail("player not found: " + playerId);
        return -1;
    }

    private JsonNode json(String body) {
        try {
            return JSON.readTree(body);
        } catch (JsonProcessingException exception) {
            throw new AssertionError(exception);
        }
    }
}