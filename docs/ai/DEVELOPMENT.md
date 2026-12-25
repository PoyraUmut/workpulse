# Development and AI Agent Guide

## Before changing code
1. Read [README.md](../../README.md), [CURRENT_STATE.md](CURRENT_STATE.md), relevant domain docs and [TESTING.md](TESTING.md).
2. Inspect current branch, commit and working tree; do not assume stale docs/chat reflect current code.
3. Trace controller, DTO, service, repository, entity, mapper, migration, security config and tests.
4. Classify existing code KEEP / EXTEND / REFACTOR / NEW / DEFER.
5. Identify API compatibility, tenant/scope, audit and historical-data effects.

## Implementation
- Preserve modular monolith and package-by-feature.
- Reuse existing code; avoid duplicate abstractions.
- Keep business rules in services/domain logic, not controllers/components.
- Enforce server-side authorization and tenant/scope checks on every operation.
- Never trust client organizationId/userId/employeeId for identity.
- Keep Organization, User and Employee distinct.
- Use Flyway; never edit applied migrations or use Hibernate schema update.
- Preserve history and audit.
- BigDecimal for money; UTC instants and organization timezone.
- Idempotency/concurrency safety for attendance, ledger, payment and notifications.
- Preserve API compatibility unless migration plan included.
- Build backend/frontend in vertical slices.
- Do not add code comments unless necessary/requested; preserve existing comments.
- Avoid unrelated refactors.

## Frontend
Feature-first structure; TanStack Query for server state, Redux for cross-feature client state. UI visibility is not authorization. Implement loading/empty/validation/error/success. No demo data masking API errors. Turkish UI, English identifiers. Vite env values are public; no secrets.

## Security and data
Every tenant query/mutation verifies organization ownership; Manager actions are restricted to explicitly assigned direct reports in the MVP; branch/department membership alone grants no access. Employee self-service identity comes from the authenticated principal. Salary/document/audit/export require explicit permission. Never log passwords/tokens/recovery codes/document bytes/sensitive data. Hash invitation tokens. Validate file size/type and authorize download. Use immutable event/ledger/history for attendance, leave, compensation and period close.

## Testing and completion
Test success, validation, transitions, authorization denial and cross-tenant access. Use PostgreSQL integration tests for DB behavior; H2 is not equivalent. Run focused tests, then relevant suite and frontend lint/build. Never hide failures or claim unrun checks. Backend CRUD alone is not complete user workflow. Update state/domain/API/frontend/roadmap docs after material changes.

## Real-environment and manual operations
Whenever a code change requires a developer or operator to update a local `.env`, install/pull software, run a command, configure a cloud service, rotate a secret, perform a data migration, verify a live integration, or complete a deployment/recovery step, record the exact action in the appropriate maintained documentation (README, TESTING, DEVELOPMENT, ROADMAP or module-specific guide). Separate automated CI verification from checks that require a real environment. Never imply a local/live check was performed when it was not. Include safe ordering, prerequisites, expected result and relevant warnings; never record actual secrets.

## Task report
For substantial work record Task ID, module, user workflow, dependencies, code classification, backend/frontend/migration changes, authorization/scope, audit/history, tests run, acceptance and risks.

## Git workflow
Use feature branch; never directly commit to main or force-push. Keep commits focused. Never commit secrets, .env, uploads, build outputs or IDE state. Report changed paths, tests actually run, unrun checks, migration impact and risks.
