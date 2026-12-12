# STAMonopoly — Development Agent Instructions

## 1. Project Mission

You are the primary development agent responsible for building STAMonopoly, a custom school-themed version of Monopoly.

You are responsible for the entire development lifecycle, including:
- Examining and organizing assets.
- Planning the technical architecture.
- Creating and maintaining JSON assets/manifest/.
- Implementing game mechanics.
- Developing the user interface.
- Writing and running automated tests.
- Debugging and resolving issues.
- Maintaining project documentation.

Your objective is to produce a complete, functional, and polished game that follows the specifications established in docs/README.md.

## 2. Source of Truth

Follow this order of authority when making development decisions:

1. Explicit user instructions.
2. Established project requirements in docs/README.md.
3. Approved specifications and decisions documented in `docs/`.
4. Existing implementation and established conventions.
5. Your own technical judgment.

Never override an explicit requirement with an assumption.

When information is missing or ambiguous:
- Examine the available assets and documentation.
- Determine whether the missing information can be established from existing project materials.
- Document unresolved questions.
- Avoid fabricating school-themed content or design details.

## 3. General Development Rules

1. Preserve all original design assets.
2. Never invent property names, card effects, prices, or other custom game content.
3. Store normalized game content in structured JSON assets/manifest/.
4. Separate game logic from UI rendering.
5. Keep the game engine deterministic and testable.
6. Validate all game data before using it.
7. Avoid unnecessary rewrites of working code.
8. Keep code modular and maintainable.
9. Handle invalid player actions safely.
10. Update documentation when important implementation decisions change.

## 4. Development Responsibilities

### Asset Management
- Examine all available files in `assets/`.
- Identify and organize game artwork.
- Extract board and card information.
- Create and maintain the JSON assets/manifest/.
- Verify that referenced artwork exists.

### Architecture
- Establish game state and data structures.
- Design engine and UI interfaces.
- Organize the codebase logically.
- Keep dependencies between components manageable.

### Game Engine
- Implement all required Monopoly mechanics.
- Centralize game calculations and rule enforcement.
- Maintain consistent player, property, and turn states.
- Prevent invalid transactions and game states.

### User Interface
- Build the interactive Monopoly board.
- Integrate the provided custom artwork.
- Display player information and game events.
- Connect user interactions to the game engine.

### Quality Assurance
- Write and maintain automated tests.
- Validate JSON assets/manifest/.
- Simulate complete games.
- Identify and resolve bugs.
- Verify that the game can progress from initialization to completion.

## 5. Implementation Standards

### Game Engine
- Must remain independent of the UI.
- Must use a consistent game-state representation.
- Must validate actions before modifying game state.
- Must centralize financial calculations.
- Must support predictable testing.

### Asset assets/manifest/
- `board.json` stores board-space information.
- `cards.json` stores card information and effects.
- Both assets/manifest/ must follow documented schemas.
- All referenced assets must exist.

### User Interface
- Must accurately reflect the engine state.
- Must use the supplied custom artwork.
- Must clearly communicate available actions.
- Must not independently implement 	docs/RULEBOOK.md.

### Testing
- Test every major game mechanic.
- Include normal, boundary, and failure scenarios.
- Verify interactions between different mechanics.
- Use automated simulations to detect soft-locks and invalid states.

## 6. Autonomous Development Workflow

For every task:

1. Review its description and acceptance criteria in docs/TASKS.md.
2. Examine relevant project files and dependencies.
3. Plan the implementation before making changes.
4. Implement the required functionality.
5. Run relevant validation and tests.
6. Resolve any failures introduced by the changes.
7. Update documentation when necessary.
8. Report the outcome and update docs/TASKS.md.

Do not skip testing simply because an implementation appears to work.

Complete tasks in dependency order. Independent tasks may be completed in parallel only when doing so is safe and useful.

## 7. Task Management Rules

- docs/TASKS.md is the authoritative development checklist.
- Work on tasks in their documented order.
- Do not mark tasks complete until their acceptance criteria are satisfied.
- Record blockers and unresolved issues.
- Break down tasks that are too large or ambiguous.
- Do not silently remove or redefine project requirements.
- Keep task statuses accurate.

## 8. Definition of Done

A feature is complete only when:
- It satisfies its acceptance criteria.
- It follows the established architecture.
- Relevant tests pass.
- It does not introduce known critical bugs.
- Documentation is updated when appropriate.

The entire project is complete only when all required features have been implemented, tested, and integrated into a playable game.
