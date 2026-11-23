# Roadmap and Recommended Sequence

This is an engineering roadmap inferred from the current repository, not a statement that these items are approved product commitments. The existing `docs/features/ROADMAP.md` and progress notes are useful historical planning artifacts, but they lag behind parts of the current working tree.

## 1. Stabilize the account-creation model

The repository now has two overlapping concepts:

- existing public `/api/v1/auth/register`, which delegates to `AuthService`;
- newer `POST /api/v1/onboarding`, which creates a richer workspace and owner graph.

Decide which is the supported product entry point, document its request/response and organization-creation semantics, then make routing/security/frontend behavior consistent with that decision. Do not ship both as ambiguous parallel registration flows.

Before merge, resolve the current invitation implementation mismatch: `InvitationServiceImpl` invokes an `EmailService.send(...)` method that is not declared by the current `EmailService` interface. This is a compile-time integration issue, not merely an unfinished feature.

## 2. Complete authentication in the frontend

Implement a deliberate client auth lifecycle around the existing login response:

1. store session/token state safely;
2. attach the bearer token in Axios requests;
3. provide protected routes and unauthorized handling;
4. redirect after successful login/registration;
5. provide logout and session-expiry behavior.

The current UI only covers a partial auth flow and logs mutation outcomes. Dashboard and feature routes have not been implemented.

## 3. Close backend authorization and tenancy gaps

Audit every controller/service for a deliberate authorization policy. SecurityConfig currently establishes an authenticated baseline for most paths, while only selected service methods have role checks. Confirm that organization, department, roles, permissions, shifts, holidays, settings, reports, dashboard, audit logs, and development email endpoints have the intended restriction.

Also validate tenant isolation for every repository query, including report aggregations and find-by-ID flows. Tenant context is carried in JWT claims, but correctness depends on downstream use of it.

## 4. Bring schema and deployment configuration to production readiness

- Convert development plaintext mail/JWT settings to environment-backed configuration.
- Reconcile the root `.env` versus `frontend/.env` Compose/documentation disagreement.
- Treat V1 as an applied baseline; append migrations for all schema changes.
- Validate V2 and the onboarding/invitation code together against a clean database before merging.

## 5. Expand client modules in business-value order

Suggested order: dashboard shell, employee and department management, leave/attendance, shift scheduling, notifications/documents, then payroll/performance/reporting and organization administration. Build each feature against the existing API only after verifying the current DTO contract in the backend source or OpenAPI output.

## 6. Raise confidence with tests and observability

Finish public-service unit-test coverage, particularly state transitions, tenant boundaries, audit logging, mapper interaction, and expected exception branches. Keep tests isolated with JUnit 5 and Mockito. Add higher-level tests only under a separately approved test strategy.

Use the configured health/actuator endpoints and structured application logs in deployment work, and ensure error response behavior is compatible with frontend error handling.

## Historical-plan discrepancy

Existing planning documents characterize the frontend as early in Sprint 27/auth work. The current worktree already contains a login flow and registration-related files, but they are incomplete and uncommitted. Treat the source tree as the operational truth and update feature planning after the account-creation decision is made.

