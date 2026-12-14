# STAMonopoly Backend Project Context

> **Verified snapshot:** 2026-12-13 (local date). GitHub records the latest backend
> milestone events on 2026-12-14 UTC. Recheck source, GitHub, and worktree state before
> relying on time-sensitive details below.

This is the backend onboarding and implementation-status reference. It is not a
requirements source and does not replace the authoritative project documents or active
GitHub issue.

## Authority and scope

- [`README.md`](README.md) defines project requirements and architecture.
- [`RULEBOOK.md`](RULEBOOK.md) is authoritative for gameplay.
- [`WORKFLOW.md`](WORKFLOW.md) governs issue scope, validation, review, and completion.
- [`TASKS.md`](TASKS.md) is the high-level roadmap, not an execution queue.
- The assigned GitHub issue defines active task scope and acceptance criteria.
- This context is a verified backend snapshot only; it cannot change the above
  authorities.

STAMonopoly is a school-themed Monopoly adaptation for students. The approved play
mode is hot-seat on one shared computer; the initial backend supports one in-memory
game session. The finished product is intended to be browser-playable on school
Chromebooks, but production delivery and backend/frontend integration are not yet
implemented.

The owner primarily directs the project and handles backend work; a teammate primarily
handles UI/UX and frontend work. Coordinate ownership and agree on an integration/API
contract before overlapping changes. The UI must not duplicate authoritative game
rules; no such contract currently exists.

## Backend technology and local commands

The approved backend stack is Java 25, Spring Boot, Maven, and JUnit 5. The current
`backend/pom.xml` configures Spring Boot 3.5.9, Java release 25, the Spring Boot
starter, and `spring-boot-starter-test` (which provides JUnit 5 test support).

Run these commands from the repository root:

```powershell
mvn -f backend/pom.xml clean verify
mvn -f backend/pom.xml spring-boot:run
```

Local environment observed during the audit (not project-wide minimums): Windows 11
x64, Oracle Java 25.0.2, and Maven 3.9.16.

## Current backend architecture

### Application and package responsibilities

- `com.stamonopoly.backend.BackendApplication` is the Spring Boot entry point.
- `domain/` contains Spring-independent game data and validation.
- `engine/` contains game setup and turn-order state transitions.
- `api/package-info.java` reserves a future communication boundary; it contains no
  controllers, endpoints, or request/response contract.
- `src/test/` contains the Spring context test and game-engine unit tests.

The game engine is the authority for game rules. Domain and engine classes must
remain independent of Spring and the UI and be deterministic/testable where practical.

### Domain model and initial state

- `BoardPosition` currently contains only `GO`.
- `Player` stores a positive internal ID, nonblank name, piece, integer balance, and
  board position.
- `PlayerSetup` accepts a name and piece; it has no dice-result input.
- `GamePiece` is an artwork-independent identifier.
- `PieceInventory.approved()` is an immutable catalog containing exactly:
  `mouse` — Mouse, `keyboard` — Keyboard, `speaker` — Speaker, `headphones` —
  Headphones, `usb_stick` — USB Stick, and `controller` — Controller.
- `GameState` stores players and a `TurnOrder`; its collections are copied to
  immutable snapshots and it validates unique player IDs/pieces and matching turn
  order membership.
- `DiceRoll` validates two values from 1 through 6 and stores their sum.
- `TurnOrder` stores participating player IDs and rolls. It is complete only when
  all players have rolled, orders total groups descending, and retains tied rolls in
  unresolved groups. `isResolved()` remains false while ties exist.
- The starting balance is represented as `$1,500`; the Rulebook's physical bill
  denominations are not modeled.

### Game engine behavior and validation

`GameEngine.createInitialState(List<PlayerSetup>)` accepts 2–6 players, rejects
null/invalid setup, blank names, unknown pieces, and duplicate piece selections, then
assigns sequential unique IDs and initializes each player at GO with $1,500. Duplicate
player names are allowed because the Rulebook does not require names to be unique.

Each `GameEngine` instance holds one current in-memory game. Calling
`rollForTurnOrder(playerId)` requests a roll without accepting caller-supplied dice.
The normal source generates each die using `ThreadLocalRandom`; the injectable
`IntSupplier` allows deterministic tests. Invalid source values are rejected through
`DiceRoll` validation. Unknown players and repeated rolls are rejected. Turn-order
groups cannot be requested before all players roll. No tie-breaker is implemented.

This is a domain/engine capability, not a complete Spring service: the application
does not yet expose the engine as an HTTP API or establish application-level session
management.

## Backend/API and frontend integration boundary

There are no HTTP endpoints, controllers, API schemas, serialization contract,
frontend client, or integrated session lifecycle. The `api` package is a placeholder.
Do not assume REST paths, request/response fields, error formats, or transport details.

When API integration is assigned, define its contract in an approved issue before
implementation. The API layer should adapt inputs/outputs and invoke the engine; it
must not independently implement game rules. Keep the shared-computer, single-session
scope unless the owner approves a change. The future UI is a separate workstream and
must consume authoritative engine state through an agreed contract rather than
calculate rules itself.

No database, persistence strategy, authentication, accounts, networking, or hosting
decision is approved. The current in-memory state is lost when the owning process or
engine instance is discarded. Seek approval before adding persistence or expanding
session scope.

## Confirmed gameplay requirements and backend implementation status

`RULEBOOK.md` is the gameplay authority. Unless an approved custom rule says
otherwise, it specifies traditional Monopoly rules.

| Backend area | Confirmed requirement | Current status |
| --- | --- | --- |
| Player initialization | 2–6 players, unique piece, $1,500, GO | Implemented and tested |
| Approved piece identities | Exactly the six IDs/names above | Implemented; IDs are not mapped to artwork |
| Initial turn order | Each player rolls two d6; totals ordered highest to lowest | Backend-generated rolls and descending groups implemented |
| Tied initial rolls | No rulebook tie-breaker | Kept unresolved; no arbitrary ordering |
| Starting cash denominations | Rulebook §2.2 specifies 27 bills totaling $1,500 | Balance only; denominations not modeled |
| Initial board state | Properties unowned, houses/hotels in bank, shuffled decks, players outside Pygame | Not implemented |
| Gameplay turns and movement | Rulebook §§3–4 | Not implemented |
| Board spaces, property ownership, purchases, auctions, rent, buildings, mortgages | Rulebook §§5–9 | Not implemented |
| Cards and Pygame | Rulebook §§10–11 | Not implemented |
| Trading, bankruptcy, special cases, win/game-over | Rulebook §§12–15 | Not implemented |
| Engine consistency and deterministic testing | Rulebook §16 | Requirements; current coverage is limited to setup and initial turn order |
| Custom board/card data | Rulebook §17 requires approved source data; ambiguity must not be invented | No backend data manifests or schemas are present in this checkout |

The current backend does not implement movement dice, purchases, property ownership,
bank transactions, rent, cards, Pygame mechanics, trading, bankruptcy, or victory
handling. Documentation of a rule is not evidence that the rule is implemented.

## Testing and recorded validation

Backend tests are in:

- `backend/src/test/java/com/stamonopoly/backend/BackendApplicationTest.java` —
  Spring application context startup.
- `backend/src/test/java/com/stamonopoly/backend/engine/GameEngineTest.java` —
  player setup boundaries, names, balances/GO, approved/duplicate/unknown pieces,
  caller input shape, generated and controlled dice, invalid/repeated rolls,
  incomplete turn order, descending groups, and unresolved ties.

Recorded validation:

- Issue #6: `mvn -f backend/pom.xml clean verify` passed with 4 tests and no failures,
  errors, or skips; `mvn -f backend/pom.xml spring-boot:run` reported
  `Started BackendApplication` on Java 25.0.2; `git diff --check` passed.
- Issue #7 final verification: `mvn -f backend/pom.xml clean verify` passed with 13
  tests, 0 failures, 0 errors, and 0 skipped; `git diff --check` passed. The owner
  recorded independent QA as passing all acceptance areas on Issue #7.

These are historical results from the corresponding milestones, not fresh test runs
after later changes. Run only the checks required by the active issue and do not claim
historical evidence as a current run.

## Completed backend milestones

| Issue / PR | Delivered and verified | GitHub status |
| --- | --- | --- |
| [Issue #6](https://github.com/Dhinman278/STAMonopoly/issues/6) / [PR #8](https://github.com/Dhinman278/STAMonopoly/pull/8) | Java 25/Spring Boot/Maven foundation; application entry point; domain, engine, and placeholder API packages; initial 2–6 player state at GO with $1,500 | PR #8 merged at `b8049bec975b40e7341cd3c62351cc49f4768c3a`; Issue #6 Closed/Completed, Project #5 `Done` |
| [Issue #7](https://github.com/Dhinman278/STAMonopoly/issues/7) / [PR #10](https://github.com/Dhinman278/STAMonopoly/pull/10) | Player names/IDs/pieces, approved inventory, backend-generated initial dice rolls, descending groups, unresolved ties | PR #10 merged at `b9000c2d9b7d67474591c53508fb3ef9b7d1efe6`; Issue #7 Closed/Completed, Project #5 `Done`; owner acceptance and QA pass recorded on the issue |

Issue #6's Builder handoff explicitly reported that independent QA had not yet run.
No later independent QA report was found in the Issue #6 comments or PR #8 review
records examined. Its current Closed/Done status is verified, but should not be used
to claim independent QA evidence that is not recorded there.

## Backend priorities and dependencies

No open GitHub issue currently assigns additional backend mechanics. The remaining
Rulebook mechanics are future scope, not active assignments.

Recommended issue-driven order, subject to owner approval and verified dependencies:

1. Establish approved, structured board/property and card data (and schemas) before
   mechanics that depend on custom prices, rents, groups, card effects, or assets.
   The current checkout has no backend board/card manifests or schemas; the Rulebook
   says missing custom data must be documented rather than invented.
2. Create focused engine issues for initialization of full board/bank/deck state,
   movement and space resolution, then the remaining economy, cards, Pygame, trading,
   bankruptcy, and win conditions. Follow Rulebook dependencies and avoid bundling
   unrelated mechanics.
3. Define an API contract and single-session lifecycle in an approved integration
   issue before connecting the separately owned UI. Keep the engine authoritative.
4. Consider persistence or deployment only if explicitly approved; neither is part of
   the current single-session backend foundation.

These are sequencing recommendations, not new issue scope or authorization to begin.
Use `TASKS.md` as a roadmap and obtain an assigned GitHub issue before implementation.
Issue #9 is a UI-only placeholder-panel issue and explicitly does not depend on Issue
#7 or require engine integration; it is not an active backend assignment.

## Unresolved backend questions and constraints

- Initial turn-order ties remain unresolved because the Rulebook does not define a
  tie-breaker.
- Property prices, rent schedules, groups, mortgage/building costs, tax data, and
  card contents/effects need approved source data; no values may be guessed.
- Whether to model cash denominations in backend state beyond the current balance is
  not implemented and should be scoped by an issue before changing the model.
- API protocol, endpoints, request/response/error shapes, and session ownership have
  not been designed or approved.
- Persistence, multiple sessions, authentication, separate-device play, networking,
  and deployment are not approved.
- The backend has no finalized property/card manifest schema. Coordinate approved
  data shape with architecture and content-extraction work before consumers depend
  on it.

## Workspace note at snapshot

The checkout is `feature/game-setup` at
`46dfcccd605fd761ec04de41eb5fc16c759cf5a2`, one commit behind `origin/main` at
`b9000c2d9b7d67474591c53508fb3ef9b7d1efe6`. Documentation changes from workflow
optimization and context work are uncommitted. Preserve and inspect them before any
further work; this note is time-sensitive.
