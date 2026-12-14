# STAMonopoly Issue Workflow

This document governs issue assignment, delivery, review, GitHub tracking, and
completion. Project and gameplay requirements remain in `README.md`, `RULEBOOK.md`,
approved specifications, and original assets.

## Sources of truth

- `Docs/README.md` and `Docs/RULEBOOK.md` define project requirements and gameplay.
- `Docs/PROJECT_CONTEXT.md` is an orientation snapshot only; verify its time-sensitive
  status and follow the authoritative sources above.
- A GitHub issue is the active assignment and acceptance authority. It records
  objective, dependencies, scope, deliverables, measurable acceptance criteria,
  validation, and reporting needs.
- `Docs/TASKS.md` is an incomplete roadmap and issue-link index, not an execution
  queue or active status tracker. Update an existing item only when its broader
  objective is genuinely complete; do not invent entries.
- `tasks/` may contain only issue-linked supplemental specifications. It cannot
  override an issue or approved requirements.
- Project #5 is the progress view. Do not create a duplicate board or use it as a
  requirements source.

## Assigning and doing work

1. Select one actionable issue at a time. Check its acceptance criteria, dependencies,
   relevant project requirements, and only the files needed for the work.
2. Assign one specialist by default. Use Manifest for source-data extraction,
   Architect for unresolved design/interface work, Builder for implementation, and QA
   for independent validation when the milestone warrants it. A stage may be omitted
   when unnecessary; do not force a fixed handoff chain or delegate duplicate work.
3. Keep work within the approved issue scope. Get approval before changing scope or
   requirements. Do not proceed past a blocking dependency.
4. Batch related implementation, focused tests, and necessary documentation. Avoid
   broad repeated inspections, redundant successful tests, and extra planning or
   reporting artifacts without a clear need.
5. Report blockers and decisions on the same issue. Keep it open and the board at the
   truthful current status while implementation, fixes, or review remain.

Every new actionable issue should use
`.github/ISSUE_TEMPLATE/development-task.md` and identify its owner, dependencies,
scope, deliverables, testable acceptance criteria, validation, and concise report
requirements. Link relevant requirements, roadmap item, supplemental specification,
and PR where applicable. Use the issue number as the stable task identifier.

## Validation and independent QA

- Builder runs focused tests and the checks required by the issue; record exact
  commands and actual results. Run the smallest relevant checks first and the full
  required suite at meaningful milestones. Do not repeat a successful check without
  relevant changes or a specific concern.
- Independent QA is separate evidence from automated tests. Use it for meaningful or
  higher-risk milestones when required, not every trivial change. QA verifies
  acceptance criteria and reports reproducible findings; Builder owns production
  fixes. QA does not self-approve implementation or authorize issue closure.
- Reports are concise: changes and files, checks and results, acceptance status, and
  remaining blockers or decisions. Distinguish passed, failed, skipped, and blocked.

## Project #5 and issue states

Use the existing `Status` values and keep the board item aligned with the issue:

| Project Status | Issue state | Meaning |
| --- | --- | --- |
| `Backlog` | Open | Proposed, refining, or blocked before work starts |
| `Ready` | Open | Scope and dependencies are clear; ready for assignment |
| `In progress` | Open | Implementation is active |
| `In review` | Open | Awaiting independent QA and/or required review |
| `Done` | Closed | Acceptance and review complete; required PRs merged |

Add new issues to Project #5 as `Backlog`; move to `Ready` only when actionable.
If blocked, leave the issue open, record the exact blocker, impact, responsible
dependency, and next step, and use an available `blocked` label if appropriate. Do not
create labels or statuses for this process.

## Pull requests and handoffs

- Code PRs use the repository PR template and link the issue with `Relates to #<number>`
  by default. Do not use `Closes`, `Fixes`, or `Resolves` unless the Orchestrator has
  verified acceptance, required QA/review, explicit owner closure authorization, and
  the board can be synchronized at merge.
- PRs state a concise summary, exact validation results, QA/review evidence, and
  limitations. Do not claim completion before required review and merge.
- A specialist handoff records completed work, files, validation results, unresolved
  items, and the next responsible role on the issue. The Orchestrator verifies the
  evidence and coordinates fixes or review.

## Coordinated completion handoff

Complete these steps together when an issue is ready to finish:

1. Verify the issue's acceptance criteria against the implementation and recorded
   evidence.
2. Verify required tests and independent QA/review are complete; record actual
   results and any limitations.
3. Verify every associated required PR is merged.
4. Obtain explicit owner acceptance and authorization to close. QA passing is not
   owner approval; never infer or manufacture approval.
5. Record the owner's approval and concise completion evidence on the issue.
6. Update the existing Project #5 item to `Done`.
7. Close the issue with reason `completed`.
8. Update the corresponding existing `Docs/TASKS.md` checkbox only if its broader
   roadmap objective is genuinely complete. Do not invent a roadmap item.
9. Verify the issue is closed, Project #5 is `Done`, PRs are merged, and any relevant
   roadmap entry is accurate.

The Orchestrator coordinates this handoff. Do not close an issue or mark it `Done`
while required implementation, validation, QA/review, PR merge, or owner authorization
is missing. If GitHub or the board blocks a step, report the exact limitation and
leave tracking truthful; do not bypass protections or claim success without verifying.

## Repository references

- Issue template: `.github/ISSUE_TEMPLATE/development-task.md`
- PR template: `.github/pull_request_template.md`
- Shared Copilot rules: `.github/copilot-instructions.md`
- Specialist responsibilities: `.github/agents/`
- Roadmap: `Docs/TASKS.md`
- Existing board: [Project #5](https://github.com/users/Dhinman278/projects/5)
