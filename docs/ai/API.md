# API Reference

## Conventions

- Base path: `/api/v1`.
- JSON request bodies are validated with `@Valid` where a request DTO is declared.
- IDs are UUID values.
- List endpoints commonly accept Spring `Pageable` query parameters (`page`, `size`, `sort`). Some return the project's `PageResponse`; notification listing currently returns Spring's raw `Page`.
- Successful writes return the DTO produced by the relevant mapper. HTTP status is controller-specific: creation endpoints normally return `201 Created`, updates `200 OK`, and deletes `204 No Content`.
- `BusinessException` is translated to HTTP 400; `ResourceNotFoundException` to HTTP 404. Validation and `IllegalArgumentException` are also 400. Error payloads use the common `ErrorResponse` shape, with field errors where available.
- Except for `/auth/**`, the security configuration requires an authenticated request. Method-level role rules add stricter requirements only where present.

## Authentication and onboarding

| Method | Path | Request / response | Notes |
| --- | --- | --- | --- |
| POST | `/auth/register` | registration request / authentication response | Public. Creates an organization and its first administrator through `AuthService`. |
| POST | `/auth/login` | login request / authentication response | Public. Returns a JWT-based authentication response. |
| POST | `/onboarding` | `OnboardingRequest` / `OnboardingResponse` | Present in the current uncommitted worktree. It creates organization, settings, roles, department, employee and owner account in one transaction. **It is not currently included in SecurityConfig's public `/auth/**` matcher, so it is protected in practice.** |

There is an `InvitationService` and invitation-token migration in the current worktree, but there is no invitation controller endpoint yet.

## Organization and people

| Resource | Endpoints |
| --- | --- |
| Organizations | `POST /organizations`, `GET /organizations`, `GET /organizations/{id}`, `PUT /organizations/{id}`, `DELETE /organizations/{id}` |
| Departments | `POST /departments`, `GET /departments`, `GET /departments/{id}`, `PUT /departments/{id}`, `DELETE /departments/{id}` |
| Employees | `POST /employees`, `GET /employees`, `GET /employees/{id}`, `PUT /employees/{id}`, `DELETE /employees/{id}` |
| Roles | `POST /roles`, `GET /roles`, `GET /roles/{id}`, `PUT /roles/{id}`, `DELETE /roles/{id}` |
| Permissions | `POST /permissions`, `GET /permissions`, `GET /permissions/{id}`, `PUT /permissions/{id}`, `DELETE /permissions/{id}` |
| Organization settings | `GET /organization-settings`, `PUT /organization-settings` |
| Holidays | `POST /holidays`, `GET /holidays`, `GET /holidays/{id}`, `PUT /holidays/{id}`, `DELETE /holidays/{id}` |

The employee service has method security: creation and update allow Super Admin/Admin; reads allow Super Admin/Admin/Manager; deletion is Super Admin only. The other resources above rely mostly on the authenticated-request baseline unless their service adds a rule.

## Work operations

| Resource | Endpoints |
| --- | --- |
| Attendance | `POST /attendance/check-in`, `POST /attendance/check-out`, `GET /attendance`, `GET /attendance/{id}` |
| Leave | `POST /leaves`, `GET /leaves`, `GET /leaves/{id}`, `PUT /leaves/{id}/approve`, `PUT /leaves/{id}/reject` |
| Payroll | `POST /payroll`, `GET /payroll`, `GET /payroll/{id}`, `POST /payroll/{id}/approve`, `POST /payroll/{id}/pay` |
| Performance reviews | `POST /performance-reviews`, `GET /performance-reviews`, `GET /performance-reviews/{id}`, `POST /performance-reviews/{id}/submit`, `POST /performance-reviews/{id}/complete` |
| Shifts | `POST /shifts`, `GET /shifts`, `GET /shifts/{id}`, `PUT /shifts/{id}`, `DELETE /shifts/{id}` |
| Documents | `POST /documents` (multipart), `GET /documents`, `GET /documents/{id}`, `GET /documents/{id}/download`, `DELETE /documents/{id}`, `GET /documents/employee/{employeeId}` |
| Notifications | `POST /notifications`, `GET /notifications`, `GET /notifications/{id}`, `PATCH /notifications/{id}/read`, `GET /notifications/unread-count`, `DELETE /notifications/{id}` |

Attendance, leave, payroll, performance and documents each contain explicit service-level authorization for sensitive actions. Consult the corresponding service before changing a role rule; controller paths alone are not the complete authorization contract.

## Read models and administration

| Resource | Endpoints |
| --- | --- |
| Dashboard | `GET /dashboard` |
| Reports | `GET /reports/dashboard`, `/reports/attendance/summary`, `/reports/departments/summary`, `/reports/employees/summary`, `/reports/leaves/summary`, `/reports/payroll/summary` |
| Audit logs | `GET /audit-logs`, `GET /audit-logs/{id}` |
| Development email | `POST /email/test`, `POST /email/test-template` |

The email controller is profile-scoped to development. Do not treat it as a production notification API.

## Tenant and JWT request contract

Clients authenticate with `Authorization: Bearer <token>`. The JWT filter extracts `userId`, `organizationId`, `role`, and subject email, establishes `TenantContext` for the request, then clears it in `finally`. A valid-looking token with missing or invalid tenant semantics can therefore still fail later in a tenant-aware service or repository query.

There is no refresh-token endpoint or token revocation endpoint in the current API.

