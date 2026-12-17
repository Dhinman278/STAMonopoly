package com.stamonopoly.backend.api;

import com.stamonopoly.backend.domain.DiceRoll;
import com.stamonopoly.backend.domain.FinancialTransaction;
import com.stamonopoly.backend.domain.GamePiece;
import com.stamonopoly.backend.domain.GameState;
import com.stamonopoly.backend.domain.PendingLanding;
import com.stamonopoly.backend.domain.PendingPygameBail;
import com.stamonopoly.backend.domain.Player;
import com.stamonopoly.backend.domain.PlayerSetup;
import com.stamonopoly.backend.domain.TurnOrderGroup;
import com.stamonopoly.backend.engine.TurnActionResult;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/game")
public final class GameSessionController {
    private final GameSessionService sessions;

    public GameSessionController(GameSessionService sessions) {
        this.sessions = sessions;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GameSessionResponse create(@RequestBody CreateGameRequest request) {
        List<PlayerSetup> players = request == null || request.players() == null
                ? null
                : request.players().stream()
                        .map(player -> player == null
                                ? null
                                : new PlayerSetup(player.name(), new GamePiece(player.pieceId())))
                        .toList();
        return response(sessions.createGame(players));
    }

    @GetMapping
    public GameSessionResponse getCurrent() {
        return response(sessions.currentState());
    }

    @PostMapping("/turn-order-rolls/{playerId}")
    public GameSessionResponse rollForTurnOrder(@PathVariable int playerId) {
        return response(sessions.rollForTurnOrder(playerId));
    }

    @PostMapping("/turns/{playerId}/roll")
    public TurnActionResponse rollForTurn(@PathVariable int playerId) {
        return response(sessions.rollForTurn(playerId));
    }

    @PostMapping("/turns/{playerId}/pygame/pay-bail")
    public TurnActionResponse payPygameBail(@PathVariable int playerId) {
        return response(sessions.payPygameBail(playerId));
    }

    @PostMapping("/turns/{playerId}/purchase-property")
    public TurnActionResponse purchaseProperty(@PathVariable int playerId) {
        return response(sessions.purchaseProperty(playerId));
    }

    @PostMapping("/turns/{playerId}/decline-property")
    public TurnActionResponse declinePropertyPurchase(@PathVariable int playerId) {
        return response(sessions.declinePropertyPurchase(playerId));
    }

    @PostMapping("/turns/{playerId}/build/computer")
    public TurnActionResponse buyComputer(
            @PathVariable int playerId, @RequestBody BuildRequest request) {
        return response(sessions.buyComputer(playerId, request.spaceId()));
    }

    @PostMapping("/turns/{playerId}/build/server")
    public TurnActionResponse buyServer(
            @PathVariable int playerId, @RequestBody BuildRequest request) {
        return response(sessions.buyServer(playerId, request.spaceId()));
    }

    @PostMapping("/turns/{playerId}/mortgage")
    public TurnActionResponse mortgageProperty(
            @PathVariable int playerId, @RequestBody BuildRequest request) {
        return response(sessions.mortgageProperty(playerId, request.spaceId()));
    }

    @PostMapping("/turns/{playerId}/unmortgage")
    public TurnActionResponse unmortgageProperty(
            @PathVariable int playerId, @RequestBody BuildRequest request) {
        return response(sessions.unmortgageProperty(playerId, request.spaceId()));
    }

    @PostMapping("/turns/{playerId}/tax/syn-tax")
    public TurnActionResponse paySynTax(
            @PathVariable int playerId, @RequestBody SynTaxRequest request) {
        return response(sessions.paySynTax(playerId, request.payFlat()));
    }

    @PostMapping("/turns/{playerId}/cards/chance")
    public TurnActionResponse drawChanceCard(@PathVariable int playerId) {
        return response(sessions.drawChanceCard(playerId));
    }

    @PostMapping("/turns/{playerId}/cards/community-chest")
    public TurnActionResponse drawCommunityChestCard(@PathVariable int playerId) {
        return response(sessions.drawCommunityChestCard(playerId));
    }

    @PostMapping("/turn-order-rolls/re-roll-tied")
    public GameSessionResponse reRollTiedTurnOrder() {
        return response(sessions.reRollTiedTurnOrder());
    }

    @PostMapping("/players/{playerId}/eliminate")
    public TurnActionResponse eliminatePlayer(
            @PathVariable int playerId, @RequestBody EliminateRequest request) {
        return response(sessions.eliminatePlayer(playerId, request.creditorId()));
    }

    @GetMapping("/game-over")
    public GameOverResponse isGameOver() {
        boolean over = sessions.isGameOver();
        Integer winner = over ? sessions.getWinner() : null;
        return new GameOverResponse(over, winner);
    }

    private GameSessionResponse response(GameState state) {
        List<TurnOrderGroupResponse> groups = state.turnOrder().isComplete()
                ? state.turnOrder().groups().stream().map(this::response).toList()
                : List.of();
        String phase = !state.turnOrder().isComplete()
                ? "TURN_ORDER_PENDING"
                : !state.turnOrder().isResolved()
                        ? "TURN_ORDER_TIE_UNRESOLVED"
                        : state.progress().pendingLanding() != null
                                ? "LANDING_BLOCKED"
                                : state.progress().pendingPygameBail() != null
                                        ? "PYGAME_BAIL_REQUIRED"
                                        : "IN_PROGRESS";
        String blocker = switch (phase) {
            case "TURN_ORDER_PENDING" -> "Every player must roll for turn order.";
            case "TURN_ORDER_TIE_UNRESOLVED" ->
                    "The Rulebook does not define how tied initial rolls are resolved.";
            case "LANDING_BLOCKED" -> state.progress().pendingLanding().blocker();
            case "PYGAME_BAIL_REQUIRED" ->
                    "A failed third Pygame attempt requires payment of $50 before movement.";
            default -> null;
        };
        return new GameSessionResponse(
                phase,
                state.players().stream().map(this::response).toList(),
                state.turnOrder().rolls(),
                groups,
                state.progress().activePlayerId(),
                state.progress().turnNumber(),
                state.progress().consecutiveDoubles(),
                state.progress().pygameTurns(),
                response(state.progress().pendingLanding()),
                response(state.progress().pendingPygameBail()),
                blocker);
    }

    private TurnActionResponse response(TurnActionResult action) {
        return new TurnActionResponse(
                action.outcome(),
                action.roll(),
                action.goSalaryAwarded(),
                action.extraRollAvailable(),
                action.turnEnded(),
                action.transactions(),
                response(action.gameState()));
    }

    private PendingLandingResponse response(PendingLanding pending) {
        return pending == null
                ? null
                : new PendingLandingResponse(
                        pending.playerId(),
                        pending.position().index(),
                        pending.space().id(),
                        pending.space().label(),
                        pending.space().type().name(),
                        pending.roll(),
                        pending.blocker());
    }

    private PendingBailResponse response(PendingPygameBail pending) {
        return pending == null ? null : new PendingBailResponse(pending.playerId(), pending.roll());
    }

    private PlayerResponse response(Player player) {
        return new PlayerResponse(
                player.id(),
                player.name(),
                player.piece().identifier(),
                player.balance(),
                player.position().index(),
                player.inPygame());
    }

    private TurnOrderGroupResponse response(TurnOrderGroup group) {
        return new TurnOrderGroupResponse(group.total(), group.rolls(), group.isTied());
    }

    public record CreateGameRequest(List<PlayerRequest> players) {
    }

    public record PlayerRequest(String name, String pieceId) {
    }

    public record GameSessionResponse(
            String phase,
            List<PlayerResponse> players,
            Map<Integer, DiceRoll> turnOrderRolls,
            List<TurnOrderGroupResponse> turnOrderGroups,
            Integer activePlayerId,
            int turnNumber,
            int consecutiveDoubles,
            Map<Integer, Integer> pygameTurns,
            PendingLandingResponse pendingLanding,
            PendingBailResponse pendingPygameBail,
            String blocker) {
    }

    public record TurnActionResponse(
            String outcome,
            DiceRoll roll,
            boolean goSalaryAwarded,
            boolean extraRollAvailable,
            boolean turnEnded,
            List<FinancialTransaction> transactions,
            GameSessionResponse game) {
    }

    public record PlayerResponse(
            int id,
            String name,
            String pieceId,
            int balance,
            int position,
            boolean inPygame) {
    }

    public record TurnOrderGroupResponse(
            int total,
            Map<Integer, DiceRoll> rolls,
            boolean tied) {
    }

    public record PendingLandingResponse(
            int playerId,
            int position,
            String spaceId,
            String label,
            String spaceType,
            DiceRoll roll,
            String blocker) {
    }

    public record PendingBailResponse(int playerId, DiceRoll roll) {
    }

    public record BuildRequest(String spaceId) {
    }

    public record SynTaxRequest(boolean payFlat) {
    }

    public record EliminateRequest(Integer creditorId) {
    }

    public record GameOverResponse(boolean gameOver, Integer winner) {
    }
}
