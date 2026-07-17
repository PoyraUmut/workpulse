# WorkPulse Architecture

Backend

- Java 21
- Spring Boot
- PostgreSQL

Architecture

Controller

↓

Service

↓

Repository

↓

Database

Security

JWT

↓

Authentication Filter

↓

UserDetailsService

↓

AuthenticationProvider

↓

Spring Security

Modules

- Common
- Organization
- Department
- Employee
- Authentication

Coding Rules

- DTO based API
- Mapper Pattern
- Global Exception Handling
- Validation
- Pagination
- Logging