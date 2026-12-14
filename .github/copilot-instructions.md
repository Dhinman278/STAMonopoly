# STAMonopoly — Shared Repository Agent Instructions

These are shared workflow and safety rules for agents working in this repository.
They supplement, and do not replace, project requirements in `Docs/README.md`,
`Docs/RULEBOOK.md`, original assets, approved specifications, or the specialist
instructions in `.github/agents/`.

## Project and workflow sources

- Read `Docs/WORKFLOW.md` for the issue-driven process, source-of-truth boundaries,
  specialist handoffs, Project #5 status mapping, QA, and completion.
- GitHub issues are the active assignment and acceptance-criteria authority.
- `Docs/TASKS.md` is an incomplete roadmap and issue-link/completion index, not an
  execution queue or active task-status tracker.
- `tasks/` may contain only optional issue-linked supplemental specifications; it is
  not a parallel backlog and cannot override an issue.
- Use the existing [STAMonopoly Project Board #5](https://github.com/users/Dhinman278/projects/5)
  as the progress view. Do not create a duplicate board.
- Keep approved product requirements and custom game content unchanged unless
  explicitly approved. Never invent school-specific content or game mechanics.

## Assignment and ownership

- Work only on the GitHub issue explicitly assigned by the Orchestrator. Use the
  issue number as the stable task identifier and read its dependencies, scope,
  deliverables, measurable acceptance criteria, validation, and report requirements
  before starting.
- Preserve the established sequential specialist pipeline: Manifest when original
  source data is needed, Architect when design/interface work is needed, Builder for
  implementation, and independent QA/review before completion. Orchestrator
  coordinates the stages; a stage may be marked not applicable with a reason when
  it is not needed. Do not bypass dependencies or bundle unrelated issues.
- Do not broaden an issue or change its acceptance criteria without an approved
  scope update. Record blockers, handoff evidence, validation results, and decisions
  on the same issue.
- Keep the issue Open while work, blockers, fixes, or review remain. The Orchestrator
  alone coordinates Project #5 status and may close an issue only after verifying
  completion, required QA/review, and explicit closure approval from the requester or
  authorized user. Ordinary PRs use `Relates to #<number>`; closing keywords require
  the pre-merge checks and recorded approval in `Docs/WORKFLOW.md`. Use the existing
  board statuses exactly as documented there.

## Delivery and verification

- Follow the assigned specialist instructions in `.github/agents/`.
- Preserve original assets and follow the approved architecture and manifests.
- Run the validation commands/checks specified by the issue and repository. Do not
  invent a language, framework, dependency, build tool, or command when none is
  established; ask or record the blocker.
- Report only checks actually run, with actual results. Distinguish passed, failed,
  skipped, and blocked validation.
- For code changes, link the pull request to the issue and report its validation and
  QA evidence. Do not claim completion before required review and merge.

## AI Efficiency Rules

- Use the smallest relevant repository context.
- Do not inspect the entire repository unless necessary.
- Do not delegate to other agents unless explicitly requested.
- Do not repeat work that has already been verified.
- Do not rewrite unrelated files.
- Do not create unnecessary documentation.
- Prefer existing tools and automated tests over additional AI reviews.
- Implement one clearly defined milestone at a time.
- Run only relevant tests after changes.
- Fix confirmed failures rather than repeatedly auditing successful work.
- Keep final reports concise: files changed, tests run, results, blockers.
- Never claim a test passed unless it was actually executed.
- Ask before making architectural decisions that have not been approved.