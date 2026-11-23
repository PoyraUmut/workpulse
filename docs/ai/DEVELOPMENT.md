# Development Guide

## Prerequisites

- JDK 21
- Maven Wrapper or Maven
- PostgreSQL for local backend development, or Docker Desktop for the provided Compose setup
- Node.js/npm compatible with the frontend's Vite toolchain

## Backend

The backend Maven project lives in `backend/`.

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

The default active profile is `dev`. Its configuration currently expects a local PostgreSQL database and has development mail/JWT configuration in `application.properties`. Do not copy committed values from that file into new documentation, tickets, or client code; migrate plaintext secrets to environment-backed configuration before a real deployment.

Useful commands:

```powershell
cd backend
.\mvnw.cmd test
.\mvnw.cmd -Dtest=SomeServiceImplTest test
```

The API documentation UI is configured at `/swagger-ui`; OpenAPI JSON is configured at `/api-docs`.

## Database and migrations

Flyway runs from `backend/src/main/resources/db/migration`.

- `V1__init_clean.sql` is a PostgreSQL dump-style baseline.
- `V2__alter_users_and_invitations.sql` is currently an uncommitted working-tree migration for owner/user linkage and invitation tokens.

Use a disposable local database when validating migration changes. Production configuration uses Flyway validation and does not allow schema drift to be silently accepted. See [DATABASE.md](DATABASE.md).

## Frontend

```powershell
cd frontend
npm install
npm run dev
```

Set `VITE_API_URL` to the backend address appropriate for the current environment. The backend's default CORS allowance is the Vite default origin, `http://localhost:5173`.

## Docker

`docker/docker-compose.yml` starts PostgreSQL and the backend application. The backend image is built by `backend/Dockerfile` using Maven and Java 21.

Before relying on Compose, inspect the current `env_file` reference in `docker/docker-compose.yml`: it points to `../frontend/.env` in the present working tree. This is inconsistent with older setup notes that describe a root `.env`, so verify the file location and contents in your environment rather than assuming either convention.

## Testing boundaries

The project contains JUnit 5/Mockito-oriented service tests. For service tests, favor unit tests with mocked repositories, mappers, tenant/audit services, and external adapters; do not introduce Spring context, database containers, or HTTP integration tests unless the task explicitly calls for them.

Run targeted tests while changing a service, then the backend suite before a merge when dependencies permit. Existing uncommitted source changes may make a full compilation fail independently of a test being written; distinguish that condition from a test failure and record it accurately.

## Safe contribution workflow

1. Start with `git status --short`; this project may contain user-owned uncommitted work.
2. Inspect entity, DTO, mapper, repository, service, parent classes, and existing tests before adding a unit test.
3. Keep tenant filtering and audit logging intact in service changes.
4. Add or update Flyway migration scripts rather than editing an applied migration.
5. Never commit credential values, JWT secrets, generated upload files, or local environment files.
