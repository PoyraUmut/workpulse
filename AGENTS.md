# WorkPulse Agent Instructions

WorkPulse is in **go-live closeout only**. Before acting, read [Codex Handoff](docs/ai/CODEX_HANDOFF.md), [Go-Live Remaining 25%](docs/ai/GO_LIVE_REMAINING_25.md), [Current State](docs/ai/CURRENT_STATE.md), and [Development Guide](docs/ai/DEVELOPMENT.md).

## Scope lock
- Do only the eight remaining go-live work items in docs/ai/GO_LIVE_REMAINING_25.md.
- Follow the sequence in docs/ai/CODEX_HANDOFF.md: (1) isolated legacy DB migration rehearsal, (2) office/shift monthly workforce planning pilot acceptance, (3) production deployment and real providers/backup/monitoring, (4) expert review and release gate.
- Core MVP modules, monthly workforce planning implementation, current auth/MFA/tenant baseline, and 2026 payroll MVP are closed. Do not reimplement or broaden them.
- No new modules, architecture changes, broad security hardening, payroll redesign, or unrelated refactoring.
- Fix only reproducible P0/P1 defects that block a listed acceptance criterion. Ask before adding scope.

## Safety and data
- Never run the first migration against the original/production database. Back up, validate, restore to an isolated clone, and rehearse there.
- Never invent a source Flyway version; inspect flyway_schema_history.
- Never commit secrets, .env, production dumps, backups, employee personal data, document contents, tokens, or credentials.
- Never claim a real provider, live deployment, restore drill, legal review, or pilot passed based only on CI/emulators/docs.
- Preserve tenant authorization, audit/history, API compatibility, and data integrity.
- Do not edit applied Flyway migrations; add a new migration only when a proven defect requires it.
- Do not weaken/delete tests to obtain a green build.
- Keep user changes; inspect git status before edits.

## Engineering
- Keep the existing Java 21 / Spring Boot modular monolith, PostgreSQL/Flyway, React/Vite architecture.
- Follow docs/ai/DEVELOPMENT.md and docs/ai/TESTING.md.
- Do not add code comments unless requested; preserve existing comments.
- Run focused tests for each change and report every test not run.
- Document every required manual local/server/provider action in the relevant operations document.

## Git
- Use one short-lived Codex working branch; avoid branch/PR proliferation.
- Never force-push or rewrite main; never change branch protection or delete remote branches without explicit user authorization.
- Commit focused changes and report SHA, branch, changed files, CI evidence, and remaining work.

## Completion
- Update docs/ai/GO_LIVE_REMAINING_25.md only when its acceptance evidence is actually satisfied.
- Keep planning weights unchanged when work is merely prepared, simulated, or documented.
- Report stage, work done, evidence, remaining blockers, risks/rollback, commit, and evidence-backed go-live percentage.
