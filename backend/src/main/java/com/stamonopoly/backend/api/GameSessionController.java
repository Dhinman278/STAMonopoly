package com.stamonopoly.backend.api;

import com.stamonopoly.backend.domain.DiceRoll;
import com.stamonopoly.backend.domain.FinancialTransaction;
import com.stamonopoly.backend.domain.GamePiece;
import com.stamonopoly.backend.domain.GameState;
import com.stamonopoly.backend.domain.HeldGoOutOfPygameCard;
import com.stamonopoly.backend.domain.PendingAuction;
import com.stamonopoly.backend.domain.PendingLanding;
import com.stamonopoly.backend.domain.PendingPygameBail;
import com.stamonopoly.backend.domain.PendingTrade;
import com.stamonopoly.backend.domain.Player;
import com.stamonopoly.backend.domain.PlayerSetup;
import com.stamonopoly.backend.domain.PropertyData;
import com.stamonopoly.backend.domain.PropertyRegistry;
import com.stamonopoly.backend.domain.PropertyState;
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

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    @PostMapping("/turns/{playerId}/pygame/remain")
    public TurnActionResponse remainInPygame(@PathVariable int playerId) {
        return response(sessions.remainInPygame(playerId));
    }

    @PostMapping("/turns/{playerId}/pygame/use-card")
    public TurnActionResponse useGetOutOfPygameFree(@PathVariable int playerId) {
        return response(sessions.useGetOutOfPygameFree(playerId));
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

    @PostMapping("/turns/{playerId}/build/sell-computer")
    public TurnActionResponse sellComputer(
            @PathVariable int playerId, @RequestBody BuildRequest request) {
        return response(sessions.sellComputer(playerId, request.spaceId()));
    }

    @PostMapping("/turns/{playerId}/build/sell-server")
    public TurnActionResponse sellServer(
            @PathVariable int playerId, @RequestBody BuildRequest request) {
        return response(sessions.sellServer(playerId, request.spaceId()));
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

    @PostMapping("/turns/{playerId}/tax/franklin")
    public TurnActionResponse payFranklinTax(@PathVariable int playerId) {
        return response(sessions.payFranklinTax(playerId));
    }

    @PostMapping("/auction/bid")
    public TurnActionResponse placeAuctionBid(@RequestBody AuctionBidRequest request) {
        return response(sessions.placeAuctionBid(request.playerId(), request.spaceId(), request.amount()));
    }

    @PostMapping("/auction/drop")
    public TurnActionResponse dropAuctionBid(@RequestBody AuctionDropRequest request) {
        return response(sessions.dropAuctionBid(request.playerId(), request.spaceId()));
    }

    @PostMapping("/trades")
    public TurnActionResponse offerTrade(@RequestBody TradeRequest request) {
        return response(sessions.offerTrade(
                request.proposerId(),
                request.receiverId(),
                request.propertySpaceIds(),
                request.moneyProposerPays(),
                request.moneyReceiverPays(),
                request.proposerCardDeck(),
                request.receiverCardDeck()));
    }

    @PostMapping("/trades/{tradeId}/accept")
    public TurnActionResponse acceptTrade(@RequestBody TradeActionRequest request) {
        return response(sessions.acceptTrade(request.tradeId(), request.playerId()));
    }

    @PostMapping("/trades/{tradeId}/reject")
    public TurnActionResponse rejectTrade(@RequestBody TradeActionRequest request) {
        return response(sessions.rejectTrade(request.tradeId(), request.playerId()));
    }

    @PostMapping("/trades/{tradeId}/cancel")
    public TurnActionResponse cancelTrade(@RequestBody TradeActionRequest request) {
        return response(sessions.cancelTrade(request.tradeId(), request.playerId()));
    }

    public record TradeRequest(
            int proposerId,
            int receiverId,
            List<String> propertySpaceIds,
            int moneyProposerPays,
            int moneyReceiverPays,
            String proposerCardDeck,
            String receiverCardDeck) {
    }

    public record TradeActionRequest(String tradeId, int playerId) {
    }

    public record AuctionBidRequest(int playerId, String spaceId, int amount) {
    }

    public record AuctionDropRequest(int playerId, String spaceId) {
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

    @PostMapping("/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset() {
        sessions.reset();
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
: state.progress().pendingAuction() != null
                                            ? "AUCTION"
                                            : state.pendingTrade() != null
                                                    ? "TRADE"
                                                    : "IN_PROGRESS";
        String blocker = switch (phase) {
            case "TURN_ORDER_PENDING" -> "Every player must roll for turn order.";
            case "TURN_ORDER_TIE_UNRESOLVED" ->
                    "The Rulebook does not define how tied initial rolls are resolved.";
            case "LANDING_BLOCKED" -> state.progress().pendingLanding().blocker();
            case "PYGAME_BAIL_REQUIRED" -> state.progress().pendingPygameBail() != null
                            && state.progress().pendingPygameBail().mandatory()
                                    ? "A failed third Pygame attempt requires payment of $50 before movement."
                                    : "A failed Pygame attempt allows a $50 bail or remaining in Pygame.";
            case "AUCTION" -> {
                PendingAuction auction = state.progress().pendingAuction();
                yield auction == null
                        ? "An auction is in progress."
                        : "Auction for " + auction.spaceId() + ": current bid $"
                                + auction.currentBid() + (auction.hasBid() ? " by player " + auction.highestBidderId() : " (starting bid $1).") + ".";
            }
            case "TRADE" -> {
                PendingTrade trade = state.pendingTrade();
                yield trade == null
                        ? "A trade is in progress."
                        : "Trade between player " + trade.proposerId() + " and player " + trade.receiverId()
                                + ": properties " + trade.propertySpaceIds()
                                + ", proposer pays $" + trade.moneyProposerPays()
                                + ", receiver pays $" + trade.moneyReceiverPays() + ".";
            }
            default -> null;
        };
        return new GameSessionResponse(
                phase,
                state.players().stream().map(player -> response(player, state.heldGoOutOfPygameCards())).toList(),
                state.turnOrder().rolls(),
                groups,
                state.progress().activePlayerId(),
                state.progress().turnNumber(),
                state.progress().consecutiveDoubles(),
                state.progress().pygameTurns(),
                response(state.progress().pendingLanding()),
                response(state.progress().pendingPygameBail()),
                response(state.progress().pendingAuction()),
                response(state.pendingTrade()),
                blocker,
                properties(state.propertyRegistry()));
    }

    private List<PropertyStateResponse> properties(PropertyRegistry registry) {
        return registry.data().stream()
                .map(property -> propertyResponse(registry, property))
                .toList();
    }

    private PropertyStateResponse propertyResponse(PropertyRegistry registry, PropertyData data) {
        PropertyState state = registry.stateFor(data.spaceId());
        return new PropertyStateResponse(
                data.spaceId(),
                data.name(),
                data.colorGroup() == null ? null : data.colorGroup().name(),
                data.isSprint(),
                data.isUtility(),
                state.ownerId(),
                state.computers(),
                state.servers(),
                state.mortgaged(),
                data.purchasePrice(),
                data.mortgageValue(),
                data.computerCost(),
                data.serverCost());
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
        return pending == null
                ? null
                : new PendingBailResponse(pending.playerId(), pending.roll(), pending.mandatory());
    }

    private PendingAuctionResponse response(PendingAuction auction) {
        if (auction == null) {
            return null;
        }
        return new PendingAuctionResponse(
                auction.spaceId(),
                auction.landerPlayerId(),
                auction.startingBid(),
                auction.currentBid(),
                auction.highestBidderId(),
                auction.lastDropperId(),
                Set.copyOf(auction.actedPlayerIds()),
                Set.copyOf(auction.requiredPlayerIds()),
                auction.reason(),
                auction.landingRoll());
    }

    private PendingTradeResponse response(PendingTrade trade) {
        if (trade == null) {
            return null;
        }
        return new PendingTradeResponse(
                trade.tradeId(),
                trade.proposerId(),
                trade.receiverId(),
                List.copyOf(trade.propertySpaceIds()),
                trade.moneyProposerPays(),
                trade.moneyReceiverPays(),
                trade.proposerCard(),
                trade.receiverCard(),
                trade.createdTurnNumber());
    }

private PlayerResponse response(Player player, Map<Integer, Set<HeldGoOutOfPygameCard>> heldCards) {
        List<HeldCardResponse> held = heldCards.getOrDefault(player.id(), Set.of()).stream()
                .map(card -> new HeldCardResponse(card.deck(), card.card().text()))
                .sorted(Comparator.comparing(HeldCardResponse::deck)
                        .thenComparing(HeldCardResponse::text))
                .toList();
        return new PlayerResponse(
                player.id(),
                player.name(),
                player.piece().identifier(),
                player.balance(),
                player.position().index(),
                player.inPygame(),
                heldCards.containsKey(player.id()),
                held);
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
            PendingAuctionResponse pendingAuction,
            PendingTradeResponse pendingTrade,
            String blocker,
            List<PropertyStateResponse> properties) {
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
            boolean inPygame,
            boolean hasGetOutOfPygameFree,
            List<HeldCardResponse> heldCards) {
    }

    public record HeldCardResponse(String deck, String text) {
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

    public record PendingBailResponse(int playerId, DiceRoll roll, boolean mandatory) {
    }

    public record PendingAuctionResponse(
            String spaceId,
            int landerPlayerId,
            int startingBid,
            int currentBid,
            Integer highestBidderId,
            Integer lastDropperId,
            Set<Integer> actedPlayerIds,
            Set<Integer> requiredPlayerIds,
            String reason,
            DiceRoll landingRoll) {
    }

    public record PendingTradeResponse(
            String tradeId,
            int proposerId,
            int receiverId,
            List<String> propertySpaceIds,
            int moneyProposerPays,
            int moneyReceiverPays,
            HeldGoOutOfPygameCard proposerCard,
            HeldGoOutOfPygameCard receiverCard,
            int createdTurnNumber) {
    }

    public record PropertyStateResponse(
            String spaceId,
            String name,
            String colorGroup,
            boolean sprint,
            boolean utility,
            Integer ownerId,
            int computers,
            int servers,
            boolean mortgaged,
            int purchasePrice,
            int mortgageValue,
            int computerCost,
            int serverCost) {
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
