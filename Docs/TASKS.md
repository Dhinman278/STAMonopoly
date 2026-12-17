# STAMonopoly — Development Roadmap

This document is the high-level, incomplete development roadmap and dependency
inventory for STAMonopoly. It is not a complete specification or the active work
queue. Follow [`WORKFLOW.md`](WORKFLOW.md): turn a roadmap item into a GitHub issue
before assigning it, and track active ownership, scope, acceptance criteria, and
completion on that issue and the existing Project #5 board. Add the issue number/link
beside its roadmap entry. These checkboxes indicate roadmap-item completion only;
they do not duplicate GitHub issue or board status. Do not assume unchecked items
are ready or independently approved for implementation.

For verified implementation status and onboarding context, see
[`PROJECT_CONTEXT.md`](PROJECT_CONTEXT.md). That snapshot does not replace this
roadmap or the requirements authorities.

Actionable assignment and status authority: GitHub issue.
Progress view: [STAMonopoly Project Board #5](https://github.com/users/Dhinman278/projects/5).
Supplemental, issue-linked specifications (if needed): `tasks/`.

## Roadmap Completion Legend

- `[ ]` Roadmap item is not yet complete (regardless of its linked issue's current status).
- `[x]` Roadmap item's full objective is complete; its acceptance and evidence are recorded in the linked issue(s).

---

# PHASE 0 — PROJECT INSPECTION

### TASK 0.1 — Review Existing Project

- [ ] Read `Docs/README.md` and `.github/copilot-instructions.md`.
- [ ] Examine the existing repository structure.
- [ ] Inventory available assets.
- [ ] Identify existing code and dependencies.
- [ ] Identify missing files and development prerequisites.
- [ ] Establish an initial implementation plan.

**Acceptance Criteria:**
- Existing project contents are understood.
- Missing requirements and dependencies are documented.
- No original assets or existing functionality are unnecessarily modified.

### TASK 0.2 — Formalize Issue-Driven Development Workflow — [#2](https://github.com/Dhinman278/STAMonopoly/issues/2)

- [ ] Establish and validate the issue-driven assignment process, existing Project #5 status mapping, specialist handoffs, QA, and completion reporting.

---

# PHASE 1 — ASSET PREPARATION

### TASK 1.1 — Inventory Raw Assets

- [ ] Examine all files in `assets/raw/`.
- [ ] Categorize board artwork, cards, currency, tokens, and other assets.
- [ ] Record missing or ambiguous information.

**Acceptance Criteria:**
- All available assets are inventoried.
- Missing or ambiguous assets are documented.

### TASK 1.2 — Create Board Manifest

- [ ] Extract available board-space information.
- [ ] Normalize property names, prices, rents, and other information.
- [ ] Associate spaces with their artwork.
- [ ] Create `assets/manifest/board.json`.

**Acceptance Criteria:**
- All identified board spaces are represented.
- No missing values are fabricated.
- The manifest follows its established schema.

### TASK 1.3 — Create Card Manifest

- [ ] Extract Chance and Community Chest cards.
- [ ] Identify and normalize card effects.
- [ ] Associate cards with their artwork.
- [ ] Create `assets/manifest/cards.json`.

**Acceptance Criteria:**
- All identified cards are represented.
- Card effects are structured consistently.
- Ambiguous effects are documented.

---

# PHASE 2 — ARCHITECTURE

### TASK 2.1 — Establish Game Data Structures
### TASK 2.2 — Define Game Rules
### TASK 2.3 — Design Engine Interfaces
### TASK 2.4 — Establish JSON Schemas
### TASK 2.5 — Document Implementation Architecture

---

# PHASE 3 — CORE GAME ENGINE

### TASK 3.1 — Initialize Game State — [#6](https://github.com/Dhinman278/STAMonopoly/issues/6)
### TASK 3.2 — Implement Dice and Movement — [#11](https://github.com/Dhinman278/STAMonopoly/issues/11)
### TASK 3.3 — Implement Property Purchasing — [#13](https://github.com/Dhinman278/STAMonopoly/issues/13)
### TASK 3.4 — Implement Rent Calculations — [#13](https://github.com/Dhinman278/STAMonopoly/issues/13)
### TASK 3.5 — Implement Turn Management — [#13](https://github.com/Dhinman278/STAMonopoly/issues/13)

---

# PHASE 4 — ADVANCED MECHANICS

### TASK 4.1 — Implement Chance and Community Chest — [#13](https://github.com/Dhinman278/STAMonopoly/issues/13)
### TASK 4.2 — Implement Jail — [#13](https://github.com/Dhinman278/STAMonopoly/issues/13)
### TASK 4.3 — Implement Property Development — [#13](https://github.com/Dhinman278/STAMonopoly/issues/13)
### TASK 4.4 — Implement Trading — [#13](https://github.com/Dhinman278/STAMonopoly/issues/13)
### TASK 4.5 — Implement Bankruptcy and Elimination — [#13](https://github.com/Dhinman278/STAMonopoly/issues/13)

---

# PHASE 5 — USER INTERFACE

### TASK 5.1 — Build the Game Board — [#4](https://github.com/Dhinman278/STAMonopoly/issues/4)
- Issue #4 covers the visual-only prototype; it does not complete this broader roadmap task.
### TASK 5.2 — Build Player Dashboards — [#9](https://github.com/Dhinman278/STAMonopoly/issues/9) · [#14](https://github.com/Dhinman278/STAMonopoly/issues/14)
### TASK 5.3 — Implement Player Interactions
### TASK 5.4 — Implement Game Notifications

---

# PHASE 6 — TESTING AND INTEGRATION

### TASK 6.1 — Engine Unit Testing — [#13](https://github.com/Dhinman278/STAMonopoly/issues/13)
### TASK 6.2 — Full Game Simulation — [#13](https://github.com/Dhinman278/STAMonopoly/issues/13)
### TASK 6.3 — UI and Integration Testing
### TASK 6.4 — Resolve Identified Bugs
### TASK 6.5 — Final Validation — [#13](https://github.com/Dhinman278/STAMonopoly/issues/13)
### TASK 6.6 — Update Documentation

---

# PROJECT COMPLETION

- [ ] All required assets integrated.
- [ ] All manifests validated.
- [ ] All required game mechanics implemented.
- [ ] User interface fully functional.
- [ ] Automated tests passing.
- [ ] Full game simulations successful.
- [ ] No known critical bugs.
- [ ] Project documentation finalized.
