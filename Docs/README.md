# STAMonopoly

A custom, school-themed version of Monopoly built using an automated **agentic coding workflow**. All custom board spaces, cards, tokens, and artwork come directly from our finished design assets. The coordinated agent pipeline is intended to guide data normalization, game-engine implementation, UI rendering, and automated playtesting as those systems are developed.

## Project Overview

* **Theme:** Custom board spaces, Chance/Community Chest decks, currency, and player pieces modeled after [STA].
* **Architecture:** Deterministic game rules engine paired with a structured asset manifest (`board.json` & `cards.json`) so game math and turn logic never rely on runtime guesswork.
* **Development Workflow:** The specialist pipeline is Manifest -> Architect -> Builder -> QA Simulator, coordinated by the Orchestrator. The issue-driven process is documented in [WORKFLOW.md](WORKFLOW.md); game validation scripts are planned deliverables.

## Current Repository Structure

```text
STAMonopoly/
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

The game engine, UI, manifests, and automated tests described in the project goals are planned deliverables and are not present in the current repository structure.
