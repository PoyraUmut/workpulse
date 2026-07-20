# Changelog

All notable changes to this project will be documented in this file.

---

## [Unreleased]

### Planned

- Sprint 9 - Multi-Tenant Architecture

---

## [Sprint 8] - 2026-07-17

### Added

- Dashboard API
- Dashboard Service
- Dashboard Statistics

### Improved

- Project documentation
- Architecture documentation
- Product roadmap

### Fixed

- Leave management business rules
- Attendance statistics calculation

## Sprint 9 - Multi-Tenant Architecture

### Added
- Implemented shared database multi-tenant architecture.
- Added TenantContext to store authenticated user information.
- JWT now includes:
    - userId
    - organizationId
    - role
    - email
- JwtAuthenticationFilter now populates TenantContext.
- TenantContext is cleared after every request.

### Changed
- Department module is tenant isolated.
- Employee module is tenant isolated.
- Organization is resolved from authenticated tenant instead of request payload.
- Removed organizationId from CreateDepartmentRequest.
- Removed organizationId from CreateEmployeeRequest.

### Security
- Prevented cross-tenant access.
- Prevented cross-tenant department assignment.
- Tenant information is no longer accepted from client requests.

## Sprint 10 - Tenant Service Refactoring

### Added
- Introduced TenantService to centralize tenant-related operations.

### Changed
- Refactored DepartmentService to use TenantService.
- Refactored EmployeeService to use TenantService.
- Removed direct TenantContext usage from business layer.
- Removed OrganizationRepository dependency from EmployeeService.

### Security
- Business layer is now isolated from ThreadLocal implementation.

## Sprint 11 - Leave Management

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