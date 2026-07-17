# WorkPulse Architecture

## Overview

WorkPulse is a multi-module HRMS (Human Resource Management System) built as a SaaS-ready application using Java 21 and Spring Boot.

The project follows a layered architecture, RESTful API principles, DTO-based communication, and clean separation of responsibilities.

---

# Technology Stack

## Backend

- Java 21
- Spring Boot 3.5.x
- Spring Security
- Spring Data JPA
- PostgreSQL
- Maven
- Lombok
- JWT Authentication
- Swagger / OpenAPI (Planned)
- Flyway (Planned)

---

# Architecture

```
                React Admin Panel
                        │
                 REST API (v1)
                        │
              Spring Security
                        │
                JWT Authentication
                        │
            Authentication Filter
                        │
               Role Authorization
                        │
                Tenant Filter (Planned)
                        │
                 REST Controllers
                        │
                    Services
                        │
                 Repositories
                        │
                  PostgreSQL
```

---

# Layer Responsibilities

## Controller

Responsible for:

- Receiving HTTP requests
- Returning HTTP responses
- Request validation
- Pagination
- DTO communication

Controllers never contain business logic.

---

## Service

Responsible for:

- Business rules
- Validation
- Transactions
- Authorization checks
- Domain logic

---

## Repository

Responsible for:

- Database access
- Query methods
- Entity persistence

Uses Spring Data JPA.

---

## Database

Current Database

- PostgreSQL

Future

- Flyway Migration
- Optimized Indexes
- Production Backups

---

# Security Architecture

```
Client

↓

JWT Token

↓

JWT Authentication Filter

↓

UserDetailsService

↓

AuthenticationProvider

↓

Spring Security

↓

Protected Endpoint
```

Current Features

- JWT Authentication
- Stateless Security
- Password Encryption
- Role Authorization (Basic)

Planned

- Multi Tenant Authentication
- RBAC
- Refresh Token
- Email Verification
- Password Reset

---

# Current Modules

## Core

- Common
- Authentication

## HR Modules

- Organization
- Department
- Employee
- Attendance
- Leave Management
- Dashboard

---

# Planned Modules

## SaaS Foundation

- Multi Tenant
- RBAC
- Company Settings
- Employee Profile 2.0

## Business

- Performance Review
- Payroll
- Shift Management
- Notifications
- Reports
- Document Management

## Enterprise

- Email Service
- Audit Logs
- Activity Timeline
- Global Search
- Docker Production
- Flyway
- Testing

---

# Coding Standards

- Layered Architecture
- DTO Based API
- Mapper Pattern
- Constructor Injection
- Global Exception Handling
- Validation
- Pagination
- Logging
- Business Exception Pattern
- RESTful API Design

---

# API Standards

Base URL

```
/api/v1
```

Response Format

- DTO Based
- JSON
- Pagination Support
- Proper HTTP Status Codes

---

# Project Goals

## Technical Goals

- Clean Architecture
- SOLID Principles
- Maintainable Codebase
- Modular Structure
- Testable Services
- SaaS Ready Architecture

## Business Goals

- Multi-company support
- Production-ready HRMS
- Commercial SaaS product
- Real-world business workflows

---

# Future Architecture

```
React Admin Panel

↓

API Gateway

↓

JWT Filter

↓

Tenant Resolution

↓

RBAC Authorization

↓

Controllers

↓

Services

↓

Repositories

↓

PostgreSQL
```

This architecture will support multiple companies, isolated tenant data, scalable business modules, and production deployment.