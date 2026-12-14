# STAMonopoly — Shared Copilot Instructions

These rules apply across the repository. Project requirements live in
`Docs/README.md`; gameplay rules live in `Docs/RULEBOOK.md`; issue lifecycle and
tracking live in `Docs/WORKFLOW.md`. GitHub issues define active scope and acceptance.
`Docs/TASKS.md` is a roadmap, not an execution queue. Consult
[`Docs/PROJECT_CONTEXT.md`](../Docs/PROJECT_CONTEXT.md) for verified orientation and
current-state notes; it does not override those authorities. Use only the existing
Project #5.

## Work efficiently

- Work on one focused, assigned issue at a time. Use one agent by default; delegate
  only when distinct expertise or genuinely independent parallel work is needed.
- Give each agent only the issue, files, and project context needed for its work.
- Batch related implementation, focused tests, and necessary documentation.
- Avoid broad repository scans, repeated inspections, extra planning/reporting
  artifacts, and rerunning successful checks unless relevant changes or a concern
  justify them.
- Do not modify unrelated files or expand approved issue scope.

## Build and validate

- Follow the approved architecture, technology, rules, and content sources. Keep game
  logic independent of Spring and the UI, deterministic where practical, and testable.
- Validate inputs and meaningful edge cases. Run the smallest relevant checks first
  and required full suites at defined milestones.
- Report only evidence actually run or reliably recorded; distinguish pass, fail,
  skip, and block. Keep handoffs concise: changes, files, checks/results, blockers.
- Preserve original assets. Never invent school-specific content, rules, or approved
  assets; ask or record a blocker when requirements are unclear.

## Review and GitHub

- Builder implements and tests; QA independently reviews meaningful, higher-risk
  milestones when required. QA reports defects and does not implement production fixes.
  Automated tests and independent QA are separate evidence.
- Copilot may perform Git/GitHub actions that the user authorizes. Never infer
  permission to merge a PR or close an issue. Follow the coordinated completion
  procedure in `Docs/WORKFLOW.md`, and verify board updates before reporting success.
- Use `Relates to #<number>` for ordinary PR references. Use a closing keyword only
  when the documented workflow and explicit authorization permit it.