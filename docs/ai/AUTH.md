# Authentication, Authorization and Tenant Security

## Current implementation
- `POST /api/v1/auth/login` verifies credentials, returns a 15-minute access JWT and sets a seven-day rotating refresh token in an HttpOnly cookie.
- `POST /api/v1/onboarding` is public; creates organization, settings/roles, General department and ADMIN user, then returns JWT.
- `POST /api/v1/auth/refresh` validates the hashed refresh token, rotates it under a database row lock, and issues a new 15-minute access JWT. Refresh token values are stored only as SHA-256 hashes in the database and are delivered to browsers through an HttpOnly cookie.
- Authenticated logout increments persisted `users.token_version` and revokes all refresh tokens for the user. Employee offboarding also disables the linked user, increments the token version and revokes all refresh tokens; refresh-token rotation rejects and revokes tokens belonging to disabled users.
- TOTP enrollment endpoints are available at `POST /api/v1/auth/mfa/setup`, `/confirm`, and `/disable`. The setup response includes a one-time display of the Base32 secret and an otpauth URI. The pending and active TOTP secrets are encrypted with AES-256-GCM; the encryption key is supplied through `MFA_ENCRYPTION_KEY` as Base64-encoded 32-byte material. Production startup requires this environment variable.
- `POST /api/v1/auth/mfa/recovery-codes` replaces the user's previous recovery codes after a valid TOTP check and returns ten one-time codes. Only SHA-256 hashes are stored. Each code is normalized before hashing and can be consumed once by the authentication flow.
- Owner and ADMIN accounts cannot disable MFA after enabling it. Login now returns a five-minute MFA challenge for enrolled users; TOTP and one-time recovery codes complete the sign-in. MFA verification is limited to five consecutive invalid attempts, followed by a fifteen-minute account-specific cooldown. The failed-attempt counter is committed independently from the rejected login transaction. Owner and ADMIN accounts without MFA receive a ten-minute setup-only JWT that can access only the MFA setup and confirmation endpoints. After enrollment, the setup token is invalidated and the user must sign in again with MFA.
- Enabling or disabling MFA increments the user's token version, invalidating existing access tokens.
- Frontend stores only the short-lived access token in browser `sessionStorage`; the refresh token is an HttpOnly cookie and cannot be read by JavaScript. Axios performs a single shared refresh request for concurrent 401 responses and retries the original requests.
- Spring Security is stateless and HTTP Basic is removed from the JWT security chain.
- CORS uses the configured `app.cors.allowed-origins` allowlist and credentialed requests. Production requires `APP_CORS_ALLOWED_ORIGINS` to be set to exact frontend origins.
- Database Role/Permission entities exist, but method security primarily uses system `UserRole`; granular permissions are not consistently enforced.
- JWT filter verifies signature and expiry, matches subject, user ID, organization ID, role and token version against the enabled database user, then derives authorities from that verified user record.

## Target roles
Platform Super Admin; Company Owner; Admin/HR; Manager; Employee. No separate Department Manager. In the MVP, Manager actions are limited to explicitly assigned direct reports; branch/department membership alone does not grant access. Branch/department-scoped manager permissions are deferred. Owner has full tenant access. Super Admin has no default tenant-private-data access.

## Permission model
Require enabled authenticated user, active organization membership, operation permission, MVP direct-report scope for Manager actions, self-service ownership, and sensitive-data permission. Permission families: employee.read/create/update/archive; leave.read/request/approve/policy.manage; attendance.read/clock_in/clock_out/correct; payroll.read/manage/salary.read; document.read/upload/archive/restricted.read; branch.manage; department.manage; report.export; audit.read; subscription.manage; support.manage.

Salary access is separate from ordinary HR/Manager access. Manager has no default salary permission. Employee reads only own published summary.

## Tenant isolation
Derive tenant from authenticated server-side user, not request body/query/unverified claim. Validate token subject, user ID, organization ID, role/version and enabled status against DB. Role/account/membership changes invalidate or constrain old tokens. Every tenant operation constrains organization ID; linked IDs must share tenant. Branch and department are validated as same-tenant employee attributes; they are not independent Manager access grants in the MVP. Add negative tests for cross-tenant IDs, exports, reports, audit and downloads.

## Session and MFA target
Owner and Admin mandatory MFA; Manager/Employee optional. TOTP + recovery codes; encrypt TOTP secret, hash recovery codes. Initial login requires enrollment for Owner/Admin; setup tokens are restricted to MFA setup and confirmation endpoints. Idle lock 15 minutes remains a documented behavior gap to verify separately; access JWT 15 minutes; refresh max 7 days; rotate refresh tokens; logout revokes all current user sessions. Disabled users lose sessions. The bounded MVP authentication scope is otherwise closed; do not add further authentication hardening without a concrete release-blocking defect. Refresh cookies are HttpOnly, Secure and SameSite=None in production (configurable); development defaults to non-Secure SameSite=Lax. The refresh endpoint validates a supplied Origin against the CORS allowlist; requests without an Origin are permitted for non-browser clients. Avoid persistent localStorage.

## Invitation security
High-entropy random token; persist only cryptographic hash. Single-use, expiry, revocation; resend invalidates prior token. Activation verifies token, expiry, active employee and organization. A rehired employee can reactivate only the existing disabled user linked to that same employee and organization; activation requires a newly chosen password, updates the current role, increments token version and revokes refresh tokens. An enabled or unrelated account is never overwritten. Email failure does not roll back employee creation. Audit create/resend/activate/expire/revoke.

## Platform support and privacy
Super Admin has no default tenant data access. Exceptional support access is time/reason/scope-bound, audited and visible to tenant; Owner approval where practical. KVKK notice, purpose/legal basis, rights and category-specific retention require legal review. Daily encrypted DB/file backups separate from app; target RPO 24h/RTO 8h verified by restore drills.


## Server-side logout revocation
Authenticated `POST /api/v1/auth/logout` increments `users.token_version` and records an AUTH/LOGOUT audit event. Access tokens carry the token version and the JWT filter compares it with the current database value. Existing tokens without the claim are treated as version zero for compatibility with pre-migration tokens. A logout therefore invalidates all tokens for that user; it is not a per-device logout.


## Refresh-token retention
Expired refresh tokens are removed daily. Revoked tokens are retained for 30 days for a short audit/replay window, then deleted. Logout revokes all refresh sessions for the user rather than a single device.
