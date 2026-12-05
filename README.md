# PeopleDesk HRMS — Upgraded Microservices Architecture with Complete Payroll Management

## 1. Project Overview
This project upgrades the existing Spring Boot HRMS (`hrmsdatabase`, `hrmsapigateway`, and `hrmseurekaserver`) into a cohesive, production-structured microservices ecosystem featuring a dedicated **Payroll Management Service** (`payroll-service`), service discovery via **Netflix Eureka**, centralized routing via **Spring Cloud API Gateway**, **Role-Based Access Control (RBAC)**, **OpenAPI / Swagger documentation**, **PDF Payslip generation**, and an upgraded **PeopleDesk React UI**.

All existing `/v1/user/**` endpoints and React screens are preserved while introducing clean RESTful `/api/**` APIs.

---

## 2. Microservices Architecture

```
                     +----------------------------------+
                     |   React / Vite UI (Port 5173)    |
                     |   or Postman Client              |
                     +----------------+-----------------+
                                      |
                                      v
                     +----------------------------------+
                     |   API Gateway (Port 8080)        |
                     |   api-gateway                    |
                     +----+-----------------------+-----+
                          |                       |
          /api/employees/**                       | /api/payroll/**
          /api/attendance/**                      |
          /v1/user/**                             v
               |               +----------------------------------+
               |               |   Payroll Service (Port 8082)    |
               |               |   payroll-service                |
               |               |   DB: hrms_payroll_db            |
               |               +----------------+-----------------+
               |                                |
               v                                | LoadBalanced RestClient
+----------------------------------+            | (http://EMPLOYEE-ATTENDANCE-SERVICE)
| Employee & Attendance Service    |<-----------+
| (Port 8081)                      |
| employee-attendance-service      |
| DB: abeshclhrms                  |
+----------------+-----------------+
                 |
                 +------> +----------------------------------+
                          | Eureka Discovery Server (:8761)  |
                          | eureka-server                    |
                          +----------------------------------+
```

### Service Registry & Ports
| Service | Eureka Application ID | Port | MySQL Database |
| :--- | :--- | :--- | :--- |
| **Eureka Discovery Server** | `EUREKA-SERVER` | `8761` | None |
| **API Gateway** | `API-GATEWAY` | `8080` | None |
| **Employee & Attendance Service** | `EMPLOYEE-ATTENDANCE-SERVICE` | `8081` | `abeshclhrms` |
| **Payroll Service** | `PAYROLL-SERVICE` | `8082` | `hrms_payroll_db` |
| **PeopleDesk Frontend (Vite)** | — | `5173` | — |

---

## 3. Technology Stack
- **Java**: 27
- **Spring Boot**: 4.2.0
- **Spring Cloud**: 2026.0.0 (Netflix Eureka Server/Client, Gateway Server WebMVC, Cloud LoadBalancer)
- **Persistence**: Spring Data JPA / Hibernate (`ddl-auto=update` for local dev), MySQL 8+ (`mysql-connector-j`)
- **Security**: Spring Security 7 (Stateless HTTP Basic RBAC: `ADMIN`, `HR`, `EMPLOYEE` with employee-level data isolation)
- **PDF Generation**: OpenPDF `2.0.3`
- **API Docs**: SpringDoc OpenAPI / Swagger UI `2.8.6`
- **Build & Test**: Maven Wrapper (`mvnw` / `mvnw.cmd`), JUnit 5, Mockito, Spring MockMvc, H2 in-memory test DB

---

## 4. Folder Structure

```text
HRMS/
|-- eureka-server/                 # Netflix Eureka Service Registry (:8761)
|-- api-gateway/                   # Spring Cloud Gateway WebMVC (:8080)
|-- employee-attendance-service/   # Upgraded Employee & Attendance Service (:8081)
|-- payroll-service/               # New Payroll, Payslip & Reporting Service (:8082)
|-- frontend/                      # Upgraded PeopleDesk React/Vite UI (:5173)
|-- database/
|   |-- employee-attendance-db.sql # Schema & seed data for abeshclhrms
|   |-- payroll-db.sql             # Schema & indexes for hrms_payroll_db
|-- postman/
|   |-- HRMS-Collection.json       # Ready-to-import Postman v2.1 Collection
|-- .env.example                   # Environment variable template
|-- README.md
```

---

## 5. Database Configuration & Production Migration Notes
1. **Database Isolation**: `employee-attendance-service` owns `abeshclhrms`; `payroll-service` owns `hrms_payroll_db`. Cross-service data flows exclusively through Eureka-discovered REST APIs.
2. **Environment Variables**: No passwords are hardcoded in `application.properties`. Configure `DB_USERNAME`, `DB_PASSWORD`, `PAYROLL_DB_USERNAME`, and `PAYROLL_DB_PASSWORD`.
3. **Production Migration Recommendation**: While `spring.jpa.hibernate.ddl-auto=update` is enabled for rapid local development, switch to `spring.jpa.hibernate.ddl-auto=validate` in staging/production and manage schema changes via **Flyway** (`db/migration/V1__init.sql`) or **Liquibase** using the SQL files in `database/`.

---

## 6. How to Start MySQL (Windows PowerShell)

```powershell
# Start MySQL 8 Windows Service (run PowerShell as Administrator if needed)
Start-Service MySQL80

# Initialize databases and seed employees
mysql -u root -p < .\database\employee-attendance-db.sql
mysql -u root -p < .\database\payroll-db.sql
```

Set database credentials in each PowerShell terminal before starting the services:
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="YourMySQLPassword"
$env:PAYROLL_DB_USERNAME="root"
$env:PAYROLL_DB_PASSWORD="YourMySQLPassword"
```

---

## 7. Startup Order & Commands (Windows PowerShell)

Start the microservices in the exact order below (each in its own PowerShell window):

### Step 1: Start Eureka Discovery Server (Port 8761)
```powershell
cd .\eureka-server
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```
Verify dashboard at: `http://localhost:8761`

### Step 2: Start Employee & Attendance Service (Port 8081)
```powershell
cd .\employee-attendance-service
$env:DB_USERNAME="root"
$env:DB_PASSWORD="YourMySQLPassword"
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```
Swagger UI: `http://localhost:8081/swagger-ui.html`

### Step 3: Start Payroll Service (Port 8082)
```powershell
cd .\payroll-service
$env:PAYROLL_DB_USERNAME="root"
$env:PAYROLL_DB_PASSWORD="YourMySQLPassword"
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```
Swagger UI: `http://localhost:8082/swagger-ui.html`

### Step 4: Start API Gateway (Port 8080)
```powershell
cd .pi-gateway
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```
Verify Gateway routes & discovered services: `http://localhost:8080/gateway/health`

### Step 5 (Optional): Start PeopleDesk React UI (Port 5173)
```powershell
cd .rontend
npm install
npm run dev
```
Open `http://localhost:5173`.

---

## 8. RBAC Default Credentials
| Role | Username | Password | Permissions |
| :--- | :--- | :--- | :--- |
| **ADMIN** | `admin` | `admin123` | Full access across all services, delete employees, mark payroll PAID |
| **HR** | `hr` | `hr123` | Register/update employees, manage salary structures, generate & approve payroll, view reports |
| **EMPLOYEE** | `emp<id>` (e.g. `emp101`) | `emp123` | View own profile, own attendance, own payroll history, and download own PDF payslips only |

---

## 9. How to Test APIs via Postman
1. Open Postman and import `postman/HRMS-Collection.json`.
2. Ensure `baseUrl` is set to `http://localhost:8080`.
3. Run the requests in sequence:
   - **1. Register Employee** (`POST /api/employees`)
   - **2. Mark Attendance** (`POST /api/attendance/mark`)
   - **3. Create Salary Structure** (`POST /api/payroll/salary-structures`)
   - **4. Generate Monthly Payroll** (`POST /api/payroll/generate`)
   - **5. Approve Payroll** (`PUT /api/payroll/1/approve`)
   - **6. Mark Payroll as Paid** (`PUT /api/payroll/1/pay`)
   - **7. Get Employee Payroll History** (`GET /api/payroll/employee/101`)
   - **8. Download Payslip PDF** (`GET /api/payroll/1/payslip` -> click **Send and Download**)
   - **9. Get Monthly Payroll Report** (`GET /api/payroll/reports/monthly?month=2026-11`)

---

## 10. How Payroll Calculation & Leave Rules Work
1. `payroll-service` fetches employee details and monthly attendance summary from `EMPLOYEE-ATTENDANCE-SERVICE`.
2. Each employee has a configurable `paidLeaveQuotaPerMonth` (default: `2` days/month).
3. Absences up to the monthly paid leave quota are covered as **Paid Leave** without salary deduction; any remaining absences become **Loss of Pay (LOP) / Unpaid Leave**.
4. `payableDays = presentDays + effectivePaidLeaveDays`.
5. Basic salary and configured allowances are prorated proportionally using `BigDecimal` (`RoundingMode.HALF_UP`), deductions (`PF`, `Professional Tax`, `Other Deductions`) are subtracted from `Gross Salary`, and duplicate payroll runs for the same `(employee_id, payroll_month)` are blocked at both service and MySQL unique constraint levels.

---

## 11. Common Errors & Solutions
- **503 Service Unavailable when generating payroll**: Ensure `employee-attendance-service` is running on port `8081` and shows as `UP` in Eureka (`http://localhost:8761`). Wait 5–10 seconds after startup for Eureka registry sync.
- **409 Conflict on Payroll Generation**: A non-cancelled payroll already exists for that employee and month. Cancel the draft/generated payroll or query `GET /api/payroll/employee/{id}`.
- **403 Forbidden on Employee Endpoints**: An `EMPLOYEE` user (`emp102`) attempted to view another employee's (`101`) salary or attendance. Authenticate as `hr` / `admin` or matching `emp101`.
- **MySQL Access Denied**: Verify `$env:DB_PASSWORD` and `$env:PAYROLL_DB_PASSWORD` match your local MySQL root password.
#   H R M S - M I C R O S E R V I C E  
 