# Current State Snapshot

Snapshot basis: repository working tree inspected on 2026-09-23. This includes committed code and local uncommitted changes visible in the workspace. It does not claim that uncommitted work is merge-ready.

## What is implemented

- Spring Boot backend with controller/service/repository/entity/DTO/mapper organization.
- PostgreSQL/Flyway persistence for organizations, users, employees, departments, attendance, leave, payroll, performance, shifts, documents, notifications, roles, permissions, settings, holidays, audit logs, and related records.
- JWT authentication, tenant context propagation, BCrypt password encoding, global application exception handling, and method-level authorization in selected services.
- CRUD/workflow APIs for the core HR domains, dashboard, report summaries, audit log reads, and development email endpoints.
- A React/Vite frontend foundation with providers, router, login flow, and registration-related UI files.
- Docker configuration for PostgreSQL plus the backend and a Maven/JDK 21 backend build.

## Present but incomplete or uncommitted

- Onboarding controller/service/DTO work creates an organization, its defaults, a general department, an owner employee, and an administrator user in one transaction.
- User-to-employee linkage and employee `isOwner` fields are present as working-tree changes, with a V2 Flyway migration.
- Invitation token entity/service and migration work are present, but there is no controller API and the service calls an absent `EmailService.send(...)` signature.
- Frontend login wiring calls the backend but does not yet persist a token, navigate on success, or authorize later API calls.
- Register UI exists in the working tree, while the supported backend registration/onboarding contract has not been reconciled.

## Critical inconsistencies to resolve

| Area | Observed mismatch | Consequence |
| --- | --- | --- |
| Onboarding security | `/onboarding` is outside the public `/api/v1/auth/**` matcher. | A sign-up-style endpoint requires authentication unless security configuration changes. |
| Invitation/email integration | `InvitationServiceImpl` calls an undeclared email-service method. | The current source set cannot compile cleanly until the integration is made internally consistent. |
| Environment location | Compose references `../frontend/.env`; older notes refer to root `.env`. | Containers may start with missing or unintended configuration. |
| Frontend authentication | Login does not retain/attach the returned JWT or redirect. | The UI cannot complete an authenticated user journey. |
| Planning versus code | Existing roadmap says frontend auth is pending, while partial auth/onboarding files are in the worktree. | Planning status is stale unless updated after merge decisions. |
| Secrets | Development configuration contains plaintext credential/secret material. | Credentials can leak and deployment configuration is unsafe to reuse. |

## Architecture constraints to retain

- Scope every organization-owned read/write through tenant context or explicit organization checks.
- Preserve audit logging for service operations that already use `AuditLogService`.
- Keep `Organization`, `User`, and `Employee` as distinct concepts; a user account does not universally imply an employee record.
- Do not mutate applied Flyway migrations; append new numbered migrations.
- Keep unit tests isolated from Spring context and database infrastructure unless a test strategy explicitly changes.

## Suggested next validation gate

Before introducing more features, compile the current worktree after resolving the invitation/email interface mismatch, apply the migrations to a clean local PostgreSQL instance, execute focused service tests, and manually exercise the chosen registration/onboarding route with its intended authorization configuration. This is a recommended validation sequence, not a code change made by this documentation task.

