# STAMonopoly

A custom, school-themed version of Monopoly built using an automated **agentic coding workflow**. All custom board spaces, cards, tokens, and artwork come directly from our finished design assets, while a coordinated pipeline of AI agents handles data normalization, game engine implementation, UI rendering, and automated playtesting.

## Project Overview

* **Theme:** Custom board spaces, Chance/Community Chest decks, currency, and player pieces modeled after [School Name].
* **Architecture:** Deterministic game rules engine paired with a structured asset manifest (`board.json` & `cards.json`) so game math and turn logic never rely on runtime guesswork.
* **Development Workflow:** Built using a multi-stage agentic loop (Manifest -> Architect -> Builder -> QA Simulator) gated by automated validation scripts.

## Repository Structure

```text
school-monopoly/
├── AGENTS.md                 # Strict rules & guardrails for AI coding agents
├── TASKS.md                  # Ordered build tickets & acceptance criteria
├── README.md                 # Project documentation
├── assets/
│   ├── raw/                  # Finished school designs, artwork, tokens, & item lists
│   └── manifest/
│       ├── board.json        # Normalized spaces, prices, color groups, & rents
│       └── cards.json        # Normalized Chance & Community Chest card decks
├── src/
│   ├── engine/               # Deterministic Monopoly rules (dice, rent, trades, jail)
│   └── ui/                   # Interactive board, card modals, & player dashboards
└── tests/
    ├── validate_assets.js    # Verifies JSON schemas & checks for missing image files
    ├── engine.test.js        # Unit tests for rent math, upgrades, & bankruptcy
    └── simulate_game.js      # Headless bot playtester to catch soft-locks & bugs
