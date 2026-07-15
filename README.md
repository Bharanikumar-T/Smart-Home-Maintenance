# 🏠 Smart Home Maintenance System

A modern, full-stack, responsive web application designed to manage household appliance health, automate service schedule tracking, coordinate technician service bookings, and record detailed maintenance logs.

Built with a robust, enterprise-ready **Spring Boot** backend in Java 21 and a premium **glassmorphism-themed Single Page Application (SPA)** frontend using vanilla HTML5, CSS3, and modern JavaScript.

---

## 📋 Table of Contents

1. [✨ Features Overview](#-features-overview)
2. [🛠 Detailed Technical Stack](#-detailed-technical-stack)
3. [🏗 System Architecture & Flow](#-system-architecture--flow)
4. [🗄 Database Design & Schema](#-database-design--schema)
5. [🛡 Authentication & Security Architecture](#-authentication--security-architecture)
6. [🔄 State Machine & Core Business Lifecycles](#-state-machine--core-business-lifecycles)
7. [⚙ Setup & Prerequisites](#-setup--prerequisites)
8. [🚀 Step-by-Step Execution Guide](#-step-by-step-execution-guide)
9. [👤 Pre-seeded Test Accounts](#-pre-seeded-test-accounts)
10. [🔌 API Endpoints Reference](#-api-endpoints-reference)

---

## ✨ Features Overview

### 🏡 Homeowner Portal
*   **Intelligent Dashboard:** View real-time KPIs showing active bookings, registered appliances, upcoming services, and resolved jobs.
*   **Appliance Management:** Add, edit, and track registered household appliances, including details like purchase date, warranty status, and service history.
*   **Smart Reminders:** Automated alerting system that scans appliances and generates warnings for warranty expiries, overdue routine service periods, or component replacements (e.g., water filter cartridge change).
*   **Interactive Booking System:** Schedule repairs and maintenance directly with localized technician specialization matching.
*   **Activity Logs & Feed:** Chronological system feed recording state changes, bookings, and completions.

### 🔧 Technician Portal
*   **Consolidated Workspace:** Extended dashboard metrics capturing total completed jobs, lifetime earnings, monthly earnings, active tasks, and available pool listings.
*   **Work Order Pool (Claiming System):** Real-time task board displaying open homeowner requests matching the technician's type, enabling instant claiming ("Accept Task").
*   **Work Progress Pipeline:** Transition work orders from "Accepted" to "In Progress" (which updates the appliance's state to "Under Maintenance") and finally to "Completed".
*   **Service Completion Reports:** Submit detailed remarks, specify parts replaced, and log repair costs which automatically create maintenance logs and update appliance statuses back to "Active".
*   **Visual Performance Tracking:** Interactive progress bars tracking completion rate and workload constraints.

### 👑 Admin Console (Backend APIs)
*   **User Management:** Audit and retrieve full list of system operators and service technicians.
*   **Manual Scheduler & Allocation:** Manually override, schedule, or assign technicians to tasks.
*   **Platform-Wide Analytics:** Aggregated operational metrics showing platform usage, active complaints, and revenue flow.

---

## 🛠 Detailed Technical Stack

### Backend Services
*   **Java 21 (LTS):** Leveraging modern runtime optimization, virtual threads capability, and enhanced language features.
*   **Spring Boot 3.2.5:** Core framework for dependency injection, component scanning, auto-configuration, and REST controller mapping.
*   **Spring Data JPA / Hibernate:** Object-Relational Mapping (ORM) layer. Performs automated schema generation, transaction boundaries management, and parameterized native/JPQL query execution to prevent SQL injection.
*   **Tomcat 10 (Embedded):** High-performance servlet container serving REST endpoints at `http://localhost:8080`.
*   **Jackson JSON Mapper:** Automated serialization and deserialization of incoming HTTP payloads and outgoing domain models.

### Frontend Client
*   **Vanilla HTML5 & CSS3:** Utilizes modern variables, flexbox, and grid layouts. Implements a premium **Glassmorphism Dark Theme** featuring blurred backdrops (`backdrop-filter`), linear gradients, card hover transformations, and micro-animations.
*   **Modern Vanilla JavaScript (ES6+):** Pure browser scripting with async/await fetch APIs, local storage, status-pill rendering, toast messaging, and state-controlled DOM tab routing. No heavy frameworks (React/Angular) are required, ensuring zero build latency.
*   **FontAwesome Icons & Google Web Fonts:** Integrated visually via CDN and standard web APIs (Outfit typeface).

### Database Engine
*   **MySQL Server 8.x:** Enterprise relational database storing transactional datasets. Maintains referential integrity through foreign keys and supports performant database index scanning.

---

## 🏗 System Architecture & Flow

```
                                  ┌───────────────────────────┐
                                  │      Client Browser       │
                                  │   (Vibe CSS / Fetch JS)   │
                                  └──────────────┬────────────┘
                                                 │
                                                 │ HTTPS (JSON Payload / Custom JWT Auth)
                                                 │
                                  ┌──────────────▼────────────┐
                                  │    Spring Boot Server     │
                                  │      (Port: 8080)         │

                                  
                                  └──────────────┬────────────┘
                                                 │
                   ┌─────────────────────────────┼─────────────────────────────┐
                   │                             │                             │
     ┌─────────────▼─────────────┐ ┌─────────────▼─────────────┐ ┌─────────────▼─────────────┐
     │     TokenInterceptor      │ │      CORS WebConfig       │ │      REST Controllers     │
     │  (Intercepts /api/**)     │ │   (Origin Pattern mapping)│ │ (Auth, Homeowner, Tech)   │
     └─────────────┬─────────────┘ └───────────────────────────┘ └─────────────┬─────────────┘
                   │                                                           │
                   │ Parses role:user:id                                       │ JPA Repositories
                   │                                                           │ (Hibernate ORM)
                   └─────────────────────────────┬─────────────────────────────┘
                                                 │
                                  ┌──────────────▼────────────┐
                                  │         MySQL DB          │
                                  │      (Port: 3306)         │
                                  └───────────────────────────┘
```

1.  **Static Serving:** The browser requests the frontend client from the Node.js dev server running on Port `3000`.
2.  **API Requests:** The frontend JavaScript client communicates asynchronously with the Spring Boot API on Port `8080` via standard HTTP request APIs (`fetch`).
3.  **CORS Filtering:** Incoming calls are processed by Spring's `WebConfig` to permit cross-origin headers, custom cookies, and credential attributes.
4.  **Authorization Interception:** The request is captured by the `TokenInterceptor`. It validates the `Authorization: Bearer <token>` header, extracts structural metadata, and binds claims to request scope variables.
5.  **Controller Layer:** The route targets controller logic matching the path parameters (e.g. `/api/technician/bookings`).
6.  **Persistence Layer:** JPA repositories perform SQL queries to retrieve or update tables in MySQL.

---

## 🗄 Database Design & Schema

The application automatically creates and updates the database schema matching the entity definitions inside the `com.smarthome.maintenance.model` package.

```
                          ┌──────────────────────────┐
                          │          users           │
                          ├──────────────────────────┤
                          │ id (PK)         BIGINT   │
                          │ username        VARCHAR  │
                          │ password        VARCHAR  │
                          │ email           VARCHAR  │
                          │ role            VARCHAR  │ (HOMEOWNER, TECHNICIAN, ADMIN)
                          └──────────┬───┬───────────┘
                                     │   │
           ┌─────────────────────────┘   └─────────────────────────┐
           │ (homeowner_id)                                        │ (homeowner_id)
           │                                                       │
  ┌────────▼─────────────────┐                            ┌────────▼─────────────────┐
  │        appliances        │                            │         bookings         │
  ├──────────────────────────┤                            ├──────────────────────────┤
  │ id (PK)         BIGINT   │                            │ id (PK)         BIGINT   │
  │ name            VARCHAR  │                            │ appliance_id (FK) BIGINT  │
  │ type            VARCHAR  │                            │ homeowner_id (FK) BIGINT  │
  │ brand           VARCHAR  │                            │ technician_id (FK)BIGINT ──┐
  │ serial_number   VARCHAR  │                            │ description     VARCHAR  │ │
  │ purchase_date   DATE     │                            │ technician_type VARCHAR  │ │ (technician_id)
  │ warranty_expiry DATE     │                            │ preferred_date  VARCHAR  │ │
  │ last_service    DATE     │                            │ status          VARCHAR  │ │
  │ status          VARCHAR  │                            │ booking_date    DATE     │ │
  │ homeowner_id(FK)BIGINT   │                            │ location        VARCHAR  │ │
  └──────────────────────────┘                            └──────────────────────────┘ │
                                                                                       │
                                                                                       │
  ┌──────────────────────────┐                            ┌──────────────────────────┐ │
  │    recent_activities     │                            │   maintenance_history    │◀┘
  ├──────────────────────────┤                            ├──────────────────────────┤
  │ id (PK)         BIGINT   │                            │ id (PK)         BIGINT   │
  │ user_id (FK)    BIGINT   │                            │ appliance_id (FK) BIGINT  │
  │ activity_text   VARCHAR  │                            │ appliance_name  VARCHAR  │
  │ timestamp       DATETIME │                            │ service_date    DATE     │
  └──────────────────────────┘                            │ technician_name VARCHAR  │
                                                          │ repair_cost     DOUBLE   │
                                                          │ service_remarks VARCHAR  │
                                                          │ homeowner_id(FK)BIGINT   │
                                                          └──────────────────────────┘
```

---

## 🛡 Authentication & Security Architecture

The platform uses a custom, lightweight token implementation that replicates structural JSON Web Tokens (JWT) for simplicity:

### Token Signature Structure
When logging in, the `AuthController` generates a token formatted as:
`ROLE:username:userId` (e.g., `HOMEOWNER:homeowner:1` or `TECHNICIAN:tech1:2`).

### Middleware Interceptor (`TokenInterceptor.java`)
Every request targeting protected APIs (prefixed with `/api/`) is validated before reaching controllers:
1.  Allows CORS preflight (`OPTIONS`) requests to proceed without authentication.
2.  Allows endpoints mapped to `/api/auth/` (Login and Registration) to bypass security checks.
3.  Checks for the presence of the `Authorization: Bearer <token>` header.
4.  Splits the token by the `:` delimiter to extract the user's role, username, and ID.
5.  Validates the role:
    *   Requests targeting `/api/homeowner/**` require `HOMEOWNER` role.
    *   Requests targeting `/api/technician/**` require `TECHNICIAN` role.
    *   Requests targeting `/api/admin/**` require `ADMIN` role.
6.  Binds variables (`userId`, `username`, `role`) as HTTP servlet request attributes so controllers can safely access caller identity.

---

## 🔄 State Machine & Core Business Lifecycles

```
+------------------+     Technician claims task      +------------------+
|     Pending      | ------------------------------> |     Accepted     |
+------------------+                                 +------------------+
         ^                                                     |
         | Homeowner creates requests                          | Start Work
         |                                                     v
+------------------+     Service Report submitted    +------------------+
|    Completed     | <------------------------------ |   In Progress    |
+------------------+                                 +------------------+
         |
         | Active Booking deleted;
         v
    Logged in History
```

### 1. Booking State Transitions
*   **Pending:** A homeowner registers a new service request. The booking becomes visible in the available work order pool for technicians matching that specialization.
*   **Accepted:** A technician claims the job. The booking status updates to `ACCEPTED`, and it moves to the technician's active work list.
*   **In Progress:** The technician starts on-site work. The system updates the booking status to `IN_PROGRESS` and sets the target appliance's status to `UNDER_MAINTENANCE` (changing the dashboard color indicators).
*   **Completed:** The technician fills out the repair cost and notes.
    1.  The booking status updates to `COMPLETED`.
    2.  The target appliance's state returns to `ACTIVE`.
    3.  The appliance's `lastServiceDate` updates to the current date.
    4.  A new database record is inserted into `maintenance_history`.
    5.  Both homeowner and technician activity feeds record the completion.
    6.  The active booking is removed from the active tracking lists.

---

## ⚙ Setup & Prerequisites

Make sure the following platforms are installed on your workstation:
*   **Java Runtime:** JDK 21 or higher. Check by running `java -version`.
*   **Database:** MySQL Server instance running.
*   **Web Server Engine:** Node.js version 18 or higher.

---

## 🚀 Step-by-Step Execution Guide

### 1. Database Creation
Start your MySQL client (CLI, Workbench, or DBeaver) and run the following command to create the schema container:
```sql
CREATE DATABASE IF NOT EXISTS smarthome_maintenance;
```

### 2. Configure Backend Credentials
Open `backend/src/main/resources/application.properties` and verify that the connection credentials match your local MySQL configuration:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/smarthome_maintenance?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username=YOUR_MYSQL_USERNAME
spring.datasource.password=YOUR_MYSQL_PASSWORD
```

### 3. Run the Spring Boot Backend
Open a terminal in the root project directory and navigate to the backend directory:
```bash
cd backend
```

Now execute the Spring Boot run task:
*   **Windows Environment:**
    ```bash
    mvnw.cmd spring-boot:run
    ```
*   **Mac/Linux Environment:**
    ```bash
    chmod +x mvnw
    ./mvnw spring-boot:run
    ```

*The API server will launch at `http://localhost:8080`. On start, the data seeder will auto-create database tables and seed test accounts and demo data.*

### 4. Start the Frontend Dev Server
Open a second terminal window in the root directory, navigate to the frontend directory, and run the static file server:
```bash
cd frontend
node server.js
```

*The frontend application will be hosted at `http://localhost:3000`.*

### 5. Access the Platform
Open your browser and navigate to **[http://localhost:3000](http://localhost:3000)**.

---

## 👤 Pre-seeded Test Accounts

Use these credentials to test the homeowner and technician portals:

| Account Role | Username | Password | Purpose |
|---|---|---|---|
| **Homeowner** | `homeowner` | `home123` | Testing appliance addition, alerts, and service requests. |
| **Technician** | `tech1` | `tech123` | Testing available pool audits, claiming, and work updates. |
| **Technician** | `tech2` | `tech123` | Secondary test technician account. |
| **Administrator** | `admin` | `admin123` | Testing system-wide override endpoints and analytics. |

---

## 🔌 API Endpoints Reference

### Authentication (`/api/auth`)
*   `POST /api/auth/register` - Create a new user account.
*   `POST /api/auth/login` - Authenticate credentials and receive custom Bearer token.

### Homeowner Endpoints (`/api/homeowner`)
*   `GET /api/homeowner/dashboard-stats` - Retrieve stats (active, completed, overdue alerts).
*   `GET /api/homeowner/appliances` - Retrieve all registered appliances.
*   `POST /api/homeowner/appliances` - Add a new household appliance.
*   `GET /api/homeowner/bookings` - List all active service requests.
*   `POST /api/homeowner/bookings` - Create a new technician repair request.
*   `PUT /api/homeowner/bookings/{id}/complete` - Mark a job completed on the homeowner side.
*   `GET /api/homeowner/reminders` - Run system engine scans to find appliance warranty expiries or routine service needs.
*   `GET /api/homeowner/history` - View the homeowner's service history log.

### Technician Endpoints (`/api/technician`)
*   `GET /api/technician/dashboard-stats` - Fetch aggregated earnings, completion rates, and workload stats.
*   `GET /api/technician/bookings` - List all claimed active tasks.
*   `GET /api/technician/bookings/available` - List available, unassigned bookings matching specialized roles.
*   `PUT /api/technician/bookings/{id}/accept` - Claim/assign an available task.
*   `PUT /api/technician/bookings/{id}/status` - Set work state to `IN_PROGRESS` or `COMPLETED` (submits cost & remarks).
*   `GET /api/technician/history` - View history of resolved tasks with earnings metrics.

### Profile Endpoints (`/api/profile`)
*   `GET /api/profile` - Read the current user's profile details.
*   `PUT /api/profile` - Update the user's details (username, email, password).
*   `GET /api/profile/activities` - View the user's chronological activity log.

### Admin Endpoints (`/api/admin`)
*   `GET /api/admin/users` - View all users.
*   `GET /api/admin/technicians` - View all service technicians.
*   `POST /api/admin/technicians` - Create a new technician account.
*   `GET /api/admin/bookings` - List all bookings in the system.
*   `PUT /api/admin/bookings/{id}/assign` - Manually assign a technician to a booking.
*   `GET /api/admin/stats` - Fetch platform-wide analytics.
