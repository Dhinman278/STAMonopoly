# STAMonopoly Backend

The backend uses Java 25, Maven, and Spring Boot. Game-domain types and setup
logic are kept independent of Spring. The API provides a single process-local game
session; it does not provide persistence, authentication, session reset, or
multi-session support.

From the repository root:

```powershell
mvn -f backend/pom.xml clean verify
mvn -f backend/pom.xml spring-boot:run
```

Game setup accepts 2–6 named players, each with a unique configured piece identifier.
It assigns unique internal IDs, the documented $1,500 starting balance, and GO position.
For turn order, the caller requests a roll for a player; the backend generates both
six-sided dice values and stores them with their total. Turn-order groups are available
only after every player has rolled. Non-tied totals are ordered descending; ties remain
explicit unresolved groups and are never broken automatically. Tests can inject a
controlled die-value source; normal operation uses random values.

The approved inventory is defined by `PieceInventory.approved()` and contains only
`mouse` (Mouse), `keyboard` (Keyboard), `speaker` (Speaker), `headphones` (Headphones),
`usb_stick` (USB Stick), and `controller` (Controller). Setup uses this inventory
directly and rejects other identifiers. Piece identifiers and display names are
independent of artwork paths; no reference images are used as game content.

## HTTP API

`POST /api/game` creates the session. Its JSON body uses
`{"players":[{"name":"Ada","pieceId":"mouse"},{"name":"Linus","pieceId":"keyboard"}]}`.
Creation returns `201` with the current state; repeated creation returns `409`.
`GET /api/game` returns the state or `404 SESSION_NOT_FOUND`.
`POST /api/game/turn-order-rolls/{playerId}` asks the backend to generate and record
that player's initial two-die roll. Tied totals remain unresolved.
`POST /api/game/turns/{playerId}/roll` rolls backend-generated dice for the active
player, moves them, and resolves only GO salary, Go to Pygame, Free Parking, and Just
Visiting. Doubles retain the active turn for another roll; three consecutive doubles
send the player to Pygame without moving on the third roll.
`POST /api/game/turns/{playerId}/pygame/pay-bail` deducts the fixed $50 and releases
the active Pygame player before a normal roll. In Pygame, rolls for doubles release
and move but do not grant an extra roll. On a failed third Pygame attempt, $50 is
deducted and the saved roll is applied; if funds are insufficient, the roll remains
pending until bail is paid.

An unresolved property, railroad, utility, tax, or card landing is returned as a
pending landing with a blocker. No subsequent roll is accepted until that landing is
resolved; these data-dependent resolution actions are not implemented. API errors use
`{"code":"...","message":"..."}`.
Turn-action responses include a transaction list with typed payer and recipient,
amount, and reason. A bank party has no balance; only the affected player balance is
updated.

Game responses include a `phase` (`TURN_ORDER_PENDING`,
`TURN_ORDER_TIE_UNRESOLVED`, `IN_PROGRESS`, `LANDING_BLOCKED`, or
`PYGAME_BAIL_REQUIRED`), players with their IDs, names, piece IDs, balances, positions,
Pygame flags, and Pygame turn attempts, plus recorded rolls and grouped turn-order
results. State also exposes active player, turn number, consecutive doubles, and any
pending landing or required bail.

The domain board contains 40 owner-approved ordered spaces. The engine's deterministic
The Issue #11 deterministic movement operation remains available independently and
accepts a validated two-die total from 2 through 12. Normal play generates dice in the
backend. GO salary and bail alter player balance atomically; the bank has no modeled
finite balance. The board picture alone does not establish property prices or
color-group IDs; visible tax text is unresolved, Sprint purchase/rent semantics are
unclear, and approved card data is unavailable. These mechanics remain explicit
blockers rather than inferred content.
