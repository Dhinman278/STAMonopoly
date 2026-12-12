# STAMonopoly — GitHub Issue Workflow

This document defines how approved roadmap work is assigned, delivered, reviewed, and
tracked. It does not change game requirements, rules, assets, or the specialist pipeline.

## Sources of truth and tracking

Use each system for one purpose:

1. **Project requirements:** `Docs/README.md`, `Docs/RULEBOOK.md`, original assets,
   and approved specifications remain authoritative for what the game must be. A task
   issue cannot silently change those requirements.
2. **Active task scope and acceptance:** the **GitHub issue** is the canonical,
   reviewable assignment for one unit of work. Its approved body defines the objective,
   dependencies, scope, deliverables, measurable acceptance criteria, validation, and
   reporting requirements. Keep implementation-specific supplemental specifications in
   `tasks/` only when needed; name them with the same issue number and link them from
   the issue. They may clarify how to meet the issue, but must not create conflicting
   scope or acceptance criteria. Update the issue first when scope or acceptance needs
   approval; update linked documentation to match.
3. **Roadmap inventory:** `Docs/TASKS.md` remains a high-level, incomplete roadmap and
   dependency overview—not an execution queue or a second active-status tracker.
   Convert a roadmap item into a GitHub issue before assigning work. Add the issue
   number/link beside the roadmap item and use its checkbox only to indicate whether
   the roadmap item is complete (not whether its issue is in progress). Do not use
   `tasks/` as a parallel backlog.
4. **Progress view:** use the existing
   [STAMonopoly Project Board #5](https://github.com/users/Dhinman278/projects/5).
   It is a view of GitHub issues, not another requirements or task source. Add the
   issue to that board and keep its Status field synchronized with the issue lifecycle
   below. Do not create another board or change project settings for this workflow.

The issue number is the stable task identifier. Use it in any supplemental filename,
branch/PR title or description, roadmap reference, and completion report. Link the
issue, supplemental specification, and PR to one another as applicable.

## From proposal to an assigned issue

1. **Propose and refine:** the Orchestrator checks `Docs/TASKS.md`, the requirements,
   existing issues, current implementation, and dependencies. Split large or ambiguous
   work into independently reviewable issues. Do not open an issue for invented game
   content or an unapproved requirement.
2. **Establish prerequisites:** list every blocking issue by number and link. State
   what evidence makes each prerequisite complete. Order dependent work; do not start
   it while a blocking issue is unresolved. Independent work may proceed only when
   files and interfaces do not conflict.
3. **Create the assignment:** use
   `.github/ISSUE_TEMPLATE/development-task.md`. Record the specialist role responsible
   for delivery, a human GitHub assignee when available, objective, dependencies,
   included and excluded scope, expected files, deliverables, observable acceptance
   criteria, exact applicable validation, and the required completion report. Keep
   acceptance criteria testable and specific. Link relevant requirements, roadmap
   items, design decisions, and supplemental `tasks/` specification, if any.
4. **Prepare the work view:** add the issue to Project #5 with Status `Backlog`.
   The Orchestrator reviews completeness and prerequisites. Move it to `Ready` only
   when the issue is actionable, owner is clear, and dependencies are satisfied.
   Add `#<issue-number>` and the issue URL to the corresponding roadmap item in
   `Docs/TASKS.md`.
5. **Assign one issue at a time:** the Orchestrator selects a Ready issue in dependency
   order and explicitly hands it to the relevant specialist. Existing sequential
   agent-ticket rules remain in force: one issue assignment at a time per workstream;
   do not skip ahead, bundle unrelated issues, or treat the first unchecked roadmap
   box as an assignment.

## Roles and specialist handoffs

- **Orchestrator:** owns planning and coordination; checks issue quality and
  prerequisites, assigns a specialist, maintains the Project #5 Status and roadmap
  links, handles scope decisions and blockers, requests review, verifies evidence,
  obtains explicit closure approval from the requester or authorized user, and closes
  the issue only after completion conditions are met. The Orchestrator does not
  replace specialist review with an unverified completion claim.
- **Manifest:** inspects supplied original assets and performs only assigned
  manifest/content extraction or validation. Reports ambiguity rather than inventing
  content; hands validated data and findings to the Architect/Orchestrator.
- **Architect:** resolves approved technical design and interfaces before dependent
  implementation; coordinates manifest schema questions; supplies implementation
  specifications and dependencies. Does not implement Builder-assigned features or
  silently approve requirements.
- **Builder:** implements only the assigned, approved issue scope after prerequisites
  and interfaces are ready; reports changed files, validation evidence, and remaining
  risks; hands implementation to QA/review without self-approving it.
- **QA Simulator:** independently validates assigned acceptance criteria, executes
  required checks, and records pass/fail/blocked/skipped results and reproducible
  defects. QA reports defects to the Orchestrator; Builder owns implementation fixes.

The normal dependency path is **Manifest (when source data is needed) → Architect
(when design/interface decisions are needed) → Builder → QA/review → Orchestrator**.
The Orchestrator records a role as not applicable, with the reason, on the issue when
that stage is not needed. This preserves the existing four-specialist pipeline
without forcing irrelevant work. A specialist may not take over another role's
responsibility merely to bypass a dependency or review.

## Issue and Project Board lifecycle

The Project #5 `Status` field is the single progress/status view. GitHub Open/Closed
state records whether the assignment remains active. Use these mappings:

| Project #5 Status | GitHub issue state | Meaning and action |
| --- | --- | --- |
| `Backlog` | Open | Proposed/refining or waiting for prerequisites; not assigned for execution. |
| `Ready` | Open | Scope, owner, validation, and dependencies are clear; eligible for assignment. |
| `In progress` | Open | The named specialist is actively working on the issue. |
| `In review` | Open | Implementation/deliverables are awaiting independent QA and/or required review. |
| `Done` | Closed | Acceptance criteria passed, required QA/review and reporting are complete, and any associated PR is merged. |

If work is blocked, leave the issue **Open**, add a `blocked` label if that label is
available (do not create labels as part of this workflow), and comment with the exact
blocker, dependency link, impact, owner for resolution, and next step. Keep the board
at the truthful current stage: use `Backlog` if it is blocked before starting, and
retain `In progress` or `In review` if work/review is blocked mid-stage. Do not leave
a pre-start blocked issue `Ready`, mark blocked work `Done`, or imply it is executable.
The Orchestrator records the blocker in `Docs/TASKS.md` only as a roadmap note where
useful, then resumes the same issue when cleared. Do not create a duplicate issue
just to represent a handoff or blocker.

Ordinary PRs must reference issues with the non-closing form `Relates to #<number>`.
Do not use GitHub closing keywords (`Closes`, `Fixes`, or `Resolves`) by default.
They may be used only when the Orchestrator has verified every acceptance criterion,
required QA/review is complete, explicit closure approval is recorded on the issue,
and the board can be set to `Done` when the PR merges. Otherwise, keep the issue open
with a non-closing reference and let the Orchestrator close it manually after merge,
final verification, and approval. No specialist or automation may independently
authorize issue closure.

On specialist handoff, the current owner posts a concise issue comment containing
completed work, files/outputs, validation and results, unresolved questions/blockers,
and the next specialist requested. The Orchestrator updates the board status and
confirms the next owner/dependencies before the next stage begins. Keep the issue
Open through review and corrections.

## QA, review, completion, and traceability

1. Builder attaches or records the exact checks required by the issue and hands off
   evidence; do not report unrun checks as passing.
2. QA independently checks each acceptance criterion and reports actual commands,
   results, and passed/failed/blocked/skipped counts. If a criterion fails, QA reports
   reproducible evidence; the Orchestrator returns the same issue to `In progress`
   and assigns the fix to Builder. Keep fixes and regression results on that issue.
3. For code changes, create a PR that references the issue with `Relates to #<number>`
   by default. A closing keyword may be used only under the closure-approval conditions
   above; otherwise, the PR must not auto-close the issue. Include the issue link,
   concise implementation summary, validation results, and known limitations. Do not
   claim completion until required review has passed and the PR is merged. For non-code
   work, record an equivalent review/approval and deliverable links in the issue.
4. The specialist's final issue comment follows the issue's completion-report fields:
   issue ID/status, summary, deliverables and files changed, checks run/results,
   acceptance-criteria results, known issues/limitations, and remaining blockers.
   The Orchestrator verifies the report and issue/PR links, updates the matching
   `Docs/TASKS.md` roadmap checkbox only when the roadmap item is genuinely complete,
   and obtains explicit closure approval before setting board Status `Done` and closing
   the issue. If a closing keyword was not authorized before merge, close it manually
   only after these checks.

Do not close an issue with unmet criteria, unreported validation, unresolved required
QA, an unmerged associated PR, or without explicit closure approval from the requester
or authorized user. If its approved scope must change, document the reason and obtain
agreement before editing the issue; re-check dependencies and supplemental
specifications, and keep the board and roadmap index consistent.

## Templates and repository paths

- New actionable work: `.github/ISSUE_TEMPLATE/development-task.md`
- Issue template configuration: `.github/ISSUE_TEMPLATE/config.yml`
- Pull request traceability: `.github/pull_request_template.md`
- Roadmap index: `Docs/TASKS.md`
- Optional issue-linked technical specifications: `tasks/`
- Specialist instructions: `.github/agents/{orchestrator,manifest,architect,builder,qa}.agent.md`
- Shared repository agent guidance: `.github/copilot-instructions.md`
- Existing progress board: [Project #5](https://github.com/users/Dhinman278/projects/5)
