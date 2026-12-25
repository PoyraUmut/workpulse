# API Contract

## Current conventions
Base path `/api/v1`; JSON REST; UUID IDs; Bearer JWT. Jakarta validation applies where DTO constraints exist. Pagination commonly uses Spring Pageable (`page`, `size`, `sort`); response wrappers are inconsistent. Swagger UI `/swagger-ui`; OpenAPI JSON `/api-docs`. Read live controllers/DTOs before changing contract.

## Current endpoint inventory
| Domain | Current paths |
|---|---|
| Auth | `POST /auth/login`, `POST /auth/mfa/verify-login`, `POST /auth/refresh` (rotates HttpOnly refresh cookie), authenticated `POST /auth/logout` (revokes refresh sessions and access tokens) |
| MFA | `/auth/mfa/setup`, `/auth/mfa/confirm`, `/auth/mfa/disable`, `/auth/mfa/recovery-codes` |
| Onboarding | `POST /onboarding` |
| Organization | `/organizations` CRUD |
| Branches/departments | `/branches` CRUD; `/departments` CRUD |
| Employees | `/employees` CRUD, `/employees/my-team`, `PATCH /employees/{id}/offboard` (optional end date/reason), `POST /employees/{id}/rehire`, `GET /employees/{id}/employment-periods`, `GET /employees/{id}/assignments`; invitations via `POST /invitations/activate` and `POST /invitations/employees/{employeeId}/resend` |
| Roles/permissions | `/roles`, `/permissions` CRUD |
| Settings/holidays | `/organization-settings`, `/holidays` |
| Attendance | `/attendance`, `/attendance/{id}`, `/attendance/check-in`, `/attendance/check-out`; correction requests at `/attendance-corrections` including mine, pending, approve and reject |
| Leave | `/leaves`, `/leaves/{id}`, `/leaves/{id}/approve`, `/leaves/{id}/reject` |
| Payroll | Payroll CRUD/approval/payment; employee salary history at `/payrolls/employees/{employeeId}/salary-history`; statutory profile at `/payrolls/employees/{employeeId}/profile`; employee self-service at `/payrolls/mine` |
| Performance | `/performance-reviews` workflow |
| Shift templates/assignments | `/shifts` CRUD; `/shift-assignments` create, bulk create, update, cancel, mine, employee, history and list |
| Documents | `/documents`, `/documents/{id}`, `/documents/{id}/download`, `/documents/employee/{employeeId}`. Admin can access organization documents; Manager is restricted to direct reports; Employee is restricted to their own documents. Upload follows the same scope and deletion is Admin-only. Super Admin has no tenant document access. |
| Notifications | `/notifications`, `/notifications/{id}`, `/notifications/{id}/read`, `/notifications/unread-count` |
| SaaS/support | `/subscriptions/me`, `/subscriptions/cancellation`; `/subscriptions/payments` submit/mine/pending/approve/reject; `/support/tickets` tenant-admin list/create/detail/messages; `/support/tickets/platform` Super Admin queue and management |
| Dashboard/reports | `/dashboard`, `/reports/**` |
| Audit | `/audit-logs`, `/audit-logs/{id}` |
| Dev email | `/email/test`, `/email/test-template` (development-scoped) |

Current implementation includes effective-dated salary history, payroll adjustments/period close, MFA enrollment and recovery, refresh-token/session lifecycle, invitation activation/renewal, transactional email outbox, shift assignments, attendance correction/overtime workflows and manual subscription payments. Do not describe these as missing. Remaining API/product gaps include versioned leave-policy administration, document version/retention/access-log controls, notification delivery preferences/observability, a configured price catalog and any future automated payment-provider integration. Refresh-token cleanup runs daily; cookie refresh requests with an Origin header are restricted to configured CORS origins. Email delivery uses a transactional email outbox; it is not a separate notification outbox.

## Proposed target API areas (not implemented)
Still-open target API areas: versioned leave-policy administration; document version/retention/access-log operations; notification preferences and delivery operations; plan pricing/catalog configuration. Approved payment records now include the billing period and an employee-count snapshot captured for the period's organization-local start date; legacy approved records remain without fabricated snapshots. Employment periods, termination metadata, rehire, reactivation invitations, employment-history reads and effective-dated branch/department/manager assignment history are now implemented. Existing invitations, shifts, attendance corrections/overtime, salary history, payroll periods/adjustments, subscription trial and manual payment-review flows are already implemented. These target areas are design needs, not guaranteed final route names.

## API rules
Derive organization and employee identity from authenticated principal. Enforce permission and tenant scope in services. In the MVP, Manager actions are limited to explicitly assigned direct reports; branch/department membership alone does not grant access. Use ISO-8601, UTC persistence and organization timezone display. Use explicit state transitions and idempotency for clock events, ledger, payment and outbox. Preserve response conventions unless coordinated migration exists. Standardize errors/401/403 during security work. Exports require permission and audit. Keep OpenAPI synchronized.
