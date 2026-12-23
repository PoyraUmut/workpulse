# Current Repository State

**Snapshot:** GitHub `main`, commit `fb632ce2941713065bf861891569a90267a49829` (2026-11-23). This describes committed code at that snapshot, not an uncommitted workspace or target product.

## Overall status
**Pre-MVP / active development.** Backend modules and React foundation exist, but end-to-end workflows, security hardening, operational readiness and several frontend modules remain incomplete. Do not describe this system as production-ready or feature-complete.

## Backend
- Java 21, Spring Boot 3.5.16, Maven; package-by-feature modular monolith.
- PostgreSQL 17, Spring Data JPA, Flyway; migration directory contains V1 and V2.
- Domains include organization, department, employee, attendance, leave, payroll, performance, shift templates, documents, notifications, roles/permissions, settings, holidays, audit, dashboard, reports, auth, onboarding, invitation and email.
- Swagger/OpenAPI configured at `/swagger-ui` and `/api-docs`.
- Backend tests are primarily JUnit 5/Mockito service unit tests; no full Testcontainers integration suite found.

## Authentication and onboarding
- `POST /api/v1/auth/login` verifies credentials and returns JWT.
- `POST /api/v1/auth/register` exists as separate registration flow.
- `POST /api/v1/onboarding` is public in current SecurityConfig. It creates Organization, default settings/roles, General department and ADMIN User, then returns JWT.
- Current onboarding does **not** create Employee profile.
- No refresh-token/session endpoint or server-side token revocation flow.
- Invitation service/token entity/migration exist. Service creates UUID token, persists raw token, sends email through `EmailService.sendEmail`, defaults to 24-hour expiry. No invitation controller/activation endpoint exists. Hashing/revocation and complete activation are absent.

## Frontend
- React 19/Vite 8, React Router 7, Redux Toolkit, TanStack Query, Axios, React Hook Form, Tailwind.
- Providers, guest/protected route wrappers, login/register pages, auth session module and Axios interceptors exist.
- Auth session uses browser `sessionStorage`; Axios attaches Bearer token, clears session/redirects on 401 and shows toast on 403.
- Dashboard displays active employees, present today, pending leave, absent today, recent activity and quick links.
- Employee and Leave routes render `FeatureUnavailablePage`; other core workflows are incomplete.
- Frontend has dev/build/lint/preview scripts but no dedicated Vitest/RTL/Playwright setup.
- Frontend is not a Docker Compose service.

## Data and infrastructure
- V1 is a PostgreSQL dump-style baseline; V2 adds employee owner flag, nullable user-to-employee relation and invitation token storage.
- Hibernate validates schema; changes require new Flyway migrations.
- Docker Compose starts PostgreSQL and backend. Inspect actual env_file and profile before relying on setup instructions.
- File storage uses local `uploads/documents`; private object storage is target, not current implementation.
- Development defaults and local CORS are present; never reuse development secrets/configuration in deployment.

## High-priority gaps
| Priority | Observation | Required direction |
|---|---|---|
| P0 | JWT filter trusts userId, organizationId and role claims without visibly reconciling current DB user state. | Bind identity/tenant/role to enabled DB user; reject mismatch/stale claims; cross-tenant tests. |
| P0 | Tenant isolation depends on individual service/repository queries. | Enforce organization ownership and branch/department scope on every read/write/export. |
| P0 | Audit and sensitive payroll/document methods need complete authorization review. | Explicit permissions and negative tests. |
| P1 | HTTP Basic remains enabled alongside JWT. | Disable unless required. |
| P1 | CORS permits only local Vite origin. | Externalize and restrict per environment. |
| P1 | Invitation token stored raw; no complete activation flow. | Hash, single use, expiry, resend/revoke and activation endpoint. |
| P1 | No refresh/session lifecycle, MFA or server-side revocation. | Implement before production. |
| P1 | Attendance is daily-record oriented; request employee identity and fixed overtime threshold are used. | Self identity, event/session model, schedule-aware calculation and correction. |
| P1 | Leave lacks policy-versioned balance ledger. | Policy snapshots, approval history and immutable ledger. |
| P1 | Payroll has broad Manager access and lacks locked monthly period. | Separate salary permission; period close and controlled adjustment. |
| P1 | Local file storage lacks private object-storage lifecycle. | Validate uploads, authorize downloads, private storage and access audit. |
| P2 | Notifications are primarily CRUD; outbox incomplete. | Transactional outbox, idempotency and retries. |
| P2 | Employee/leave frontend pages are placeholders. | Complete vertical feature slices. |
| P2 | Frontend automated test tooling absent. | Add component and E2E tests. |

## Existing test inventory
Service tests exist for attendance, audit, auth, dashboard, department, document storage, email, employee, holiday, notification, organization, organization settings, permission, reports and roles. Presence does not establish coverage or security correctness.

## Do not infer
Backend CRUD is not a complete user feature. JWT claims do not prove tenant isolation. Permission tables do not prove enforcement. Migration/entity pairs do not prove production migration. Dashboard metrics do not prove absence calculations. Historical changelog completion markers are not acceptance evidence.
