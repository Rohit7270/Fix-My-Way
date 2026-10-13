# Fix My Way: Smart Road Maintenance Backend

[![GitHub Repository](https://img.shields.io/badge/GitHub-Rohit7270%2FFix--My--Way-blue?logo=github)](https://github.com/Rohit7270/Fix-My-Way)
[![Java](https://img.shields.io/badge/Java-17%2B-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Spring Security](https://img.shields.io/badge/Spring%20Security-JWT-red.svg)](https://spring.io/projects/spring-security)
[![Spring Data JPA](https://img.shields.io/badge/Spring%20Data%20JPA-Hibernate-blue.svg)](https://spring.io/projects/spring-data-jpa)
[![OpenAPI](https://img.shields.io/badge/OpenAPI-3.0%20%2F%20Swagger-green.svg)](http://localhost:8080/swagger-ui.html)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue.svg)](https://www.postgresql.org/)
[![Maven](https://img.shields.io/badge/Build-Maven-C71A36.svg)](https://maven.apache.org/)

A production-ready Spring Boot backend for managing municipal road repair complaints, citizen reports, maintenance worker dispatches, and real-time repair workflows. Features PostgreSQL persistence, stateless Spring Security + JWT authentication, privacy-hardened public APIs, dynamic pagination and filtering, and interactive OpenAPI 3 (Swagger UI) documentation.

---

## Table of Contents

- [Key Features](#key-features)
- [Technology Stack](#technology-stack)
- [Architecture & Design](#architecture--design)
- [Prerequisites](#prerequisites)
- [Environment Variables & Configuration](#environment-variables--configuration)
- [Local Setup & Startup Instructions](#local-setup--startup-instructions)
- [Frontend Integration & CORS](#frontend-integration--cors)
- [Testing & Build Commands](#testing--build-commands)
- [Interactive API Documentation (Swagger / OpenAPI)](#interactive-api-documentation-swagger--openapi)
- [API Endpoints Overview](#api-endpoints-overview)
- [Example API Requests (cURL)](#example-api-requests-curl)
- [Security & Privacy Guarantees](#security--privacy-guarantees)

---

## Key Features

- **Complaint Lifecycle Management**: Strict, stateful workflow transitions from report to resolution:
  $$\text{PENDING} \longrightarrow \text{VERIFIED} \longrightarrow \text{ASSIGNED} \longrightarrow \text{IN\_PROGRESS} \longrightarrow \text{RESOLVED}$$
  *(Supports administrative rejection and reporter deletion while in PENDING status)*.
- **Worker Maintenance Dispatch**: Workers log on-site repairs with transaction boundaries, status updates, and database-level concurrency protection against duplicate repair starts (`409 Conflict`).
- **Privacy-Hardened Public APIs**: Public complaint views return stripped citizen summaries (`UserSummaryResponse`) with only `id` and `name`, shielding email addresses, phone numbers, and sensitive PII. Full profile details are restricted to authorized self and administrative views.
- **Pagination, Sorting & Filtering**: Standardized `PagedResponse<T>` envelope supporting page boundaries (`1–100`), multi-attribute filtering (by `status`, `severity`, `locationId`, `assignedWorkerId`, and `reporterId`), and repeated sort keys (e.g. `?sort=status,desc&sort=createdAt,asc`).
- **Stateless JWT Security**: Role-based access control (`ROLE_CITIZEN`, `ROLE_WORKER`, `ROLE_ADMIN`) with BCrypt password hashing and custom authentication filters.
- **Multipart Media Uploads**: Citizens can report road hazards with optional image file attachments (JPEG, PNG, WebP up to 10MB) or direct JSON payloads.
- **OpenAPI 3.0 / Swagger UI**: Fully documented schemas, query parameters, request bodies, role constraints, and error response contracts.

---

## Technology Stack

| Component | Technology | Version |
|---|---|---|
| **Language** | Java (LTS) | 17+ (or 21) |
| **Framework** | Spring Boot | 3.2.5 |
| **Security & Auth** | Spring Security, JJWT (Java JWT) | 6.x / 0.12.6 |
| **ORM & Persistence** | Spring Data JPA, Hibernate | 6.x |
| **Database** | PostgreSQL (Production/Local), H2 (In-Memory for Tests) | 16 |
| **API Documentation** | SpringDoc OpenAPI Starter WebMVC UI | 2.5.0 |
| **Validation** | Jakarta Bean Validation (Hibernate Validator) | 3.x |
| **Build Tool** | Apache Maven | 3.8+ |
| **Containerization** | Docker, Docker Compose | 24+ |

---

## Architecture & Design

Fix My Way adheres to a clean layered architecture that prevents domain leakage:

$$\text{Controller} \longrightarrow \text{Request DTO} \longrightarrow \text{Mapper} \longrightarrow \text{Service} \longrightarrow \text{Repository} \longrightarrow \text{Database}$$
$$\text{Database} \longrightarrow \text{Entity} \longrightarrow \text{Mapper} \longrightarrow \text{Response DTO} \longrightarrow \text{ApiResponse} \longrightarrow \text{HTTP Client}$$

- **Entities**: Persistent models (`User`, `Complaint`, `Location`, `MaintenanceRecord`) are isolated from the web layer.
- **DTOs & Mappers**: Separate request contracts and response contracts ensure no internal database IDs or hashes escape.
- **Standard Envelopes**: All responses wrap inside `ApiResponse<T>`, `PagedResponse<T>`, or RFC 7807-style `ErrorResponse`.

---

## Prerequisites

Ensure you have the following installed locally:
- **Java Development Kit (JDK)**: Version 17 or higher (`java -version`)
- **Apache Maven**: Version 3.8 or higher (`mvn -version`)
- **PostgreSQL**: Version 15 or 16 (or Docker Desktop)
- **Git**

---

## Environment Variables & Configuration

The application uses standard Spring configuration in `src/main/resources/application.properties` with environment variable overrides:

| Variable | Description | Default Value | Example / Recommended |
|---|---|---|---|
| `SPRING_DATASOURCE_URL` | PostgreSQL JDBC connection URL | `jdbc:postgresql://localhost:5432/fixmyway` | `jdbc:postgresql://localhost:5432/fixmyway` |
| `SPRING_DATASOURCE_USERNAME` | PostgreSQL database user | `postgres` | `db_user` |
| `SPRING_DATASOURCE_PASSWORD` | PostgreSQL database password | `postgres` | `db_password` |
| `APP_UPLOAD_DIR` | Filesystem directory for complaint images | `uploads` | `/app/uploads` (Docker) or `uploads` (Local) |
| `JWT_SECRET` | 256-bit secret key for HMAC-SHA256 JWT signing | *(Development fallback provided)* | `your-secure-base64-encoded-secret-key-min-256-bits` |
| `JWT_EXPIRATION_MS` | JWT token lifespan in milliseconds | `86400000` (24 hours) | `86400000` |
| `SERVER_PORT` | HTTP server listening port | `8080` | `8080` |

### Generating a Strong JWT Secret
The application requires a minimum 256-bit secret key for HMAC-SHA256 signature verification. You can quickly generate a secure key using OpenSSL or Java:

```bash
# Using OpenSSL (recommended):
openssl rand -base64 32

# Or using PowerShell on Windows:
[Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Minimum 0 -Maximum 256 }))
```

Set this value as an environment variable before running the application:
```bash
# Linux / macOS
export JWT_SECRET="your_generated_secret_string"

# Windows PowerShell
$env:JWT_SECRET="your_generated_secret_string"
```

> [!IMPORTANT]
> For production environments, never commit JWT secrets to source control. Always supply `JWT_SECRET` via secure environment variables or a secret management system.

---

## Local Setup & Startup Instructions

### 1. Clone the Repository
```bash
git clone https://github.com/Rohit7270/Fix-My-Way.git
cd Fix-My-Way
```

### 2. Running with Docker Compose (Full Stack)

`docker-compose.yml` configures both the PostgreSQL database and the Spring Boot application container, including persistent volumes for PostgreSQL data and uploaded complaint images:

```bash
# (Optional) Export a custom JWT secret for Docker Compose:
export JWT_SECRET=$(openssl rand -base64 32)

# Start both PostgreSQL and the Spring Boot application:
docker compose up -d --build
```

If `JWT_SECRET` is not set in the host environment, Docker Compose provides a development fallback so the container starts reliably without crashing.

#### Persistent Upload Volume Management
Uploaded road hazard images are stored in a dedicated named Docker volume (`fixmyway_uploads`) mounted at `/app/uploads` inside the container (matching `APP_UPLOAD_DIR`). Uploaded images persist across container restarts and rebuilds.

```bash
# List Docker volumes:
docker volume ls

# Inspect the upload volume details and mount path:
docker volume inspect fix-my-way_fixmyway_uploads

# Remove the upload volume to reset development upload data (when containers are stopped):
docker compose down -v
# Or remove only the upload volume:
docker volume rm fix-my-way_fixmyway_uploads
```

### 3. Running Locally with Maven

#### Step 1: Start PostgreSQL
You can start just the PostgreSQL container:
```bash
docker compose up -d postgres
```
Or use a local PostgreSQL instance:
```sql
CREATE DATABASE fixmyway;
```

#### Step 2: Run the Backend Application
```bash
# On Linux / macOS
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/fixmyway \
JWT_SECRET=$(openssl rand -base64 32) \
mvn spring-boot:run

# On Windows PowerShell
$env:SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/fixmyway"
$env:JWT_SECRET="your_secure_256_bit_secret_key"
mvn spring-boot:run
```

The application will start on `http://localhost:8080`.

---

## Frontend Integration & CORS

Cross-Origin Resource Sharing (CORS) is enabled in `SecurityConfig.java` to support local frontend development servers out of the box:

- **Allowed Origins**: `http://localhost:3000` (React / Next.js) and `http://localhost:5173` (Vite / Vue)
- **Allowed HTTP Methods**: `GET`, `POST`, `PUT`, `DELETE`, `OPTIONS`
- **Allowed Headers**: `Authorization`, `Content-Type`, `X-Requested-With`, `Accept`
- **Exposed Headers**: `Authorization`
- **Credentials**: Allowed (`allowCredentials(true)` for cookies / auth headers)

To modify or add additional frontend client origins for deployment or staging, adjust the origin list in `SecurityConfig#corsConfigurationSource()`:
```java
configuration.setAllowedOrigins(List.of("http://localhost:3000", "http://localhost:5173", "https://yourfrontend.com"));
```

---

## Testing & Build Commands

Fix My Way includes comprehensive test suites covering security authorization, complaint lifecycles, maintenance workflows, pagination, privacy assertions, and OpenAPI documentation endpoints.

### Run Unit and Integration Tests
```bash
mvn test
```
*Note: Automated tests execute using an isolated in-memory H2 database with zero external database dependencies.*

### Run Full Verification (Tests + Packaging)
```bash
mvn clean verify
```

### Build Executable JAR
```bash
mvn clean package -DskipTests
```
The resulting executable JAR will be generated at `target/fix-my-way-1.0.0.jar`. Run it with:
```bash
java -jar target/fix-my-way-1.0.0.jar
```

---

## Interactive API Documentation (Swagger / OpenAPI)

Once the backend is running, you can explore, test, and inspect all endpoints via the interactive Swagger UI:

- **Swagger UI**: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **OpenAPI 3 JSON Spec**: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)
- **OpenAPI 3 YAML Spec**: [http://localhost:8080/v3/api-docs.yaml](http://localhost:8080/v3/api-docs.yaml)

### Using Bearer Authentication in Swagger UI:
1. Navigate to `http://localhost:8080/swagger-ui.html`.
2. Expand the `Authentication` section and execute `POST /api/auth/login` (or `POST /api/auth/register`).
3. Copy the `token` string from the response body.
4. Click the green **Authorize** button at the top right of the Swagger UI page.
5. Enter the token in the `Value` field (e.g. `your_token_here` or `Bearer your_token_here`) and click **Authorize**.
6. All secured endpoints will now include the Bearer token in subsequent requests.

---

## API Endpoints Overview

### Public Endpoints (No Token Required)

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/auth/register` | Register a new citizen account (automatically assigned `CITIZEN` role; worker and admin accounts are created via `/api/users`) |
| `POST` | `/api/auth/login` | Authenticate and obtain JWT access token |
| `GET` | `/api/complaints` | Public complaint list with pagination, filtering, and privacy-shielded user summaries |
| `GET` | `/api/complaints/{id}` | View single complaint details (sanitized summary for public callers) |
| `GET` | `/api/complaints/location/{locationId}` | Retrieve paginated complaints for a specific location zone |
| `GET` | `/api/complaints/images/{filename:.+}` | Retrieve uploaded road hazard photo |
| `GET` | `/api/locations` | List registered municipal locations (optional filter `?city=`) |
| `GET` | `/api/locations/{id}` | Retrieve location coordinates and address details by ID |
| `GET` | `/v3/api-docs/**` | OpenAPI JSON / YAML documentation |
| `GET` | `/swagger-ui/**` | Interactive Swagger UI assets |

### Protected Endpoints (Bearer Token Required)

| Method | Endpoint | Required Role | Description |
|---|---|---|---|
| `POST` | `/api/complaints` | Authenticated (`CITIZEN` / `ADMIN`) | Submit a new complaint (JSON or multipart with photo; reporter defaults to authenticated user) |
| `GET` | `/api/complaints/user/{userId}` | `CITIZEN` (Own) or `ADMIN` | Retrieve complaints filed by a specific user |
| `GET` | `/api/complaints/worker/{workerId}` | `WORKER` (Own) or `ADMIN` | Retrieve complaints assigned to a worker |
| `PUT` | `/api/complaints/{id}/status` | `ADMIN` | Update general complaint status (`VERIFIED` or `REJECTED`; `IN_PROGRESS` and `RESOLVED` are managed via `/api/maintenance`) |
| `PUT` | `/api/complaints/{id}/assign` | `ADMIN` | Assign a registered worker to a complaint (transitions to `ASSIGNED`) |
| `DELETE` | `/api/complaints/{id}` | `ADMIN` or Reporter (if `PENDING`) | Delete a complaint (citizen reporter may delete only while in `PENDING` status) |
| `POST` | `/api/maintenance` | `WORKER` or `ADMIN` | Start a maintenance job for an assigned complaint (transitions to `IN_PROGRESS`) |
| `PUT` | `/api/maintenance/{id}/complete` | `WORKER` (Assigned) or `ADMIN` | Complete maintenance with notes (transitions to `RESOLVED`) |
| `GET` | `/api/maintenance` | `WORKER` or `ADMIN` | List all maintenance repair logs |
| `GET` | `/api/maintenance/{id}` | `WORKER` or `ADMIN` | Get maintenance record by ID |
| `GET` | `/api/maintenance/complaint/{complaintId}` | `WORKER` or `ADMIN` | Get active or completed maintenance record for complaint |
| `GET` | `/api/maintenance/worker/{workerId}` | `WORKER` (Own) or `ADMIN` | Get repair history of worker |
| `POST` | `/api/locations` | Authenticated | Register a new municipal location zone |
| `POST` | `/api/users` | `ADMIN` | Provision user account with explicit role (`CITIZEN`, `WORKER`, `ADMIN`) |
| `GET` | `/api/users` | `ADMIN` | List users with optional role filter (`?role=`) |
| `GET` | `/api/users/{id}` | `ADMIN` or Self | View user profile |
| `PUT` | `/api/users/{id}` | `ADMIN` or Self | Update user profile (role modification requires `ADMIN`) |
| `DELETE` | `/api/users/{id}` | `ADMIN` | Delete user account (cannot self-delete) |

---

## Example API Requests (cURL)

*Note: All tokens, IDs, and credentials below are placeholders for demonstration purposes.*

### 1. Register a Citizen
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Jane Citizen",
    "email": "jane.citizen@example.com",
    "password": "Password123!",
    "phone": "555-0199"
  }'
```
*Note: Public registration automatically provisions accounts with `CITIZEN` role. Staff (`WORKER`) and administrator (`ADMIN`) accounts are provisioned via `POST /api/users` by an existing admin.*

### 2. Login & Receive JWT
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "jane.citizen@example.com",
    "password": "Password123!"
  }'
```
*Sample Response:*
```json
{
  "success": true,
  "message": "User authenticated successfully",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.placeholder_token...",
    "tokenType": "Bearer",
    "user": {
      "id": 1,
      "name": "Jane Citizen",
      "email": "jane.citizen@example.com",
      "phone": "555-0199",
      "role": "CITIZEN",
      "createdAt": "2026-10-12T10:30:00"
    }
  },
  "timestamp": "2026-10-12T10:30:00"
}
```

### 3. Submit a Complaint (JSON)
```bash
curl -X POST http://localhost:8080/api/complaints \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your_bearer_token_here>" \
  -d '{
    "description": "Deep pothole near the intersection causing vehicle damage",
    "severity": "HIGH",
    "locationId": 1
  }'
```

### 4. Submit a Complaint with Image (Multipart Form)
```bash
curl -X POST http://localhost:8080/api/complaints \
  -H "Authorization: Bearer <your_bearer_token_here>" \
  -F "description=Severe asphalt cracking on Main Street" \
  -F "severity=MEDIUM" \
  -F "locationId=1" \
  -F "image=@/path/to/pothole_photo.jpg"
```

### 5. Browse Complaints with Pagination, Sorting & Filtering
```bash
# Retrieve page 0, size 10, filtered to PENDING complaints at location 1, sorted by severity desc and creation date asc:
curl -X GET "http://localhost:8080/api/complaints?page=0&size=10&status=PENDING&locationId=1&sort=severity,desc&sort=createdAt,asc"
```

### 6. Assign Worker to Complaint (Admin Only)
```bash
curl -X PUT http://localhost:8080/api/complaints/101/assign \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <admin_bearer_token_here>" \
  -d '{
    "workerId": 5
  }'
```

### 7. Start Maintenance Job (Worker / Admin)
```bash
curl -X POST http://localhost:8080/api/maintenance \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <worker_bearer_token_here>" \
  -d '{
    "complaintId": 101,
    "workerId": 5,
    "notes": "Crew arrived on-site. Beginning asphalt resurfacing."
  }'
```

### 8. Complete Maintenance Job (Worker / Admin)
```bash
curl -X PUT "http://localhost:8080/api/maintenance/45/complete?notes=Repairs%20finished%20and%20safety%20barriers%20removed" \
  -H "Authorization: Bearer <worker_bearer_token_here>"
```

---

## Security & Privacy Guarantees

1. **Zero Domain Exposure**: Internal JPA entities and password hashes are never exposed directly to REST clients.
2. **Citizen Privacy Shielding**: Public complaints return sanitized `UserSummaryResponse` structures (`id`, `name`). Contact details like email addresses and phone numbers are omitted.
3. **Cross-Tenant Authorization**: Citizens cannot view complaints reported by other citizens via `/api/complaints/user/{userId}` (returns `403 Forbidden`). Workers cannot view other workers' assignments via `/api/complaints/worker/{workerId}`.
4. **Lifecycle Integrity**: Status transitions are strictly enforced. Terminal complaints (`RESOLVED`, `CANCELLED`, `REJECTED`) cannot be modified or reopened.
5. **Concurrency Safety**: Starting maintenance on an already active complaint is blocked at both the service layer and database uniqueness constraint level, safely returning `409 Conflict`.
