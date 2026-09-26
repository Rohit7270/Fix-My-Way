# Fix My Way: Smart Road Maintenance Backend

[![GitHub Repository](https://img.shields.io/badge/GitHub-Rohit7270%2FFix--My--Way-blue?logo=github)](https://github.com/Rohit7270/Fix-My-Way)
[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Spring Data JPA](https://img.shields.io/badge/Spring%20Data%20JPA-Hibernate-blue.svg)](https://spring.io/projects/spring-data-jpa)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue.svg)](https://www.postgresql.org/)
[![Maven](https://img.shields.io/badge/Build-Maven-C71A36.svg)](https://maven.apache.org/)

A robust, enterprise-grade Spring Boot backend for managing municipal road maintenance complaints, citizen reports, repair statuses, and maintenance workflows through RESTful APIs with PostgreSQL persistence.

---

## Key Highlights & Architecture

- **Complaint Workflow Engine**: Implemented full lifecycle tracking for road maintenance complaints through defined state transitions:
  $$\text{PENDING} \longrightarrow \text{VERIFIED} \longrightarrow \text{ASSIGNED} \longrightarrow \text{IN\_PROGRESS} \longrightarrow \text{RESOLVED}$$
  *(with support for rejection and cancellation workflows)*.
- **RESTful API Endpoints**: Comprehensive suite of endpoints for complaint registration, retrieval (by user, location, worker, status), workflow transitions, worker assignments, and user/location management.
- **Relational Database Design with Spring Data JPA & Hibernate**: Built relational mappings persisting complaints, users, geographical coordinates/locations, and repair records in PostgreSQL with cascading integrity and repository abstractions.
- **Structured JSON Communication**: Standardized request DTO validation (`@Valid`, Bean Validation) and uniform response models (`ApiResponse<T>`, `ComplaintResponse`, `UserResponse`, `LocationResponse`, `MaintenanceResponse`, `ErrorResponse`) for structured communication between backend and client applications.
- **Layered Architecture**: Clear separation of concerns structured into Controllers, Services, Repositories, DTOs, and JPA Entity models.
- **Tech Stack**: Java 17, Spring Boot, Spring Data JPA, Hibernate, PostgreSQL, REST APIs, Maven, Git.

---

## Tech Stack

| Component | Technology |
|---|---|
| **Language** | Java 17 (LTS) |
| **Framework** | Spring Boot 3.2.5 |
| **ORM & Persistence** | Spring Data JPA, Hibernate 6 |
| **Database** | PostgreSQL 16 (H2 In-Memory for automated tests) |
| **Validation** | Jakarta Bean Validation (Hibernate Validator) |
| **Utilities** | Lombok, Jackson JSON |
| **Testing** | JUnit 5, Spring Boot Test, MockMvc, AssertJ |
| **Build & DevOps** | Maven, Docker, Docker Compose, Git |

---

## Database Schema & Entity Relationships

The relational model persists municipal operations into four core entities:

```
  ┌──────────────┐             ┌─────────────────────┐
  │     User     │ 1         * │      Complaint      │
  │ (CITIZEN,    │────────────▶│ (status, severity,  │
  │  WORKER,     │ (reportedBy)│  imageUrl, desc)    │
  │  ADMIN)      │             └──────────┬──────────┘
  └──────┬───────┘                        │
         │ 1                              │ *
         │                                │
         │ (assignedWorker)               ▼ 1
         │ *                   ┌─────────────────────┐
         ├────────────────────▶│      Location       │
         │                     │ (lat, lng, address, │
         │                     │  city, area)        │
         ▼ *                   └─────────────────────┘
  ┌──────────────┐                        │ 1
  │ Maintenance  │                        │
  │   Record     │ 1                      │ 1
  │ (startedAt,  │◀───────────────────────┘
  │  completedAt)│ (complaint)
  └──────────────┘
```

| Entity | Purpose | Key Attributes |
|---|---|---|
| `User` | Citizens, road maintenance workers, and municipal admins | `id`, `name`, `email`, `phone`, `role` (`CITIZEN`, `WORKER`, `ADMIN`), `createdAt` |
| `Location` | Physical road complaint locations and municipal zones | `id`, `latitude`, `longitude`, `address`, `city`, `area` |
| `Complaint` | Citizen road issues (potholes, cracks, drainage) | `id`, `description`, `imageUrl`, `status`, `severity`, `reportedBy`, `location`, `assignedWorker`, `createdAt`, `updatedAt` |
| `MaintenanceRecord` | Audit and tracking of physical repair work done by workers | `id`, `complaint`, `worker`, `notes`, `startedAt`, `completedAt`, `status` (`STARTED`, `COMPLETED`) |

---

## Complaint Workflow States

| Status | Meaning |
|---|---|
| `PENDING` | Newly registered by a citizen, awaiting road authority review |
| `VERIFIED` | Road damage verified by site inspectors or authorities |
| `ASSIGNED` | Assigned to a specific municipal maintenance worker |
| `IN_PROGRESS` | Maintenance crew has commenced repair on site |
| `RESOLVED` | Road repair completed, sealed, and signed off |
| `REJECTED` | Deemed invalid, duplicate, or out-of-scope |

---

## RESTful API Endpoints

### 1. Complaints (`/api/complaints`)

| Method | Endpoint | Description | Request Body |
|---|---|---|---|
| `POST` | `/api/complaints` | Register complaint via structured JSON | `ComplaintRequest` (JSON) |
| `POST` | `/api/complaints` (multipart) | Register complaint with photo upload | Form data + file (`image`) |
| `GET` | `/api/complaints` | Retrieve all complaints (optional `?status=`) | – |
| `GET` | `/api/complaints/{id}` | Retrieve specific complaint by ID | – |
| `GET` | `/api/complaints/user/{userId}` | Retrieve complaints submitted by a citizen | – |
| `GET` | `/api/complaints/location/{locationId}` | Retrieve complaints for a specific location | – |
| `GET` | `/api/complaints/worker/{workerId}` | Retrieve complaints assigned to a worker | – |
| `PUT` | `/api/complaints/{id}/status` | Update complaint workflow status | `StatusUpdateRequest` |
| `PUT` | `/api/complaints/{id}/assign` | Assign complaint to a maintenance worker | `AssignWorkerRequest` |
| `DELETE` | `/api/complaints/{id}` | Delete a complaint record | – |

### 2. Users (`/api/users`)

| Method | Endpoint | Description | Request Body |
|---|---|---|---|
| `POST` | `/api/users` | Register a new user (`CITIZEN`, `WORKER`, `ADMIN`) | `UserRequest` |
| `GET` | `/api/users` | List all users (optional filter `?role=`) | – |
| `GET` | `/api/users/{id}` | Get user by ID | – |
| `PUT` | `/api/users/{id}` | Update user details | `UserRequest` |
| `DELETE` | `/api/users/{id}` | Delete user | – |

### 3. Locations (`/api/locations`)

| Method | Endpoint | Description | Request Body |
|---|---|---|---|
| `POST` | `/api/locations` | Register a new road location/coordinates | `LocationRequest` |
| `GET` | `/api/locations` | List locations (optional filter `?city=`) | – |
| `GET` | `/api/locations/{id}` | Get location by ID | – |

### 4. Maintenance Records (`/api/maintenance`)

| Method | Endpoint | Description | Request Body |
|---|---|---|---|
| `POST` | `/api/maintenance` | Start repair work (auto-moves complaint to `IN_PROGRESS`) | `MaintenanceRequest` |
| `PUT` | `/api/maintenance/{id}/complete` | Complete repair (auto-moves complaint to `RESOLVED`) | Query param `?notes=` |
| `GET` | `/api/maintenance` | List all maintenance repair records | – |
| `GET` | `/api/maintenance/{id}` | Get maintenance record by ID | – |
| `GET` | `/api/maintenance/complaint/{complaintId}` | Get repair record for a specific complaint | – |
| `GET` | `/api/maintenance/worker/{workerId}` | Get repair history of a worker | – |

---

## Structured JSON Communication Examples

### 1. Register a Complaint (JSON)
```bash
curl -X POST http://localhost:8080/api/complaints \
  -H "Content-Type: application/json" \
  -d '{
    "reporterId": 1,
    "locationId": 1,
    "description": "Deep asphalt pothole near bus terminal entrance",
    "imageUrl": "https://example.com/photos/pothole_01.jpg",
    "severity": "HIGH"
  }'
```

**Response (`201 Created`):**
```json
{
  "success": true,
  "message": "Complaint registered successfully",
  "data": {
    "id": 1,
    "description": "Deep asphalt pothole near bus terminal entrance",
    "imageUrl": "https://example.com/photos/pothole_01.jpg",
    "status": "PENDING",
    "severity": "HIGH",
    "reportedBy": {
      "id": 1,
      "name": "Rohit Thiruveedula",
      "email": "rohit@example.com",
      "phone": "9876543210",
      "role": "CITIZEN",
      "createdAt": "2026-09-27T01:00:00"
    },
    "location": {
      "id": 1,
      "latitude": 17.385,
      "longitude": 78.4867,
      "address": "MG Road, Near Metro Pillar 142",
      "city": "Hyderabad",
      "area": "Banjara Hills"
    },
    "assignedWorker": null,
    "createdAt": "2026-09-27T01:05:00",
    "updatedAt": null
  },
  "timestamp": "2026-09-27T01:05:00.123"
}
```

### 2. Assign Worker to Complaint
```bash
curl -X PUT http://localhost:8080/api/complaints/1/assign \
  -H "Content-Type: application/json" \
  -d '{"workerId": 2}'
```

**Response (`200 OK`):**
```json
{
  "success": true,
  "message": "Complaint assigned to worker successfully",
  "data": {
    "id": 1,
    "status": "ASSIGNED",
    "assignedWorker": {
      "id": 2,
      "name": "Suresh Kumar",
      "role": "WORKER"
    }
  },
  "timestamp": "2026-09-27T01:06:00.456"
}
```

### 3. Start Maintenance Repair
```bash
curl -X POST http://localhost:8080/api/maintenance \
  -H "Content-Type: application/json" \
  -d '{
    "complaintId": 1,
    "workerId": 2,
    "notes": "Crew dispatched with hot-mix asphalt and compacting roller"
  }'
```

**Response (`201 Created`):**
```json
{
  "success": true,
  "message": "Maintenance repair started successfully",
  "data": {
    "id": 1,
    "complaintId": 1,
    "worker": {
      "id": 2,
      "name": "Suresh Kumar"
    },
    "notes": "Crew dispatched with hot-mix asphalt and compacting roller",
    "startedAt": "2026-09-27T01:07:00",
    "completedAt": null,
    "status": "STARTED"
  },
  "timestamp": "2026-09-27T01:07:00.789"
}
```

### 4. Complete Maintenance Repair
```bash
curl -X PUT "http://localhost:8080/api/maintenance/1/complete?notes=Surface+leveled+and+cured+successfully"
```

**Response (`200 OK`):**
```json
{
  "success": true,
  "message": "Maintenance repair completed successfully",
  "data": {
    "id": 1,
    "complaintId": 1,
    "notes": "Surface leveled and cured successfully",
    "startedAt": "2026-09-27T01:07:00",
    "completedAt": "2026-09-27T01:25:00",
    "status": "COMPLETED"
  },
  "timestamp": "2026-09-27T01:25:00.100"
}
```

---

## Getting Started

### Prerequisites
- **Java 17** or higher
- **Maven 3.8+**
- **Docker & Docker Compose** (optional, for running PostgreSQL)

### 1. Start PostgreSQL with Docker Compose
```bash
docker compose up postgres -d
```
This spins up PostgreSQL 16 on `localhost:5432` with database `fixmyway`, username `postgres`, password `postgres`.

### 2. Run the Spring Boot Application
```bash
mvn spring-boot:run
```
The application starts on `http://localhost:8080`.

### 3. Run Automated Tests
```bash
mvn test
```
Executes the comprehensive automated test suite (using an in-memory H2 database) validating the entire complaint registration, status transitions, worker assignment, and repair lifecycle.

---

## Project Structure

```
fix-my-way/
├── pom.xml                                 # Maven dependencies & build configuration
├── Dockerfile                              # Multi-stage production container build
├── docker-compose.yml                      # PostgreSQL service definition
├── README.md                               # Project documentation & API specifications
├── .gitignore                              # Git exclusion rules
└── src/
    ├── main/
    │   ├── java/com/fixmyway/
    │   │   ├── FixMyWayApplication.java    # Spring Boot entry point
    │   │   ├── config/                     # Application configurations
    │   │   ├── controller/                 # REST Controllers (Complaint, User, Location, Maintenance)
    │   │   ├── dto/
    │   │   │   ├── request/                # Structured Request DTOs with Bean Validation
    │   │   │   └── response/               # Standardized ApiResponse & Response DTOs
    │   │   ├── entity/                     # JPA Entities (Complaint, User, Location, MaintenanceRecord)
    │   │   ├── exception/                  # GlobalExceptionHandler & Custom Exceptions
    │   │   ├── repository/                 # Spring Data JPA Repositories
    │   │   └── service/                    # Business logic and transaction services
    │   └── resources/
    │       └── application.properties      # PostgreSQL, server, and upload settings
    └── test/
        ├── java/com/fixmyway/              # Integration and end-to-end MockMvc tests
        └── resources/
            └── application.properties      # Test profile settings (in-memory H2 DB)
```

---

## Author

**Thiruveedula Rohit**
- GitHub: [@Rohit7270](https://github.com/Rohit7270)
- Email: [rohitthiruveedula@gmail.com](mailto:rohitthiruveedula@gmail.com)
