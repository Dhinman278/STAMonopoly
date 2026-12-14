# STAMonopoly

A custom, school-themed version of Monopoly built using an automated **agentic coding workflow**. All custom board spaces, cards, tokens, and artwork come directly from our finished design assets. The coordinated agent pipeline is intended to guide data normalization, game-engine implementation, UI rendering, and automated playtesting as those systems are developed.

## Project Overview

* **Theme:** Custom board spaces, Chance/Community Chest decks, currency, and player pieces modeled after [STA].
* **Architecture:** Deterministic game rules engine paired with a structured asset manifest (`board.json` & `cards.json`) so game math and turn logic never rely on runtime guesswork.
* **Development Workflow:** The specialist pipeline is Manifest -> Architect -> Builder -> QA Simulator, coordinated by the Orchestrator. The issue-driven process is documented in [WORKFLOW.md](WORKFLOW.md); game validation scripts are planned deliverables.

## Current Repository Structure

```text
STAMonopoly/
├── index.html                # Visual-only selectable board prototype
├── styles.css
├── src/
│   ├── board-data.js         # Board labels, geometry, and verified artwork mapping
│   └── board-ui.js           # Overlay rendering and information-panel selection
├── backend/                  # Java 25 / Spring Boot backend foundation
├── .github/
│   ├── agents/               # Architect, Builder, Manifest, Orchestrator, and QA agents
│   ├── ISSUE_TEMPLATE/       # Development task issue form
│   ├── copilot-instructions.md
│   └── pull_request_template.md
├── Docs/
│   ├── README.md
│   ├── RULEBOOK.md
│   ├── TASKS.md              # Project roadmap; active work is tracked in GitHub Issues
│   └── WORKFLOW.md           # Issue-driven development process
├── assets/
│   ├── raw/                  # Original design assets
│   └── reference/            # Reference game pieces and artwork
└── tasks/
    └── README.md             # Requirements for actionable task specifications
```

## Current Prototype Status

A visual-only board prototype is now available from the repository root (`index.html`). It displays the original board artwork, provides selectable spaces, and shows verified property-card artwork where available. It is not connected to the planned game engine and does not implement gameplay mechanics. The game engine, engine-connected UI, validated content manifests, and automated gameplay tests remain planned deliverables.
