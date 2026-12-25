# Authentication, Authorization and Tenant Security

## Current implementation
- `POST /api/v1/auth/login` verifies credentials and returns JWT.
- `POST /api/v1/auth/register` is a separate registration endpoint.
- `POST /api/v1/onboarding` is public; creates organization, settings/roles, General department and ADMIN user, then returns JWT.
- Authenticated logout increments persisted `users.token_version` and revokes all current access tokens for the user. Refresh tokens, per-device session management and MFA are not implemented.
- Frontend stores access token in browser `sessionStorage` and attaches Bearer token through Axios.
- Spring Security is stateless and HTTP Basic is removed from the JWT security chain.
- CORS permits only local Vite origin.
- Database Role/Permission entities exist, but method security primarily uses system `UserRole`; granular permissions are not consistently enforced.
- JWT filter verifies signature and expiry, matches subject, user ID, organization ID, role and token version against the enabled database user, then derives authorities from that verified user record.

## Target roles
Platform Super Admin; Company Owner; Admin/HR; Manager; Employee. No separate Department Manager. Manager has branch/department scopes. Owner has full tenant access. Super Admin has no default tenant-private-data access.

## Permission model
Require enabled authenticated user, active organization membership, operation permission, applicable branch/department scope, self-service ownership, and sensitive-data permission. Permission families: employee.read/create/update/archive; leave.read/request/approve/policy.manage; attendance.read/clock_in/clock_out/correct; payroll.read/manage/salary.read; document.read/upload/archive/restricted.read; branch.manage; department.manage; report.export; audit.read; subscription.manage; support.manage.

Salary access is separate from ordinary HR/Manager access. Manager has no default salary permission. Employee reads only own published summary.

## Tenant isolation
Derive tenant from authenticated server-side user, not request body/query/unverified claim. Validate token subject, user ID, organization ID, role/version and enabled status against DB. Role/account/membership changes invalidate or constrain old tokens. Every tenant operation constrains organization ID; linked IDs must share tenant. Branch/department scope enforced server-side. Add negative tests for cross-tenant IDs, exports, reports, audit and downloads.

## Session and MFA target
Owner and Admin/HR mandatory MFA; Manager/Employee optional. TOTP + recovery codes; encrypt TOTP secret, hash recovery codes. Idle lock 15 minutes; refresh max 7 days; rotate refresh tokens; logout current/all devices; Owner/Admin can revoke employee sessions. Disabled users lose sessions. Re-authenticate for critical role/export/payment/MFA actions. Prefer secure HttpOnly SameSite refresh cookies; avoid persistent localStorage.

## Invitation security
High-entropy random token; persist only cryptographic hash. Single-use, expiry, revocation; resend invalidates prior token. Activation verifies token, expiry, employee/organization and intended email. Email failure does not roll back employee creation. Audit create/resend/activate/expire/revoke.

## Platform support and privacy
Super Admin has no default tenant data access. Exceptional support access is time/reason/scope-bound, audited and visible to tenant; Owner approval where practical. KVKK notice, purpose/legal basis, rights and category-specific retention require legal review. Daily encrypted DB/file backups separate from app; target RPO 24h/RTO 8h verified by restore drills.


## Server-side logout revocation
Authenticated `POST /api/v1/auth/logout` increments `users.token_version` and records an AUTH/LOGOUT audit event. Access tokens carry the token version and the JWT filter compares it with the current database value. Existing tokens without the claim are treated as version zero for compatibility with pre-migration tokens. A logout therefore invalidates all tokens for that user; it is not a per-device logout.
