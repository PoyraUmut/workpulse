# WorkPulse

**Workforce Intelligence Platform — Backend API**

[![Backend CI](https://github.com/PoyraUmut/workpulse/actions/workflows/backend.yml/badge.svg)](https://github.com/PoyraUmut/workpulse/actions/workflows/backend.yml)
![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-yellow.svg)
![Status](https://img.shields.io/badge/status-active%20development-blue)

WorkPulse is a production-grade, **multi-tenant HR & Workforce Management REST API** built with Java 21 and Spring Boot 3. It's designed for small and medium-sized businesses (roughly 10–200 employees) that need one system to manage people, time, and core HR processes — attendance, leave, payroll, performance, shifts, documents, and more — behind a secure, role-based, tenant-isolated API.

---

## Table of Contents

- [About WorkPulse](#about-workpulse)
- [Key Features](#key-features)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
  - [Prerequisites](#prerequisites)
  - [Quick Start](#quick-start)
  - [Environment Configuration](#environment-configuration)
  - [Running with Docker Compose](#running-with-docker-compose)
- [API Documentation](#api-documentation)
  - [Authentication Flow](#authentication-flow)
  - [Endpoint Reference](#endpoint-reference)
- [Roles & Permissions](#roles--permissions)
- [Database Schema](#database-schema)
- [Testing](#testing)
- [Project Status & Roadmap](#project-status--roadmap)
- [Contributing](#contributing)
- [License](#license)
- [Author](#author)

---

## About WorkPulse

WorkPulse is a modern, multi-tenant Human Resource Management platform built as a SaaS-style REST API. The backend is a modular Spring Boot monolith organized around 19 business domains — from employee records and attendance to payroll, performance reviews, and audit logging — on top of a shared-database, tenant-isolated architecture so a single deployment can safely serve many organizations at once.

> **Current status:** the backend is functionally complete for a v1 release and is in the production-readiness phase (test coverage, containerization, CI/CD hardening). A React-based admin panel is planned next but hasn't been started yet. See [Project Status & Roadmap](#project-status--roadmap) for details.

## Key Features

- 🔐 **JWT Authentication & Authorization** — stateless auth, BCrypt password hashing, and role-based method security
- 🏢 **Multi-Tenant by Design** — every request is scoped to an organization via tenant-aware repositories and JWT tenant claims
- 🧑‍🤝‍🧑 **Organization, Department & Employee Management** — full CRUD with pagination and validation
- ⏱️ **Attendance Tracking** — check-in / check-out with automatic working-minutes and overtime calculation
- 🌴 **Leave Management** — requests, approval/rejection workflow, overlap validation, business rules
- 💵 **Payroll Management** — payroll runs with an approve → pay workflow
- 📈 **Performance Reviews** — review cycles with submit → complete workflow
- 🕒 **Shift Management** — define and manage work shifts
- 🔔 **Notifications** — in-app notifications plus email notifications (SMTP + Thymeleaf templates)
- 📊 **Reports & Analytics** — dashboard, attendance, department, employee, leave, and payroll summary reports
- 📁 **Document Management** — upload/download employee documents (contracts, certificates, etc.)
- 🛡️ **Role & Permission Management (RBAC)** — coarse-grained roles plus a fine-grained, database-backed permission system
- ⚙️ **Organization Settings & Holiday Calendar** — configurable working hours, leave policy, payroll settings, holidays
- 📝 **Audit Logging** — automatic, tenant-aware audit trail across every module
- 📚 **OpenAPI / Swagger Documentation** — every endpoint documented and explorable out of the box
- 🐳 **Docker-Ready** — multi-stage Dockerfile and docker-compose setup for local and production use
- ✅ **Continuous Integration** — GitHub Actions builds and tests the project against a real PostgreSQL service on every push/PR

## Tech Stack

| Category | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5.16 |
| Build Tool | Maven (Maven Wrapper included) |
| Database | PostgreSQL 17 |
| Schema Migrations | Flyway |
| Security | Spring Security, JWT (`jjwt` 0.12.7), BCrypt |
| Persistence | Spring Data JPA / Hibernate |
| API Documentation | springdoc-openapi (Swagger UI) |
| Validation | Jakarta Bean Validation |
| Email | Spring Mail + Thymeleaf templates |
| Monitoring | Spring Boot Actuator |
| Containerization | Docker, Docker Compose (multi-stage build) |
| CI/CD | GitHub Actions |
| Testing | JUnit 5, Mockito, Spring Security Test |
| Boilerplate Reduction | Lombok |

## Architecture

WorkPulse follows a **package-by-feature** modular monolith structure: each business domain (employee, attendance, leave, payroll, …) is a self-contained package with its own `controller`, `service` / `service.impl`, `repository`, `entity`, `dto.request` / `dto.response`, `mapper`, and `enums` sub-packages. Cross-cutting concerns (base entities, exception handling, tenant context) live in a shared `common` package.

**Request lifecycle:**

```
Client (HTTP + JWT Bearer token)
        │
        ▼
JwtAuthenticationFilter  →  SecurityContext (user, roles, tenant claim)
        │
        ▼
Controller   — REST endpoint, request validation (Bean Validation)
        │
        ▼
Service      — business rules, @PreAuthorize role checks, tenant scoping
        │
        ▼
Repository   — Spring Data JPA
        │
        ▼
PostgreSQL   — schema versioned by Flyway
```

**Multi-tenancy.** WorkPulse uses shared-database, shared-schema multi-tenancy: almost every table carries an `organization_id` foreign key. On each authenticated request, the JWT's tenant claim populates a request-scoped `TenantContext` (a `ThreadLocal`), which services and tenant-aware repositories use to transparently scope every query — so one organization can never read or modify another organization's data.

**Authorization.** Two complementary layers work together:
1. **Coarse-grained roles** (`SUPER_ADMIN`, `ADMIN`, `MANAGER`, `EMPLOYEE`) enforced with `@PreAuthorize("hasAnyRole(...)")` at the controller/service layer for sensitive operations.
2. **Fine-grained, database-backed permissions** (e.g. `EMPLOYEE_READ`, `LEAVE_APPROVE`, `PAYROLL_UPDATE`) managed through the Role & Permission modules, allowing permission sets to be customized per organization over time.

**Error handling & auditing.** A `GlobalExceptionHandler` maps custom exceptions (`BusinessException`, `ResourceNotFoundException`, `FileStorageException`) to a consistent `ErrorResponse` shape. An `AuditableEntity` base class combined with the `audit` module automatically records who did what, when, and in which tenant, across nearly every module.

## Project Structure

```
workpulse/
├── backend/                         # Spring Boot REST API
│   ├── src/main/java/com/workpulse/
│   │   ├── attendance/               # Check-in/out, overtime
│   │   ├── audit/                    # Automatic audit trail
│   │   ├── auth/                     # Register, login, JWT users
│   │   ├── common/                   # Base entities, tenant context, global exceptions
│   │   ├── config/                   # OpenAPI & JPA auditing config
│   │   ├── dashboard/                # Aggregated dashboard statistics
│   │   ├── department/               # Department CRUD
│   │   ├── document/                 # File upload/download & storage
│   │   ├── email/                    # SMTP + Thymeleaf email sending
│   │   ├── employee/                 # Employee CRUD
│   │   ├── holiday/                  # Holiday calendar
│   │   ├── leave/                    # Leave requests & approvals
│   │   ├── notification/             # In-app notifications
│   │   ├── organization/             # Organization (tenant) CRUD
│   │   ├── organizationSettings/     # Per-tenant configuration
│   │   ├── payroll/                  # Payroll runs
│   │   ├── performance/              # Performance reviews
│   │   ├── permission/               # Fine-grained permissions
│   │   ├── report/                   # Reports & analytics
│   │   ├── role/                     # RBAC roles
│   │   ├── security/                 # JWT filter/service, Spring Security config
│   │   ├── shift/                    # Shift management
│   │   └── WorkPulseApplication.java
│   ├── src/main/resources/
│   │   ├── application*.properties   # Base / dev / prod configuration
│   │   ├── db/migration/             # Versioned Flyway SQL migrations
│   │   └── templates/                # Thymeleaf email templates
│   ├── src/test/java/com/workpulse/  # Unit tests (JUnit 5 + Mockito)
│   ├── Dockerfile                    # Multi-stage build (Maven → JRE)
│   └── pom.xml
├── docker/
│   └── docker-compose.yml            # postgres + app services
├── docs/
│   └── features/                     # Changelog, Roadmap, Progress tracker
├── frontend/                         # React admin panel — planned, not started yet
├── .github/workflows/backend.yml     # CI: build + test on every push/PR
├── LICENSE
└── README.md
```

> Every domain module follows the same internal layering (`controller → service → repository → entity`), which keeps the codebase predictable as it grows. At the time of writing, the backend spans **22 packages / 24 REST controllers / ~9,300 lines of Java**.

## Getting Started

### Prerequisites

- **JDK 21** ([Eclipse Temurin](https://adoptium.net/) recommended)
- **PostgreSQL 17** — or Docker, to run it in a container instead
- **Docker & Docker Compose** *(optional, but recommended)*
- Maven is **not** required to be installed globally — the project ships with the Maven Wrapper (`./mvnw`)

### Quick Start

The fastest way to get WorkPulse running locally uses the bundled `dev` profile, which already points at the same database credentials as the Docker Postgres service:

```bash
# 1. Clone the repository
git clone https://github.com/PoyraUmut/workpulse.git
cd workpulse

# 2. Start PostgreSQL only
cd docker
docker compose up -d postgres
cd ..

# 3. Run the backend (dev profile is active by default)
cd backend
./mvnw spring-boot:run
```

The API is now available at **http://localhost:8080**, and Flyway will have automatically applied all pending migrations on startup.

- Swagger UI: **http://localhost:8080/swagger-ui**
- OpenAPI JSON: **http://localhost:8080/api-docs**

> Before running in `dev` mode, review `backend/src/main/resources/application-dev.properties` and update the mail/JWT values to your own if you plan to actually send email or deploy anywhere beyond your machine.

### Environment Configuration

WorkPulse uses Spring Profiles to separate local development from production configuration:

| Profile | Purpose | Config File |
|---|---|---|
| `dev` (default) | Local development, uses locally-defined defaults | `application-dev.properties` |
| `prod` | Production, all secrets injected via environment variables | `application-prod.properties` |

For the **`prod`** profile (used by the full Docker Compose stack, see below), create a `.env` file at the project root:

```env
# Database
DB_URL=jdbc:postgresql://localhost:5432/workpulse
DB_USERNAME=workpulse
DB_PASSWORD=your_db_password

# Mail (SMTP)
MAIL_HOST=smtp.your-provider.com
MAIL_PORT=587
MAIL_USERNAME=your_smtp_username
MAIL_PASSWORD=your_smtp_password

# JWT
JWT_SECRET=your_long_random_jwt_secret
JWT_EXPIRATION=86400000
```

### Running with Docker Compose

To run **both** PostgreSQL and the backend as containers (production-style):

```bash
cd docker
docker compose up --build
```

This builds the backend image from `backend/Dockerfile` (multi-stage: Maven build → slim JRE runtime) and starts:

| Service | Container | Port |
|---|---|---|
| `postgres` | `workpulse-postgres` | `5432` |
| `app` | `workpulse-backend` | `8080` |

The `app` service runs with `SPRING_PROFILES_ACTIVE=prod` and reads its configuration from the `.env` file described above.

## API Documentation

Once the application is running, the full interactive API reference is available via **Swagger UI** at `/swagger-ui`, generated automatically from the codebase — this is the source of truth for exact request/response schemas. The tables below summarize every endpoint for quick reference.

### Authentication Flow

Every user belongs to an organization (tenant). The typical flow is: create an organization → register a user against that organization → log in to receive a JWT → send the JWT as a `Bearer` token on every subsequent request.

```bash
# 1. Register a user under an existing organization
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
        "email": "admin@example.com",
        "password": "SecurePass123!",
        "organizationId": "00000000-0000-0000-0000-000000000000"
      }'

# 2. Log in to receive an access token
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
        "email": "admin@example.com",
        "password": "SecurePass123!"
      }'
# → { "accessToken": "eyJhbGciOi...", "tokenType": "Bearer" }

# 3. Call any protected endpoint using the token
curl http://localhost:8080/api/v1/employees \
  -H "Authorization: Bearer eyJhbGciOi..."
```

All endpoints except `/api/v1/auth/**` require a valid JWT. The **Access** column below shows which roles are additionally required, where applicable — "Authenticated" means any logged-in user, regardless of role.

### Endpoint Reference

<details>
<summary><strong>Authentication</strong> — <code>/api/v1/auth</code> (2 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Register a new user under an organization | Public |
| POST | `/api/v1/auth/login` | Authenticate and receive a JWT | Public |

</details>

<details>
<summary><strong>Organizations</strong> — <code>/api/v1/organizations</code> (5 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/organizations` | Create a new organization (tenant) | Authenticated |
| GET | `/api/v1/organizations` | List organizations (paginated) | Authenticated |
| GET | `/api/v1/organizations/{id}` | Get an organization by ID | Authenticated |
| PUT | `/api/v1/organizations/{id}` | Update an organization | Authenticated |
| DELETE | `/api/v1/organizations/{id}` | Delete an organization | Authenticated |

</details>

<details>
<summary><strong>Departments</strong> — <code>/api/v1/departments</code> (5 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/departments` | Create a department | Authenticated |
| GET | `/api/v1/departments` | List departments (paginated) | Authenticated |
| GET | `/api/v1/departments/{id}` | Get a department by ID | Authenticated |
| PUT | `/api/v1/departments/{id}` | Update a department | Authenticated |
| DELETE | `/api/v1/departments/{id}` | Delete a department | Authenticated |

</details>

<details>
<summary><strong>Employees</strong> — <code>/api/v1/employees</code> (5 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/employees` | Create an employee | SUPER_ADMIN, ADMIN |
| GET | `/api/v1/employees` | List employees (paginated) | SUPER_ADMIN, ADMIN, MANAGER |
| GET | `/api/v1/employees/{id}` | Get an employee by ID | SUPER_ADMIN, ADMIN, MANAGER |
| PUT | `/api/v1/employees/{id}` | Update an employee | SUPER_ADMIN, ADMIN |
| DELETE | `/api/v1/employees/{id}` | Delete an employee | SUPER_ADMIN |

</details>

<details>
<summary><strong>Attendance</strong> — <code>/api/v1/attendance</code> (3 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/attendance/check-in` | Check in for the day | SUPER_ADMIN, ADMIN, MANAGER |
| POST | `/api/v1/attendance/check-out` | Check out for the day | SUPER_ADMIN, ADMIN, MANAGER |
| GET | `/api/v1/attendance` | List attendance records (paginated) | SUPER_ADMIN, ADMIN, MANAGER |

</details>

<details>
<summary><strong>Leave Management</strong> — <code>/api/v1/leaves</code> (5 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/leaves` | Submit a leave request | SUPER_ADMIN, ADMIN, MANAGER |
| GET | `/api/v1/leaves` | List leave requests (paginated) | SUPER_ADMIN, ADMIN, MANAGER |
| GET | `/api/v1/leaves/{id}` | Get a leave request by ID | SUPER_ADMIN, ADMIN, MANAGER |
| PUT | `/api/v1/leaves/{id}/approve` | Approve a leave request | SUPER_ADMIN, ADMIN |
| PUT | `/api/v1/leaves/{id}/reject` | Reject a leave request | SUPER_ADMIN, ADMIN |

</details>

<details>
<summary><strong>Payroll</strong> — <code>/api/v1/payrolls</code> (5 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/payrolls` | Create a payroll record | SUPER_ADMIN, ADMIN, MANAGER |
| GET | `/api/v1/payrolls/{payrollId}` | Get a payroll record by ID | SUPER_ADMIN, ADMIN, MANAGER |
| GET | `/api/v1/payrolls` | List payroll records (paginated) | SUPER_ADMIN, ADMIN, MANAGER |
| POST | `/api/v1/payrolls/{payrollId}/approve` | Approve a payroll record | SUPER_ADMIN, ADMIN |
| POST | `/api/v1/payrolls/{payrollId}/pay` | Mark a payroll record as paid | SUPER_ADMIN, ADMIN |

</details>

<details>
<summary><strong>Performance Reviews</strong> — <code>/api/v1/performance-reviews</code> (5 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/performance-reviews` | Create a performance review | SUPER_ADMIN, ADMIN |
| GET | `/api/v1/performance-reviews/{reviewId}` | Get a review by ID | SUPER_ADMIN, ADMIN |
| GET | `/api/v1/performance-reviews` | List reviews (paginated) | SUPER_ADMIN, ADMIN |
| POST | `/api/v1/performance-reviews/{reviewId}/submit` | Submit a review | SUPER_ADMIN, ADMIN |
| POST | `/api/v1/performance-reviews/{reviewId}/complete` | Mark a review complete | SUPER_ADMIN, ADMIN |

</details>

<details>
<summary><strong>Shifts</strong> — <code>/api/v1/shifts</code> (5 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/shifts` | Create a shift | Authenticated |
| GET | `/api/v1/shifts` | List shifts (paginated) | Authenticated |
| GET | `/api/v1/shifts/{id}` | Get a shift by ID | Authenticated |
| PUT | `/api/v1/shifts/{id}` | Update a shift | Authenticated |
| DELETE | `/api/v1/shifts/{id}` | Delete a shift | Authenticated |

</details>

<details>
<summary><strong>Notifications</strong> — <code>/api/v1/notifications</code> (6 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/notifications` | Create a notification | Authenticated |
| GET | `/api/v1/notifications` | List notifications (paginated) | Authenticated |
| GET | `/api/v1/notifications/{id}` | Get a notification by ID | Authenticated |
| PATCH | `/api/v1/notifications/{id}/read` | Mark a notification as read | Authenticated |
| GET | `/api/v1/notifications/unread-count` | Get the current unread count | Authenticated |
| DELETE | `/api/v1/notifications/{id}` | Delete a notification | Authenticated |

</details>

<details>
<summary><strong>Documents</strong> — <code>/api/v1/documents</code> (6 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/documents` | Upload a document (multipart/form-data) | SUPER_ADMIN, ADMIN, MANAGER |
| GET | `/api/v1/documents` | List documents (paginated) | SUPER_ADMIN, ADMIN, MANAGER |
| GET | `/api/v1/documents/{id}` | Get document metadata by ID | SUPER_ADMIN, ADMIN, MANAGER |
| GET | `/api/v1/documents/{id}/download` | Download a document file | SUPER_ADMIN, ADMIN, MANAGER |
| DELETE | `/api/v1/documents/{id}` | Delete a document | SUPER_ADMIN, ADMIN |
| GET | `/api/v1/documents/employee/{employeeId}` | List documents for a specific employee | SUPER_ADMIN, ADMIN, MANAGER |

</details>

<details>
<summary><strong>Roles</strong> — <code>/api/v1/roles</code> (5 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/roles` | Create a role | Authenticated |
| GET | `/api/v1/roles` | List roles (paginated) | Authenticated |
| GET | `/api/v1/roles/{id}` | Get a role by ID | Authenticated |
| PUT | `/api/v1/roles/{id}` | Update a role | Authenticated |
| DELETE | `/api/v1/roles/{id}` | Delete a role | Authenticated |

</details>

<details>
<summary><strong>Permissions</strong> — <code>/api/v1/permissions</code> (5 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/permissions` | Create a permission | Authenticated |
| GET | `/api/v1/permissions` | List permissions (paginated) | Authenticated |
| GET | `/api/v1/permissions/{id}` | Get a permission by ID | Authenticated |
| PUT | `/api/v1/permissions/{id}` | Update a permission | Authenticated |
| DELETE | `/api/v1/permissions/{id}` | Delete a permission | Authenticated |

</details>

<details>
<summary><strong>Organization Settings</strong> — <code>/api/v1/organization-settings</code> (2 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| GET | `/api/v1/organization-settings` | Get the current organization's settings | Authenticated |
| PUT | `/api/v1/organization-settings` | Update organization settings | Authenticated |

</details>

<details>
<summary><strong>Holidays</strong> — <code>/api/v1/holidays</code> (5 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/holidays` | Create a holiday | Authenticated |
| GET | `/api/v1/holidays` | List holidays (paginated) | Authenticated |
| GET | `/api/v1/holidays/{id}` | Get a holiday by ID | Authenticated |
| PUT | `/api/v1/holidays/{id}` | Update a holiday | Authenticated |
| DELETE | `/api/v1/holidays/{id}` | Delete a holiday | Authenticated |

</details>

<details>
<summary><strong>Dashboard</strong> — <code>/api/v1/dashboard</code> (1 endpoint)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| GET | `/api/v1/dashboard` | Get aggregated dashboard statistics | Authenticated |

</details>

<details>
<summary><strong>Reports & Analytics</strong> — <code>/api/v1/reports/*</code> (6 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| GET | `/api/v1/reports/dashboard` | Overall dashboard report | Authenticated |
| GET | `/api/v1/reports/attendance/summary` | Attendance summary report | Authenticated |
| GET | `/api/v1/reports/departments/summary` | Department summary report | Authenticated |
| GET | `/api/v1/reports/employees/summary` | Employee summary report | Authenticated |
| GET | `/api/v1/reports/leaves/summary` | Leave summary report | Authenticated |
| GET | `/api/v1/reports/payroll/summary` | Payroll summary report | Authenticated |

</details>

<details>
<summary><strong>Audit Logs</strong> — <code>/api/v1/audit-logs</code> (2 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| GET | `/api/v1/audit-logs` | List audit log entries (paginated) | Authenticated |
| GET | `/api/v1/audit-logs/{id}` | Get an audit log entry by ID | Authenticated |

</details>

<details>
<summary><strong>Email (dev utility)</strong> — <code>/api/v1/email</code> (2 endpoints)</summary>

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/v1/email/test` | Send a raw test email | Authenticated · `dev` profile only |
| POST | `/api/v1/email/test-template` | Send a Thymeleaf template test email | Authenticated · `dev` profile only |

</details>

## Roles & Permissions

WorkPulse combines a fixed set of system roles (used for `@PreAuthorize` checks) with a dynamic, database-backed permission system (managed via the Roles/Permissions API).

**System roles** (`UserRole`):

| Role | Typical Access Level |
|---|---|
| `SUPER_ADMIN` | Full platform access, including irreversible operations (e.g. deleting an employee) |
| `ADMIN` | Organization-wide administrative access |
| `MANAGER` | Department/team-level operational access (attendance, leave, payroll entry, documents) |
| `EMPLOYEE` | Standard, self-service level access |

**Sample granular permissions** (`PermissionConstants`, assignable to roles per organization):

`EMPLOYEE_READ` · `EMPLOYEE_CREATE` · `EMPLOYEE_UPDATE` · `EMPLOYEE_DELETE` · `DEPARTMENT_READ` · `DEPARTMENT_CREATE` · `DEPARTMENT_UPDATE` · `DEPARTMENT_DELETE` · `LEAVE_READ` · `LEAVE_CREATE` · `LEAVE_APPROVE` · `DOCUMENT_READ` · `DOCUMENT_UPLOAD` · `DOCUMENT_DELETE` · `PAYROLL_READ` · `PAYROLL_UPDATE` · `REPORT_VIEW` · `NOTIFICATION_SEND`

## Database Schema

The schema is versioned with **Flyway** (`backend/src/main/resources/db/migration`) and currently defines 17 tables:

| Table | Purpose |
|---|---|
| `organizations` | Tenant / company records |
| `organization_settings` | Per-tenant configuration (working hours, leave & payroll policy, etc.) |
| `users` | Application users, credentials, and system role |
| `roles` / `permissions` / `role_permissions` | Fine-grained RBAC (roles, permissions, and their mapping) |
| `departments` | Organizational departments |
| `employees` | Employee records |
| `attendances` | Check-in / check-out records |
| `leave_requests` | Leave requests and their approval state |
| `holidays` | Holiday calendar entries |
| `shifts` | Shift definitions |
| `payrolls` | Payroll runs |
| `performance_reviews` | Performance review cycles |
| `documents` | Uploaded document metadata |
| `notifications` | In-app notifications |
| `audit_logs` | System-wide audit trail |

Hibernate runs in `validate` mode — the schema is never auto-generated; every change ships as a new versioned Flyway migration, which keeps `dev` and `prod` schemas guaranteed to match.

## Testing

The backend uses **JUnit 5** and **Mockito** for service-layer unit tests (22 test classes at the time of writing, covering most modules — see [`docs/features/WORKPULSE_PROGRESS.md`](docs/features/WORKPULSE_PROGRESS.md) for exact coverage status per module).

Run the test suite locally:

```bash
cd backend
./mvnw test
```

Tests also run automatically in CI (`.github/workflows/backend.yml`) on every push and pull request to `main`, against a real, ephemeral PostgreSQL 17 service container — not mocks — so migrations and queries are validated end-to-end.

## Project Status & Roadmap

WorkPulse is under active, sprint-based development. High-level status:

| Phase | Scope | Status |
|---|---|---|
| 1 — Foundation | Auth, JWT, Organizations, Departments, Employees, multi-tenancy | ✅ Complete |
| 2 — Core HR | Dashboard, Leave Management, Attendance Management | ✅ Complete |
| 3 — Business Modules | Payroll, Performance, Shifts, Notifications, Reports, Documents | ✅ Complete |
| 4 — Platform Features | Roles & Permissions, Organization Settings, Holidays, Audit Log | ✅ Complete |
| 5 — Quality & Production | Full unit test coverage, Docker production hardening, CI/CD, monitoring | ⚙️ In progress |
| 6 — Frontend | React admin panel | ⬜ Not started |

For the full sprint-by-sprint history and detailed checklists, see:
- [`docs/features/ROADMAP.md`](docs/features/ROADMAP.md) — feature roadmap by phase/sprint
- [`docs/features/WORKPULSE_PROGRESS.md`](docs/features/WORKPULSE_PROGRESS.md) — current sprint & completion detail
- [`docs/features/Changelog.md`](docs/features/Changelog.md) — chronological change log

**Planned beyond v1:** recruitment & candidate tracking, onboarding, asset management, training management, expense management, an employee self-service portal, a mobile app, a public API, and third-party integrations.

## Contributing

Contributions, issues, and suggestions are welcome.

1. Fork the repository
2. Create a feature branch (`git checkout -b feat/my-feature`)
3. Commit your changes using [Conventional Commits](https://www.conventionalcommits.org/) style (`feat:`, `fix:`, `test:`, `ci:`, `docs:`, …) — matching the project's existing commit history
4. Make sure `./mvnw test` passes locally
5. Push your branch and open a Pull Request against `main`

Every PR is automatically built and tested by the `Backend CI` GitHub Actions workflow.

## License

Distributed under the **MIT License**. See [`LICENSE`](LICENSE) for the full text.

## Author

**Umut Tekin**
GitHub: [@PoyraUmut](https://github.com/PoyraUmut)
Repository: [github.com/PoyraUmut/workpulse](https://github.com/PoyraUmut/workpulse)
