# Current Repository State

**Snapshot:** GitHub `development/workpulse-mvp`, commit `237f8c7629f45ebd1530c1fedd5f34c4bdc57259` (2026-12-24). This is an active development snapshot, not a production release. Shift assignment and planning workflows have been added; backend and frontend CI both passed on this code commit.

## Overall status
**Pre-MVP / active development.** Backend modules and React foundation exist, but end-to-end workflows, security hardening, operational readiness and several frontend modules remain incomplete. Do not describe this system as production-ready or feature-complete.

## Backend
- Java 21, Spring Boot 3.5.16, Maven; package-by-feature modular monolith.
- PostgreSQL 17, Spring Data JPA, Flyway; migration directory contains V1 through V6.
- Domains include organization, department, employee, attendance, leave, payroll, performance, shift templates, documents, notifications, roles/permissions, settings, holidays, audit, dashboard, reports, auth, onboarding, invitation and email.
- Swagger/OpenAPI configured at `/swagger-ui` and `/api-docs`.
- Backend tests are primarily JUnit 5/Mockito service unit tests; no full Testcontainers integration suite found.

## Authentication and onboarding
- `POST /api/v1/auth/login` verifies credentials and returns JWT.
- `POST /api/v1/auth/register` exists as separate registration flow.
- `POST /api/v1/onboarding` is public in current SecurityConfig. It creates Organization, default settings/roles, General department and ADMIN User, then returns JWT.
- Current onboarding does **not** create Employee profile.
- No refresh-token/session endpoint or server-side token revocation flow.
- Invitation flow has been extended with expiring, hashed one-time tokens, activation and renewal endpoints, and employee-facing activation UI. End-to-end SMTP delivery and invitation lifecycle verification remain outstanding.

## Frontend
- React 19/Vite 8, React Router 7, Redux Toolkit, TanStack Query, Axios, React Hook Form, Tailwind.
- Providers, guest/protected route wrappers, login/register pages, auth session module and Axios interceptors exist.
- Auth session uses browser `sessionStorage`; Axios attaches Bearer token, clears session/redirects on 401 and shows toast on 403.
- Dashboard displays active employees, present today, pending leave, absent today, recent activity and quick links.
- Employee, manager team, leave, branch, department and attendance feature pages exist. Shift planning now has a Turkish page for one-off and weekly recurring assignments, employee schedule views and manager team scoping. Payroll and document workflows still need complete employee-facing vertical slices and end-to-end validation.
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
| P1 | Attendance supports open-session checkout including overnight sessions; employees can only record their own attendance and managers are limited to direct reports for team history. | Add schedule-aware calculation, break support, audited corrections and stronger integration tests. |
| P1 | Shift assignments now support employee-specific date/time intervals, overnight shifts, weekly weekday recurrence (maximum 90 days), tenant scoping and overlap rejection. | Add concurrency-safe overlap enforcement, assignment editing/cancellation, effective-dated schedule history and migration upgrade tests. |
| P1 | Leave lacks policy-versioned balance ledger. | Policy snapshots, approval history and immutable ledger. |
| P1 | Payroll API access is now restricted to organization administrators; employee self-pay view and explicit HR salary permissions are not complete. | Add effective-dated compensation, monthly close and controlled adjustment. |
| P1 | Local file storage lacks private object-storage lifecycle. | Validate uploads, authorize downloads, private storage and access audit. |
| P2 | Notifications are primarily CRUD; outbox incomplete. | Transactional outbox, idempotency and retries. |
| P2 | Employee/leave frontend pages are placeholders. | Complete vertical feature slices. |
| P2 | Frontend automated test tooling absent. | Add component and E2E tests. |

## Latest development work
- Manager leave approval/rejection is authorized at the controller and scoped in the service to direct reports.
- Payroll controller and service access are restricted to tenant `ADMIN`; platform `SUPER_ADMIN` has no default tenant business access. Dedicated salary permission design is still required.
- Attendance check-in/out uses authenticated employee ownership for `EMPLOYEE` and `MANAGER`, prevents multiple open sessions, supports overnight checkout, exposes identity-based `/api/v1/attendance/mine/check-in` and `/mine/check-out` endpoints, and limits manager history to direct reports.
- Attendance UI is connected at `/attendance` for employee self-service, manager team visibility and administrator organization-wide visibility.
- Fixed eight-hour overtime inference has been removed; overtime remains zero until effective schedules and approval workflows are implemented.
- Shift template read access is available to authenticated organization roles; create/update/deactivate operations are restricted to administrators and managers.
- Shift assignment API and UI support one-off and weekly recurring assignments, overnight intervals, employee self-service schedules, manager direct-report scoping, administrator organization-wide visibility and overlap rejection.
- Migration V6 creates tenant-scoped shift assignment storage and indexes.
- Automated shift tests cover overnight assignments, weekly recurrence, overlap rejection and the 24-hour duration limit. Backend build and unit tests and frontend build/lint passed on code commit `237f8c7`. Migration upgrade tests against an existing production-like database have not yet been added.

## Existing test inventory
Service tests exist for attendance, audit, auth, dashboard, department, document storage, email, employee, holiday, notification, organization, organization settings, permission, reports, roles and shift assignments. Presence does not establish coverage or security correctness.

## Do not infer
Backend CRUD is not a complete user feature. JWT claims do not prove tenant isolation. Permission tables do not prove enforcement. Migration/entity pairs do not prove production migration. Dashboard metrics do not prove absence calculations. Historical changelog completion markers are not acceptance evidence.
