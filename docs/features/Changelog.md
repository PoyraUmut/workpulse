# Changelog

All notable changes to this project will be documented in this file.

---

### Live leave API integration foundation — 2026-12-25

- Configured the stateless API security chain to return HTTP 401 for unauthenticated requests; the live leave endpoint integration assertion now matches the explicit API authentication contract.

### Tests
- Expanded the random-port Spring Boot HTTP integration test to verify HTTP 401 from the real security chain for employee leave listing/submission, leave-balance access, and manager approval requests without credentials.
- Added a PostgreSQL-backed authenticated leave workflow integration test: seeded employee/manager accounts log in through the API, an employee submits a sick-leave request, and the manager approves it; the test verifies persisted status, approver identity, employee visibility, and notification creation.
- This establishes a real HTTP integration slice; authenticated employee submission and manager approval through the browser are still outstanding.

### Leave access-boundary regression coverage — 2026-12-25

### Tests
- Added a regression test proving Manager leave lists use only the direct-report and organization-scoped repository query.
- Added a regression test proving an employee cannot cancel another employee's leave request, even within the same organization, and that denial does not mutate the request or leave balance.

### Tenant isolation baseline closure — 2026-12-25

### Security
- Closed the bounded MVP tenant-isolation checklist after reviewing the core employee, payroll, attendance, leave, shift, document, reporting and export access paths.
- Added V44 database constraints and cross-organization employee relationship tests; request tenant context is cleared both before request processing and after the request chain.
- Backend and frontend CI passed for commit `dd26b32405c768d13ba78e8d96c0cf899227e87f`. Exhaustive API fuzzing and backend-connected E2E remain separate roadmap work, not a reason to repeat the completed baseline audit.

### Employee relationship tenant constraints — 2026-12-25

### Security
- Added PostgreSQL composite foreign keys that prevent an employee from referencing a department, branch or manager belonging to another organization, even if an application-level validation is bypassed.
- Added migration integration coverage for all three cross-organization relationship attempts.

### Tenant context request-lifecycle cleanup — 2026-12-25

### Fixed
- The JWT filter clears stale thread-bound tenant context before request processing and clears the authenticated request context after the downstream chain, including requests without a Bearer header and downstream exceptions.

### Tests
- Added a regression test that seeds stale tenant context, sends a request without an Authorization header and verifies the context is cleared before downstream processing and after completion.

### Organization export tenant-scope regression coverage — 2026-12-25

### Tests
- The organization export regression test now explicitly verifies that every exported dataset query, including documents and payroll, is scoped to the active organization ID.

### Spreadsheet-safe organization exports — 2026-12-25

### Fixed
- Organization CSV exports now neutralize formula-leading values even when whitespace or a byte-order mark precedes the formula marker, reducing spreadsheet formula-injection risk for user-controlled organization data.
- Added a regression test using a whitespace-prefixed formula-like organization name.

### Object-store backup integrity — 2026-12-25

### Improved
- Backup now creates a SHA-256 manifest for every downloaded document object alongside the PostgreSQL dump checksum.
- Restore verifies both the database dump and every document object before prompting for confirmation or executing destructive database/object-store operations. A legitimately empty document bucket is supported; restore also rejects missing or unexpected files by comparing the exact file set with the manifest before checking hashes.
- The manifest detects incomplete or corrupted local backup copies; it does not replace a real isolated recovery drill or prove that the live R2 bucket was fully synchronized.

### S3 storage adapter regression coverage — 2026-12-25

### Tests
- Added assertions that uploads use the configured private bucket, generated object keys, detected content type and exact content length.
- Added assertions that downloads and deletes target the configured bucket and requested object key, missing objects map to the storage exception, invalid content is rejected before any S3 request, and path-traversal keys are rejected before load/delete requests.
- These tests mock the S3 client; live Cloudflare R2 connectivity, token scope and backup/restore remain manual release gates.

### Documentation
- Updated the architecture description to match the current Cloudflare R2 deployment target and removed the stale claim that Docker Compose provisions MinIO.


### JWT role decoding for employee navigation and leave access — 2026-12-25

### Fixed
- Centralized JWT role extraction and restored Base64URL padding before decoding the payload. The previous code padded the decoded JSON text instead of the encoded payload, which caused roles whose JSON payload length was not divisible by four (including EMPLOYEE) to fail parsing.
- Sidebar navigation, leave, attendance, branch, department, document, employee, payroll, shift and support pages now use the shared decoder.
- Added unit coverage for employee/admin roles and malformed tokens, plus browser coverage for employee leave submission and manager approval.

### Email outbox delivery and recovery regression coverage — 2026-12-25

### Tests
- Added service tests for successful delivery state transitions, retry scheduling with exponential backoff, permanent failure after the fifth attempt, stale-claim release invocation, and duplicate idempotency-key races.
- These tests exercise the outbox service with mocked persistence and SMTP delivery. They do not replace PostgreSQL multi-worker locking tests or a live SMTP provider verification.



### Performance review, holiday and organization settings authorization — 2026-12-25

### Security
- Performance review service operations now enforce the same organization Admin / platform Super Admin policy as the API controller, protecting direct service invocations as well.
- Holiday creation, update and deletion are restricted to organization Admins and platform Super Admins at the service boundary. Authenticated organization members retain read access.
- Organization settings updates are restricted to organization Admins and platform Super Admins; authenticated organization members retain read access.
- Added service authorization regression coverage for all affected operations.

### Organization and access-control administration guards — 2026-12-25

### Security
- Organization listing, lookup, creation, update and deletion now require the platform Super Admin role at the service boundary.
- Role listing and CRUD now require an organization Admin or platform Super Admin; tenant-scoped role lookups remain in place.
- Global permission definitions can still be read by authenticated users, while permission creation, update and deletion are restricted to platform Super Admin.
- Added regression tests that assert these service authorization policies remain present.

### Attendance duplicate check-in handling — 2026-12-25

### Fixed
- Check-in now rejects any attendance already recorded for the employee on the current work date, including an attendance that has already been checked out. This returns a controlled business error instead of attempting a second insert that would violate the existing employee/work-date unique constraint.
- Added a regression test for the same-day duplicate check-in guard.


### Leave balance concurrency protection — 2026-12-25

### Fixed
- Annual leave balance initialization, usage deduction, cancellation reversal and administrator adjustment now acquire a PostgreSQL pessimistic write lock on the employee row before reading or changing the annual ledger. Concurrent approvals for different leave requests belonging to the same employee are therefore serialized, preventing both requests from spending the same remaining balance.
- Added service regression tests verifying the employee lock is acquired before annual ledger reads and writes for usage and reversal.

### Payroll statutory hardening — 2026-12-25 (2026 MVP scope complete)

### Added
- Versioned minimum-wage income-tax base on statutory payroll snapshots, including a backfill for existing payroll records.
- Effective-dated 2026 meal-card SGK exemption parameters for the 17 April rule change.
- Regression coverage for cumulative minimum-wage exemption, meal-card exemption, and approved payroll adjustment deductions.

### Corrected
- Employer SGK and employer unemployment contributions remain separate; the 2026 SGK-only base rate is 21.75%.
- Approved payroll adjustment deductions are included in statutory net-pay calculation.
- Legal parameters are selected using the payroll period start date so mid-period changes are not silently applied to the entire month.

- GitHub Actions on branch head `17f56b7356731da5c2d27c6105f4233c81f36507`: backend CI passed (229 tests, zero failures/errors) and frontend CI passed.
- Organization-wide payroll summary endpoint is restricted to Admin at both controller and service boundaries; regression coverage verifies both authorization annotations.
- Document download now has an explicit cross-organization isolation regression test proving an out-of-tenant document is not passed to storage.
- Sidebar navigation is now role-specific: employees see self-service modules, managers see team operations, administrators see organization management, and Super Admins see platform operations.
- Added the frontend Node test runner and five automated tests for role-specific navigation; the frontend CI now executes these tests before building and linting.
- Branch listing and department listing/detail endpoints now require organization administrator roles; backend regression tests cover these method-level authorization rules.
- Organization-wide attendance, employee, leave, department, payroll and reporting summaries now require Admin access; a backend regression test covers the report service guards.
- Audit log list and detail reads now require Admin at the service boundary; a regression test verifies both guards.
- Subscription reads and cancellation scheduling now require organization Admin at the service boundary; payment submission/history are Admin-only and platform payment review is Super Admin-only, with regression coverage.
- Leave service methods now enforce employee self-service, manager review, and administrator balance-adjustment roles independently of controller authorization, with regression coverage.
- Payroll lookup now has an explicit regression test confirming records from another organization are not exposed through an ID lookup.
- Production Compose no longer imports frontend environment files; it requires explicit database, SMTP, JWT, MFA-encryption and CORS settings through a root `.env` file.
- PostgreSQL and private MinIO readiness are checked before the backend starts; database, MinIO and backend ports bind to localhost, and MinIO credentials are mandatory rather than falling back to defaults.
- Added timestamped backup and guarded restore scripts for PostgreSQL and private documents, excluded generated archives from Git, documented daily scheduling/off-site retention requirements, and added Docker Compose configuration validation to backend CI. Restore remains unverified until an isolated recovery drill is completed.
- Frontend now tests session persistence/cleanup and API error normalization; CI also builds the production bundle and smoke-tests the Vite preview plus direct `/login` route and generated assets.
### Remaining
- When April 2026 has no completed attendance records, the calculation conservatively falls back to the pre-change meal rule for the whole month; payroll administrators must ensure attendance is complete before calculating.
- 2027 gross minimum wage is officially set to 42,966.00 TL monthly (1,432.20 TL daily) from 2027-01-01. The 2027 income-tax tariff and related annual exemption parameters are not yet published and must not be guessed or copied from 2026. The 2027 SGK prime-base limits and incentive details also require confirmation against the SGK circular before production activation.
- Payroll review decision: the existing 2026 calculation and workflow are sufficient for the current MVP; further payroll feature work is paused unless a reproducible defect is found. 2027 calculations remain blocked until the complete official year-specific tax, SGK and incentive rules are available and validated.
- Legal payroll still needs official-source fixtures and specialist review before production use.

---


### Sprint 26 ✅

### Added

- React 19 frontend project initialized with Vite
- Tailwind CSS v4 integration
- Frontend project architecture
- Redux Toolkit infrastructure
- TanStack Query infrastructure
- React Router infrastructure
- Application Provider architecture
- Base application layout
- Sidebar component
- Navbar component

### Features

- Modern React frontend foundation
- Feature-first folder structure
- Reusable layout architecture
- Provider-based application initialization
- Responsive layout foundation
- Ready for Authentication implementation

### Technical

- Configured Vite development environment
- Configured Tailwind CSS
- Added Redux Provider
- Added QueryClientProvider
- Added Browser Router
- Implemented AppLayout structure
- Established frontend architecture standards

---

### Sprint 25 ✅

### Added

- Production-ready application configuration
- Centralized production logging
- Health check endpoints
- Production environment configuration

### Changed

- Production Hibernate strategy changed to `validate`
- Production Flyway enabled
- Logging configuration improved
- Error response exposure restricted

### Features

- Production readiness improvements
- Centralized application logging
- Health monitoring endpoints
- Environment-based configuration

### Technical

- Configured production logging
- Added log file output
- Configured Actuator endpoints
- Configured production environment variables
- Improved production security configuration

---

### Sprint 24 ✅

### Added

- Docker production deployment support
- Dockerfile for backend service

### Features

- Containerized backend application
- Production deployment preparation

### Technical

- Added production Dockerfile
- Prepared application for container-based deployment

---

### Sprint 23 ✅

### Added

- Flyway database migration support
- Flyway PostgreSQL integration
- Database versioning infrastructure
- Migration history management
- Environment-specific Flyway configuration
- Initial migration baseline
- Organization Settings migration (V2)

### Changed

- Introduced Spring Profiles (dev / prod)
- Database schema management migrated from Hibernate to Flyway
- Hibernate schema generation strategy changed from `update` to `validate`

### Features

- Automatic database version tracking
- Versioned SQL migrations
- Safe schema evolution
- Production-ready database migration workflow
- Baseline support for existing databases

### Technical

- Added `flyway-core`
- Added `flyway-database-postgresql`
- Configured Flyway baseline migration
- Configured Flyway schema history table
- Added first versioned SQL migration
- Enabled migration validation during application startup

---

### Sprint 22 ⚙️ (In Progress)

### Completed Unit Tests

- Organization
- Department
- Employee
- Holiday
- OrganizationSettings
- OrganizationSettingsInitialization
- Role
- Permission
- Attendance
- Authentication
- AuditLog
- Dashboard
- Notification
- Email
- FileStorage
- AttendanceReport
- DashboardReport
- DepartmentReport
- EmployeeReport
- LeaveReport
- PayrollReport

### Remaining Unit Tests

- Shift
- Leave
- Payroll
- PerformanceReview
- Document
- RoleInitialization

### Notes

- Unit tests are being implemented and verified with JUnit 5 and Mockito.
- Maven verification is performed after each generated test class.
- Remaining service tests will be completed before Sprint 22 is closed.

---

## [Sprint 21] - 2026-08-03

### Added

- Audit Log module
- AuditLog entity
- AuditAction enum
- AuditModule enum
- AuditLog Repository
- AuditLog Service
- AuditLog Controller
- AuditLog Mapper
- AuditLog Response DTO
- Audit logging infrastructure
- Audit endpoints
- Swagger documentation

### Features

- Record user login history
- Record employee CRUD activities
- Record department CRUD activities
- Record leave request workflow
- Record attendance check-in/check-out
- Record payroll approval and payment actions
- Record performance review workflow
- Record shift management activities
- Record document upload and download activities
- Record holiday management activities
- Record organization settings updates
- Record role management activities
- Tenant-aware audit history
- Paginated audit log retrieval
- Automatic audit logging across business modules

### Security

- JWT secured audit APIs
- Organization-scoped audit log access
- Tenant isolation for all audit records
- Authenticated user tracking for all audit records

### Business Rules

- Every audit record belongs to a single organization
- Automatically capture authenticated user information
- Store performed module and action
- Store affected entity identifier
- Store action description
- Record audit history for business-critical operations
- Audit records are generated automatically after successful business operations

---

## [Sprint 20] - 2026-07-27

### Added

- Organization Settings module
- Holiday Calendar module
- OrganizationSettings entity
- Holiday entity
- Organization Settings CRUD API
- Holiday CRUD API
- Organization Settings DTOs
- Holiday DTOs
- Organization Settings Mapper
- Holiday Mapper
- Organization Settings Repository
- Holiday Repository
- Organization Settings Service
- Holiday Service
- Organization Settings Controller
- Holiday Controller
- Organization Settings initialization service
- Automatic default organization settings
- Swagger documentation

### Features

- Configure organization working hours
- Configure annual leave policies
- Configure probation period
- Configure payroll settings
- Configure company language
- Configure carry-over leave settings
- Create company holidays
- Update company holidays
- Delete company holidays
- Retrieve organization holidays
- Support recurring holidays
- Multi-tenant holiday management

### Security

- JWT secured organization settings APIs
- JWT secured holiday APIs
- Organization-scoped settings management
- Organization-scoped holiday management
- Tenant isolation for all organization settings operations
- Tenant isolation for all holiday operations

### Business Rules

- Automatically create default organization settings for new organizations
- Working hours start must be before working hours end
- Prevent invalid carry-over leave configuration
- Prevent duplicate holidays with the same name and date within the same organization
- Each organization owns a single settings record
- Each holiday belongs to a single organization

---

## [Sprint 19] - 2026-07-27

### Added

- Role Management module
- Permission Management module
- Role entity
- Permission entity
- Role CRUD API
- Permission CRUD API
- Role DTOs
- Permission DTOs
- Role Mapper
- Permission Mapper
- Role Repository
- Permission Repository
- Role Service
- Permission Service
- Role Controller
- Permission Controller
- Default system roles
- Default permission assignment
- Role initialization service
- Swagger documentation

### Features

- Create custom roles
- Update roles
- Delete custom roles
- Retrieve organization roles
- Assign permissions to roles
- Organization-specific role management
- Automatic default role creation
- Automatic permission assignment for default roles
- Permission-based authority generation
- Multi-tenant RBAC architecture

### Security

- JWT authority integration
- Permission-based authorization support
- Organization-scoped role management
- Organization-scoped permission management
- System role protection
- Tenant isolation for all role and permission operations

### Business Rules

- Prevent duplicate role names within the same organization
- Prevent deleting system roles
- Prevent updating system roles
- Validate assigned permissions during role creation
- Validate assigned permissions during role update
- Automatically create Admin, Manager and Employee roles for new organizations
- Automatically assign default permissions to system roles

---

## [Sprint 18] - 2026-07-25

### Added

- Document Management module
- Employee Document API
- File Upload API
- File Download API
- File Delete API
- Document DTOs
- Document Mapper
- File Storage Service
- Local File Storage implementation
- Document Repository
- Document Controller
- Swagger documentation

### Features

- Upload employee documents
- Download stored documents
- Delete uploaded documents
- List organization documents
- Employee document categorization
- Local filesystem storage
- File metadata management

### Security

- JWT secured document APIs
- Tenant isolation for all document operations
- Organization-scoped document access

### Business Rules

- Documents belong to a single organization
- Documents are linked to employees
- Uploaded files are stored with unique filenames
- Original filename is preserved
- Physical file is removed when document is deleted

---

## [Sprint 17] - 2026-07-23

### Added

- Reports & Analytics module
- Dashboard Report API
- Employee Summary Report
- Attendance Summary Report
- Leave Summary Report
- Department Summary Report
- Payroll Summary Report
- Report DTOs
- Report Services
- Report Controllers
- Swagger documentation

### Features

- Organization-wide dashboard statistics
- Employee analytics
- Attendance analytics
- Leave analytics
- Department analytics
- Payroll analytics
- Tenant-aware report generation

### Security

- Tenant isolation for all report endpoints
- JWT secured report APIs

### Business Rules

- Reports return only organization-specific data
- Real-time aggregated statistics per tenant

---

## [Sprint 16] - 2026-07-22

### Added

- Notification Management module
- Notification entity
- NotificationType enum
- NotificationRepository
- NotificationService
- NotificationController
- EmailService
- EmailServiceImpl
- EmailRequest DTO
- EmailTemplateRequest DTO
- HTML email templates (Thymeleaf)
- Spring Mail integration
- Mailtrap SMTP configuration
- Asynchronous email processing
- EmailException
- Swagger documentation

### Features

- Create in-app notifications
- Retrieve user notifications
- Mark notification as read
- Retrieve unread notifications
- Unread notification count
- Plain text email sending
- HTML email sending
- Template-based email generation
- Asynchronous email delivery
- Global exception handling for email operations
- Development-only email testing endpoints

### Security

- Tenant-aware notification queries
- User-based notification isolation
- JWT secured notification endpoints

### Business Rules

- Users can access only their own notifications
- Notifications are isolated per organization
- Read status is tracked for each notification
- Email validation using Bean Validation
- HTML email templates support dynamic variables

---

## [Sprint 15] - 2026-07-22

### Added

- Shift Management module
- Shift entity
- CreateShiftRequest DTO
- UpdateShiftRequest DTO
- ShiftResponse DTO
- ShiftMapper
- ShiftRepository
- ShiftService
- ShiftController
- Soft delete support for shifts
- Tenant-aware shift queries
- Pagination support
- Swagger documentation

### Features

- Create shifts
- Retrieve all shifts
- Retrieve shift by id
- Update shifts
- Deactivate shifts
- Duplicate shift name validation
- Multi-tenant data isolation
- Bean Validation

### Business Rules

- Prevent duplicate shift names within the same organization
- Support overnight shifts
- Prevent duplicate shift names during update
- Soft delete instead of physical deletion
- Prevent deactivating an already inactive shift

---