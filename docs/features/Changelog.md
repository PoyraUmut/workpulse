# Changelog

All notable changes to this project will be documented in this file.

---

## [Unreleased]

### Planned

- Sprint 19 - Role & Permission Management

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

## [Sprint 14] - 2026-07-21

### Added

- Performance Review Management module
- PerformanceReview entity
- PerformanceReviewStatus enum
- CreatePerformanceReviewRequest DTO
- PerformanceReviewResponse DTO
- PerformanceReviewMapper
- PerformanceReviewRepository
- PerformanceReviewService
- PerformanceReviewController
- Performance review workflow (Draft → Submitted → Completed)

### Features

- Create performance reviews
- Retrieve performance reviews
- Submit performance reviews
- Complete performance reviews
- Employee & reviewer validation
- Duplicate review prevention
- Multi-tenant data isolation
- Bean Validation
- Swagger documentation

### Fixed

- Resolved LazyInitializationException after submit/complete operations by reloading the entity before mapping.

---

## [Sprint 13] - 2026-07-20

### Added

- Payroll Management module
- Payroll entity
- Payroll DTOs and Mapper
- Payroll workflow
- Payroll approval API
- Payroll payment API
- Payroll status management
- Automatic gross salary calculation
- Automatic net salary calculation
- Automatic payment date
- Tenant-aware payroll queries
- Pagination support
- Swagger documentation

### Security

- Tenant isolation for payroll records
- Role-based authorization

### Business Rules

- Prevent duplicate payroll for the same employee and period
- Allow approval only for pending payrolls
- Allow payment only for approved payrolls
- Automatically calculate gross salary
- Automatically calculate net salary
- Automatically assign payment date

---

## [Sprint 12] - 2026-07-20

### Added

- Attendance Management module
- Employee Check-In API
- Employee Check-Out API
- Attendance entity
- Attendance DTOs and Mapper
- Attendance validation
- Attendance status management
- Working minutes calculation
- Overtime calculation
- Tenant-aware attendance queries
- Pagination support
- Swagger documentation

### Security

- Tenant isolation for attendance records
- Role-based authorization

### Business Rules

- Prevent duplicate check-in on the same day
- Prevent duplicate check-out
- Calculate working minutes automatically
- Calculate overtime automatically

---

## [Sprint 11] - 2026-07-20

### Added

- Leave Management module
- Leave entity
- Leave CRUD endpoints
- Leave approval workflow
- Leave DTOs and Mapper
- Leave validation
- Tenant-aware leave queries
- Pagination support
- Swagger documentation

### Security

- Tenant isolation for leave requests
- Role-based authorization

### Business Rules

- Prevent overlapping leave requests
- Only pending requests can be approved
- Only pending requests can be rejected

---

## [Sprint 10] - 2026-07-19

### Added

- Introduced TenantService to centralize tenant-related operations

### Changed

- Refactored DepartmentService to use TenantService
- Refactored EmployeeService to use TenantService
- Removed direct TenantContext usage from business layer
- Removed OrganizationRepository dependency from EmployeeService

### Security

- Business layer is now isolated from ThreadLocal implementation

---

## [Sprint 9] - 2026-07-18

### Added

- Implemented shared database multi-tenant architecture
- Added TenantContext to store authenticated user information
- JWT now includes:
  - userId
  - organizationId
  - role
  - email
- JwtAuthenticationFilter now populates TenantContext
- TenantContext is cleared after every request

### Changed

- Department module is tenant isolated
- Employee module is tenant isolated
- Organization is resolved from authenticated tenant instead of request payload
- Removed organizationId from CreateDepartmentRequest
- Removed organizationId from CreateEmployeeRequest

### Security

- Prevented cross-tenant access
- Prevented cross-tenant department assignment
- Tenant information is no longer accepted from client requests

---

## [Sprint 8] - 2026-07-17

### Added

- Dashboard API
- Dashboard Service
- Dashboard statistics

### Improved

- Project documentation
- Architecture documentation
- Product roadmap

### Fixed

- Leave management business rules
- Attendance statistics calculation