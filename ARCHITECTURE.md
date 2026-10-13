# Fix My Way: System Architecture & Request-Flow Guide

This document explains the architectural design, layering, patterns, and request execution flow for the **Fix My Way** Spring Boot application.

---

## 1. Core Architectural Overview

Fix My Way follows a **Clean Layered Architecture (Modular Monolith)** with strict separation of concerns.

```text
┌─────────────────────────────────────────────────────────┐
│                     HTTP Client                         │
└────────────────────────────┬────────────────────────────┘
                             │ Request / Response JSON
                             ▼
┌─────────────────────────────────────────────────────────┐
│              Controller Layer (REST API)                │
└────────────────────────────┬────────────────────────────┘
                             │ Request DTO / Response DTO
                             ▼
┌─────────────────────────────────────────────────────────┐
│                   Bean Validation                       │
└────────────────────────────┬────────────────────────────┘
                             │ Validated Request DTO
                             ▼
┌─────────────────────────────────────────────────────────┐
│                    Mapper Layer                         │
└────────────────────────────┬────────────────────────────┘
                             │ Entity / DTO Transformations
                             ▼
┌─────────────────────────────────────────────────────────┐
│              Service Layer (Business Logic)             │
└────────────────────────────┬────────────────────────────┘
                             │ Domain Entities
                             ▼
┌─────────────────────────────────────────────────────────┐
│               Repository Layer (Data Access)            │
└────────────────────────────┬────────────────────────────┘
                             │ Spring Data JPA / Hibernate
                             ▼
┌─────────────────────────────────────────────────────────┐
│             PostgreSQL / H2 Test Database              │
└─────────────────────────────────────────────────────────┘
```

---

## 2. Layer Responsibilities

| Layer | Package | Primary Responsibility | Rules & Boundaries |
|---|---|---|---|
| **Controller** | `com.fixmyway.controller` | Handles HTTP requests, endpoint routing, HTTP status codes, and wraps responses in `ApiResponse<T>`. | Does **not** contain business logic or direct entity mapping code. Deals exclusively with DTOs. |
| **Request DTO** | `com.fixmyway.dto.request` | Defines incoming API payload contracts and validation constraints (`@Valid`, `@NotNull`, `@NotBlank`). | Pure POJOs. Never persisted to database. |
| **Response DTO** | `com.fixmyway.dto.response` | Defines outgoing API responses returned to clients. | Prevents exposure of internal database entity fields (e.g. passwords, lazy proxies). |
| **Mapper** | `com.fixmyway.mapper` | Converts Request DTOs $\rightarrow$ Entities and Entities $\rightarrow$ Response DTOs. | Isolated Spring `@Component` beans injected via constructors. |
| **Service** | `com.fixmyway.service` | Encapsulates core domain workflows, transaction boundaries (`@Transactional`), business rules, and logging. | Orchestrates repositories and mappers. Does not handle HTTP concerns directly. |
| **Repository** | `com.fixmyway.repository` | Spring Data JPA interfaces providing database operations and derived query methods. | Inherits from `JpaRepository<T, ID>`. |
| **Entity** | `com.fixmyway.entity` | JPA/Hibernate domain models mapping to database tables. | Uses `@Entity`, `@Table`, relational annotations (`@ManyToOne`, `@OneToOne`). Never exposed directly over REST endpoints. |
| **Security** | `com.fixmyway.security` | Manages Spring Security configuration, JWT generation/validation, password encoding (`BCrypt`), and request authentication filters. | Intercepts requests, validates Bearer tokens in headers, populates `SecurityContext`. |

---

## 3. End-to-End Request & Response Flow

### Example: Registering a Complaint (`POST /api/complaints`)

```text
HTTP POST /api/complaints (JSON Body)
                 ↓
      ComplaintController
                 ↓
    ComplaintRequest (Request DTO)
                 ↓
 Jakarta Bean Validation (@Valid check)
                 ↓
         ComplaintService
                 ↓
         ComplaintMapper
      (Request DTO → Entity)
                 ↓
       ComplaintRepository
                 ↓
         Spring Data JPA
                 ↓
            Hibernate
                 ↓
        PostgreSQL Database
                 ↓
          Complaint Entity
                 ↓
         ComplaintMapper
      (Entity → Response DTO)
                 ↓
  ComplaintResponse (Response DTO)
                 ↓
      ApiResponse<ComplaintResponse>
                 ↓
      HTTP 201 Created Response
```

---

## 4. Authentication & JWT Security Flow

```text
Client Application                                           Server (Spring Boot)
   │                                                                 │
   ├────── 1. POST /api/auth/register or /api/auth/login ───────────▶│ AuthController
   │          (email, password, etc.)                                │        ↓
   │                                                                 │ AuthService verifies credentials
   │                                                                 │ (BCryptPasswordEncoder)
   │                                                                 │        ↓
   │                                                                 │ JwtService generates JWT
   │                                                                 │        ↓
   │◀───── 2. HTTP 200/201 (JSON with Bearer JWT Token) ─────────────┤ Return AuthResponse
   │                                                                 │
   │                                                                 │
   ├────── 3. POST /api/complaints ─────────────────────────────────▶│ JwtAuthenticationFilter
   │          Header: "Authorization: Bearer <jwt_token>"            │        ↓
   │                                                                 │ JwtService validates token
   │                                                                 │        ↓
   │                                                                 │ Set SecurityContextHolder authentication
   │                                                                 │        ↓
   │                                                                 │ ComplaintController processes request
   │                                                                 │
```

---

## 5. Summary of Key Learning Points

1. **Why use DTOs?**
   - Decouples API contract from internal database schemas.
   - Prevents JSON serialization loops (e.g. bidirectional JPA relationships).
   - Allows fine-grained control over what data clients receive and send.

2. **Why use Mappers?**
   - Keeps Controllers and Services clean and readable.
   - Avoids scattered, repetitive `setX()`, `getY()` mapping logic across the application.

3. **Why use Constructor Injection?**
   - Improves testability by allowing dependencies to be injected easily via constructor/Mockito.
   - Ensures immutability (`final` fields) and prevents uninitialized dependencies at runtime.
