# PeopleDesk HRMS

PeopleDesk HRMS is a local-development human-resources system built from Spring Boot microservices and a React/Vite web application. It provides employee records, attendance, salary structures, monthly payroll generation, approval and payment tracking, payroll reports, and PDF payslips.

> **Development setup:** The included credentials, sample employees, HTTP Basic authentication, and `ddl-auto=update` settings are for local development. Before exposing this application beyond a trusted local environment, replace the credentials, secure service-to-service traffic, review the legacy endpoints, and use managed database migrations and production security settings.

## Contents

- [Architecture](#architecture)
- [Requirements](#requirements)
- [Quick start](#quick-start)
- [Configuration](#configuration)
- [Run the services](#run-the-services)
- [Authentication and roles](#authentication-and-roles)
- [API reference](#api-reference)
- [Payroll rules and workflow](#payroll-rules-and-workflow)
- [Frontend](#frontend)
- [Tests and builds](#tests-and-builds)
- [Troubleshooting](#troubleshooting)
- [Project layout](#project-layout)

## Architecture

```text
React/Vite UI (:5173) ──┐
Postman / API clients ──┴──> API Gateway (:8080)
                                  │
                 ┌────────────────┴────────────────┐
                 v                                 v
 Employee & Attendance Service (:8081)    Payroll Service (:8082)
   MySQL: abeshclhrms                        MySQL: hrms_payroll_db
                 ^                                 │
                 └──── employee/attendance APIs ───┘

       Eureka Discovery Server (:8761)
       registers the gateway and both services
```

The payroll service gets employee details and monthly attendance summaries from the employee/attendance service through Eureka discovery and Spring Cloud LoadBalancer. The services own separate databases; payroll does not read the employee service's database directly.

| Component | Eureka service ID | Default port | Responsibility |
|---|---|---:|---|
| Eureka server | `EUREKA-SERVER` | 8761 | Service registry |
| API Gateway | `API-GATEWAY` | 8080 | Routes client requests to services |
| Employee & Attendance | `EMPLOYEE-ATTENDANCE-SERVICE` | 8081 | Employee directory and attendance |
| Payroll | `PAYROLL-SERVICE` | 8082 | Salary structures, payroll, reports, payslips |
| Web UI | — | 5173 | React application served by Vite |

## Requirements

- Java 27 (as configured by the Maven projects)
- MySQL 8 or compatible server
- Node.js and npm for the optional web UI
- PowerShell on Windows, or a shell that can run the Maven wrapper scripts

Each Java service is a separate Maven project and includes a Maven Wrapper (`mvnw` / `mvnw.cmd`).

## Quick start

1. Start MySQL and create the schema and sample employee data. From the repository root, either run both SQL files in MySQL Workbench:

   ```text
   database/employee-attendance-db.sql
   database/payroll-db.sql
   ```

   Or use the MySQL command-line client from PowerShell:

   ```powershell
   cmd /c "mysql -u root -p < .\database\employee-attendance-db.sql"
   cmd /c "mysql -u root -p < .\database\payroll-db.sql"
   ```

2. Copy `.env.example` to `.env` if you do not already have a local `.env`, then edit it:

   ```powershell
   Copy-Item .env.example .env
   notepad .env
   ```

   Set valid MySQL passwords and non-empty HRMS user passwords. Keep `.env` local; it is ignored by Git. The supplied SQL script seeds employees `101`, `102`, and `103`.

3. Start the services in the order shown in [Run the services](#run-the-services), then start the frontend if desired.

4. Check the registry at <http://localhost:8761>, the Gateway status at <http://localhost:8080/gateway/health>, and the UI at <http://localhost:5173>.

The two database-backed services import `.env` as Spring properties from the repository root (or its parent relative to their working directory). Eureka and the Gateway do not import the root `.env` file; their default ports work without it. To change their ports, set the corresponding environment variable in the terminal before starting that service.

## Configuration

The root `.env.example` documents the supported local configuration. Empty values are placeholders, not usable passwords: fill them in `.env` before starting the database-backed services.

| Variable | Used by | Default / purpose |
|---|---|---|
| `EUREKA_PORT`, `EUREKA_HOST` | Eureka (environment variables) | Registry port `8761` and advertised host |
| `EUREKA_SERVER_URL` | Gateway and database-backed services | Registry URL, normally `http://localhost:8761/eureka/` |
| `GATEWAY_PORT` | Gateway (environment variable) | Gateway port `8080` |
| `EMPLOYEE_SERVICE_PORT` | Employee service | Port `8081` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Employee service | JDBC URL, user, and password for `abeshclhrms` |
| `WORKING_DAYS_PER_WEEK` | Employee service | Working calendar setting, default `5` |
| `PAYROLL_SERVICE_PORT` | Payroll service | Port `8082` |
| `PAYROLL_DB_URL`, `PAYROLL_DB_USERNAME`, `PAYROLL_DB_PASSWORD` | Payroll service | JDBC URL, user, and password for `hrms_payroll_db` |
| `EMPLOYEE_ATTENDANCE_SERVICE_URL` | Payroll service | Eureka service URL, normally `http://EMPLOYEE-ATTENDANCE-SERVICE` |
| `PAYROLL_REQUIRE_ATTENDANCE` | Payroll service | Whether missing attendance records block generation; default `false` |
| `PAYROLL_AUTO_PAID_LEAVE` | Payroll service | Whether the configured paid-leave quota covers absences; default `true` |
| `PAYROLL_PRORATE_ALLOWANCES` | Payroll service | Whether allowances are prorated; default `true` |
| `PAYROLL_ALLOW_FUTURE_MONTHS` | Payroll service | Whether future payroll months are allowed; default `false` |
| `HRMS_ADMIN_USERNAME`, `HRMS_ADMIN_PASSWORD` | Both API services | Admin Basic-auth credentials |
| `HRMS_HR_USERNAME`, `HRMS_HR_PASSWORD` | Both API services | HR Basic-auth credentials |
| `HRMS_EMP_PASSWORD` | Both API services | Shared password for employee accounts such as `emp101` |
| `HRMS_COMPANY_NAME`, `HRMS_COMPANY_ADDRESS`, `HRMS_CURRENCY_PREFIX` | Payroll service | Payslip branding and currency |

Application defaults are used when a variable is not provided. An explicitly empty value in `.env` may override a default, so provide non-empty values for all database and Basic-auth passwords. Do not put production secrets in source-controlled files or frontend variables.

The frontend reads the optional Vite variable `VITE_API_BASE_URL`; by default it uses relative API paths and Vite proxies `/api` and `/v1` to `http://localhost:8080`.

## Run the services

Open a separate PowerShell terminal for each service. Run these commands from the repository root, adjusting the path if needed.

### 1. Eureka server

```powershell
Set-Location .\eureka-server
.\mvnw.cmd spring-boot:run
```

Open <http://localhost:8761>.

### 2. Employee & Attendance service

```powershell
Set-Location .\employee-attendance-service
.\mvnw.cmd spring-boot:run
```

This service imports the root `.env` file. Its API docs are available at <http://localhost:8081/swagger-ui.html>.

### 3. Payroll service

```powershell
Set-Location .\payroll-service
.\mvnw.cmd spring-boot:run
```

This service also imports the root `.env` file and calls the employee service via Eureka. Its API docs are available at <http://localhost:8082/swagger-ui.html>.

### 4. API Gateway

```powershell
Set-Location .\api-gateway
.\mvnw.cmd spring-boot:run
```

Check <http://localhost:8080/gateway/health> for the Gateway status, registered service IDs, and route list.

### 5. Optional web UI

```powershell
Set-Location .\frontend
npm ci
npm run dev
```

Open <http://localhost:5173>. To create a production frontend bundle, run `npm run build`.

For alternate ports or deployment-specific settings, set environment variables in the process environment before launching the relevant service. Do not assume the root `.env` is automatically loaded by Eureka, the Gateway, or Vite.

## Authentication and roles

The service APIs use stateless HTTP Basic authentication. Set the usernames and passwords in `.env` and use the same credentials in Postman. The Postman collection has sample `hr` / `admin` values; update its variables to match your local configuration.

| Account pattern | Role | Typical access |
|---|---|---|
| Configured admin username | `ADMIN` and `HR` | Employee administration, salary structures, payroll processing, and reports |
| Configured HR username | `HR` | Employee and attendance management, salary structures, payroll processing, and reports |
| `emp<employeeId>` (for example `emp101`) | `EMPLOYEE` | Self-service attendance and payroll history/payslips for the matching employee ID |

The employee account pattern is not tied to a separate user table: an `emp` username followed by digits is recognized by the services. Employee-level access checks restrict supported self-service requests to that ID. Do not treat this local authentication setup as a substitute for production identity management.

The legacy `/v1/user/**` routes are explicitly permitted without authentication for backward compatibility. Avoid exposing these routes in a production deployment until their access policy has been reviewed.

## API reference

Use the Gateway base URL `http://localhost:8080` for client requests. The Gateway forwards `/api/employees/**`, `/api/attendance/**`, and `/v1/user/**` to the employee service, and `/api/payroll/**` to the payroll service.

### Employees

| Method | Path | Purpose |
|---|---|---|
| `GET` | `/api/employees` | List employees (ADMIN/HR) |
| `GET` | `/api/employees/{id}` | Get an employee; employee users can access their own ID |
| `GET` | `/api/employees/status/{status}` | Filter by employment status (ADMIN/HR) |
| `GET` | `/api/employees/department/{department}` | Filter by department (ADMIN/HR) |
| `POST` | `/api/employees` | Create an employee (ADMIN/HR) |
| `PUT` | `/api/employees/{id}` | Update an employee (ADMIN/HR) |
| `DELETE` | `/api/employees/{id}` | Delete an employee (ADMIN) |

Example request:

```json
{
  "id": 104,
  "name": "Aarav Sharma",
  "dept": "Engineering",
  "designation": "Software Engineer",
  "email": "aarav@example.com",
  "joiningDate": "2026-01-15",
  "employmentStatus": "ACTIVE",
  "progStack": "Java, Spring Boot",
  "baseMonthlySalary": 70000.00
}
```

The employee service also preserves the older `/v1/user/**` API, including `/v1/user/`, `/v1/user/addemp`, `/v1/user/findbyid/{id}`, `/v1/user/all`, `/v1/user/deletebyid/{id}`, and `/v1/user/Attendence` routes.

### Attendance

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/api/attendance/mark` | Add a record with date, status, and optional times/comment |
| `POST` | `/api/attendance/check-in` | Record check-in |
| `POST` | `/api/attendance/check-out` | Record check-out and calculate worked hours |
| `GET` | `/api/attendance` | List all records (ADMIN/HR) |
| `GET` | `/api/attendance/employee/{id}` | Employee attendance history; employee users are limited to their own ID |
| `GET` | `/api/attendance/date/{yyyy-MM-dd}` | List records for a date (ADMIN/HR) |
| `GET` | `/api/attendance/employee/{id}/monthly?month=yyyy-MM` | Monthly records |
| `GET` | `/api/attendance/employee/{id}/summary?month=yyyy-MM` | Monthly summary used by payroll |

Supported attendance statuses are `PRESENT`, `HALF_DAY`, `PAID_LEAVE`, `UNPAID_LEAVE`, `ABSENT`, and `HOLIDAY`.

Example `POST /api/attendance/mark` body:

```json
{
  "employeeId": 101,
  "attendanceDate": "2026-11-03",
  "inTime": "2026-11-03T09:15:00",
  "outTime": "2026-11-03T18:15:00",
  "status": "PRESENT",
  "comment": "Regular working day"
}
```

### Salary structures

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/api/payroll/salary-structures` | Create a structure (ADMIN/HR) |
| `PUT` | `/api/payroll/salary-structures/employee/{id}` | Update a structure (ADMIN/HR) |
| `GET` | `/api/payroll/salary-structures/employee/{id}` | Get one structure (ADMIN/HR) |
| `GET` | `/api/payroll/salary-structures` | List structures (ADMIN/HR) |
| `DELETE` | `/api/payroll/salary-structures/employee/{id}` | Delete when payroll state permits (ADMIN/HR) |

Example `POST /api/payroll/salary-structures` body:

```json
{
  "employeeId": 101,
  "basicSalary": 60000.00,
  "hra": 24000.00,
  "da": 6000.00,
  "conveyanceAllowance": 2000.00,
  "medicalAllowance": 1500.00,
  "specialAllowance": 6500.00,
  "otherAllowances": 0.00,
  "pfDeduction": 7200.00,
  "professionalTax": 200.00,
  "otherDeductions": 0.00,
  "paidLeaveQuotaPerMonth": 2,
  "effectiveFrom": "2026-01-01"
}
```

### Payroll and reports

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/api/payroll/generate` | Generate an employee payroll for a `payrollMonth` (`yyyy-MM`) |
| `POST` | `/api/payroll/generate-bulk?month=yyyy-MM` | Generate payroll for eligible employees |
| `GET` | `/api/payroll` | List all payroll records (ADMIN/HR) |
| `GET` | `/api/payroll/{payrollId}` | Get a record; employee access is ownership-checked |
| `GET` | `/api/payroll/employee/{employeeId}` | Get employee payroll history with ownership checks |
| `GET` | `/api/payroll/month/{yyyy-MM}` | List records for a month (ADMIN/HR) |
| `GET` | `/api/payroll/pending` | List DRAFT, GENERATED, and APPROVED records (ADMIN/HR) |
| `PATCH` | `/api/payroll/{payrollId}/status` | Change status subject to workflow rules (ADMIN/HR) |
| `PUT` | `/api/payroll/{payrollId}/approve` | Approve a generated record (ADMIN/HR) |
| `PUT` | `/api/payroll/{payrollId}/pay?paymentReference=...` | Mark approved payroll as paid (ADMIN/HR) |
| `GET` | `/api/payroll/{payrollId}/payslip` | Download a PDF payslip |
| `GET` | `/api/payroll/employee/{employeeId}/month/{yyyy-MM}/payslip` | Download payslip by employee and month |
| `GET` | `/api/payroll/reports/monthly?month=yyyy-MM` | Monthly payroll report |
| `GET` | `/api/payroll/reports/expenditure?month=yyyy-MM` | Monthly expenditure report |
| `GET` | `/api/payroll/reports/department?month=yyyy-MM` | Department breakdown |
| `GET` | `/api/payroll/reports/employee/{employeeId}/history` | Employee salary history |
| `GET` | `/api/payroll/reports/pending` | Pending payment report |

Example `POST /api/payroll/generate` body:

```json
{
  "employeeId": 101,
  "payrollMonth": "2026-11",
  "draft": false,
  "remarks": "November payroll"
}
```

The machine-readable OpenAPI documents are at `/v3/api-docs` on each service. Through the Gateway, use `/employee-service/swagger-ui/index.html` and `/payroll-service/swagger-ui/index.html`.

### Legacy endpoints

`/v1/user/**` routes remain available through the Gateway for the original application. These routes have different request/response shapes from the `/api/**` REST endpoints and currently do not require authentication; prefer the documented `/api/**` routes for new integrations.

## Payroll rules and workflow

- Payroll month input uses `yyyy-MM`; future months are rejected unless `PAYROLL_ALLOW_FUTURE_MONTHS=true`.
- Employees must have an eligible employment status (`ACTIVE`, `PROBATION`, or `ON_LEAVE`) and a configured salary structure.
- Payroll generation requests the employee profile and attendance summary from the employee/attendance service. By default, missing attendance does not block generation; enable `PAYROLL_REQUIRE_ATTENDANCE` to require records.
- The default monthly paid-leave quota is 2 days. When automatic paid leave is enabled, absences within the quota are covered; remaining absences are treated as unpaid leave.
- Salary values use decimal arithmetic and are rounded to two decimal places. Allowances can be prorated using `PAYROLL_PRORATE_ALLOWANCES`.
- A non-cancelled payroll can only be generated once per employee and month. Cancelled records can be regenerated.
- Status transitions are `DRAFT -> GENERATED -> APPROVED -> PAID`. `DRAFT`, `GENERATED`, and `APPROVED` records may be cancelled; a `PAID` or `CANCELLED` record cannot be advanced.

## Frontend

The Vite development server listens on port `5173` and proxies `/api` and `/v1` calls to the Gateway on port `8080`. `VITE_API_BASE_URL` is optional and defaults to an empty string, which uses those relative paths. If the Gateway is hosted elsewhere, set that variable in the frontend's Vite environment before building or starting the UI.

## Tests and builds

Run the Java tests from each service directory:

```powershell
.\mvnw.cmd test
```

Package a service:

```powershell
.\mvnw.cmd clean package
```

Build the frontend bundle:

```powershell
Set-Location .\frontend
npm ci
npm run build
```

The Java projects include JUnit, Spring test support, and H2 test dependencies. The frontend build output is written to `frontend/dist/`.

## Troubleshooting

| Symptom | Checks |
|---|---|
| Service cannot connect to MySQL / access denied | Confirm MySQL is running, both schemas exist, and `.env` has the correct `DB_USERNAME`, `DB_PASSWORD`, `PAYROLL_DB_USERNAME`, and `PAYROLL_DB_PASSWORD`. |
| Service reports unresolved configuration or an empty password | Ensure `.env` contains plain `KEY=VALUE` lines and that password values are non-empty. Start the service from its module directory so its configured root/parent `.env` import can find the file. |
| Gateway returns `503` or cannot find a service | Start Eureka first, then both backend services; check `http://localhost:8761` and `/gateway/health`, and allow a short time for registration. |
| Payroll generation fails because employee or attendance service is unavailable | Confirm the employee service is registered and the payroll service's Eureka URL and service ID are correct. |
| Payroll generation returns `409` / duplicate payroll | A non-cancelled payroll already exists for that employee and month. Query that employee's history or cancel the existing record before regenerating. |
| Request returns `401 Unauthorized` | Use valid HTTP Basic credentials and make sure Postman variables match the non-empty usernames/passwords configured in `.env`. |
| Request returns `403 Forbidden` | Check the role permissions and, for employee accounts, ensure the requested employee ID matches the `emp<id>` username. |
| UI cannot reach the API | Start the Gateway on port `8080`; verify the Vite proxy in `frontend/vite.config.js` and check for browser/network errors. |

## Project layout

```text
HRMS/
├── api-gateway/                    # Spring Cloud Gateway
├── database/
│   ├── employee-attendance-db.sql  # Employee/attendance schema and sample employees
│   └── payroll-db.sql              # Payroll schema
├── employee-attendance-service/    # Employee and attendance REST APIs
├── eureka-server/                  # Service registry
├── frontend/                       # React/Vite UI
├── payroll-service/                # Payroll, reports, and PDF payslips
├── postman/
│   └── HRMS-Collection.json        # Example API requests
├── .env.example                    # Safe local configuration template
└── README.md
```
