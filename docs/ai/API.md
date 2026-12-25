# API Contract

## Current conventions
Base path `/api/v1`; JSON REST; UUID IDs; Bearer JWT. Jakarta validation applies where DTO constraints exist. Pagination commonly uses Spring Pageable (`page`, `size`, `sort`); response wrappers are inconsistent. Swagger UI `/swagger-ui`; OpenAPI JSON `/api-docs`. Read live controllers/DTOs before changing contract.

## Current endpoint inventory
| Domain | Current paths |
|---|---|
| Auth | `POST /auth/register`, `POST /auth/login`, `POST /auth/refresh` (rotates HttpOnly refresh cookie), authenticated `POST /auth/logout` (revokes all refresh sessions and access tokens for the user) |
| Onboarding | `POST /onboarding` |
| Organization | `/organizations` CRUD |
| Departments | `/departments` CRUD |
| Employees | `/employees` CRUD |
| Roles/permissions | `/roles`, `/permissions` CRUD |
| Settings/holidays | `/organization-settings`, `/holidays` |
| Attendance | `/attendance`, `/attendance/{id}`, `/attendance/check-in`, `/attendance/check-out` |
| Leave | `/leaves`, `/leaves/{id}`, `/leaves/{id}/approve`, `/leaves/{id}/reject` |
| Payroll | `/payroll`, `/payroll/{id}`, `/payroll/{id}/approve`, `/payroll/{id}/pay` |
| Performance | `/performance-reviews` workflow |
| Shift templates | `/shifts` CRUD |
| Documents | `/documents`, `/documents/{id}`, `/documents/{id}/download`, `/documents/employee/{employeeId}`. Admin can access organization documents; Manager is restricted to direct reports; Employee is restricted to their own documents. Upload follows the same scope and deletion is Admin-only. Super Admin has no tenant document access. |
| Notifications | `/notifications`, `/notifications/{id}`, `/notifications/{id}/read`, `/notifications/unread-count` |
| Support | `/support/tickets` tenant-admin list/create/detail/messages; `/support/tickets/platform` Super Admin queue, detail, messages and status updates |
| Dashboard/reports | `/dashboard`, `/reports/**` |
| Audit | `/audit-logs`, `/audit-logs/{id}` |
| Dev email | `/email/test`, `/email/test-template` (development-scoped) |

Current API still lacks policy-versioned leave policies, compensation history, notification outbox and MFA. Refresh-token cleanup runs daily; cookie refresh requests with an Origin header are restricted to configured CORS origins. Email delivery has a separate transactional email outbox; it is not the notification outbox.

## Proposed target API areas (not implemented)
People assignments/employment/archive/rehire/invitations; leave types/policies/requests/approval/cancel/balances; schedules/templates/assignments/calendar; attendance clock/break/correction/overtime approval; compensation history/payroll periods/adjustments/period close; document versions; notification preferences; reports/exports; subscriptions/payment requests. These are design areas, not guaranteed final route names.

## API rules
Derive organization and employee identity from authenticated principal. Enforce permission and branch/department scope in services. Use ISO-8601, UTC persistence and organization timezone display. Use explicit state transitions and idempotency for clock events, ledger, payment and outbox. Preserve response conventions unless coordinated migration exists. Standardize errors/401/403 during security work. Exports require permission and audit. Keep OpenAPI synchronized.
