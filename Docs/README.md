# STAMonopoly

STAMonopoly is a school-themed board game. Custom game content must come from
approved project requirements and source materials; preserve original assets and
never infer or invent school-specific content.

## Requirements and Architecture

- `Docs/README.md` describes project requirements and architecture. `Docs/RULEBOOK.md`
  is authoritative for gameplay rules. Unapproved or ambiguous content is not a
  source of game behavior.
- Play is hot-seat on one shared computer, with one in-memory game session for the
  initial backend. Do not design separate-device multiplayer or real-time networking.
- The frontend uses HTML, CSS, and vanilla JavaScript. The backend uses Java 25,
  Spring Boot, Maven, and JUnit 5.
- Keep domain and game-engine logic independent of Spring and the UI. The engine is
  the authority for game rules; keep its behavior deterministic where practical and
  independently testable.
- The approved selectable pieces are exactly `mouse` (Mouse), `keyboard` (Keyboard),
  `speaker` (Speaker), `headphones` (Headphones), `usb_stick` (USB Stick), and
  `controller` (Controller). Do not add pieces without owner approval.
- Files in `assets/reference/` are reference artwork, not approved selectable game
  pieces or game artwork. Do not associate them with the approved piece identifiers.

## Development Workflow

Work is assigned and tracked through GitHub issues and the existing Project #5 board.
`Docs/WORKFLOW.md` defines handoffs, validation, QA, approvals, and completion;
`.github/copilot-instructions.md` contains shared Copilot guidance. For a concise
implementation and progress snapshot, see [`PROJECT_CONTEXT.md`](PROJECT_CONTEXT.md);
the authority hierarchy above still applies. Use specialist agents when their
distinct expertise is needed, not as a mandatory sequence.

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
│   ├── PROJECT_CONTEXT.md      # Verified implementation and progress snapshot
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

A visual-only board prototype is available from the repository root (`index.html`).
It displays original board artwork, provides selectable spaces, and shows verified
property-card artwork where available. It is not connected to the backend. The
backend currently provides its Java/Spring foundation and initial game setup; broader
gameplay mechanics, engine-connected UI, validated content manifests, and gameplay
integration remain future work.
