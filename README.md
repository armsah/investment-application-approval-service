# Investment Application Approval Service

A Spring Boot / Angular modular monolith that manages investment applications, approval workflows, immutable decisions, and operational and business monitoring.

The application is intended for local evaluation and demonstration, not public production deployment.

## Technology Stack

| Component                   | Technology                                    |
| --------------------------- | --------------------------------------------- |
| Backend                     | Java 21, Spring Boot 3.5.8                    |
| Frontend                    | Angular, TypeScript                           |
| Database                    | PostgreSQL 17                                 |
| Persistence                 | Spring Data JPA, Hibernate                    |
| Database migrations         | Flyway                                        |
| Authentication              | Spring Security, session-based authentication |
| Authorization               | Role-based access control                     |
| Backend testing             | JUnit, Mockito, Spring Boot Test              |
| Test databases              | H2, PostgreSQL                                |
| Build tools                 | Maven Wrapper, npm                            |
| Application instrumentation | Micrometer                                    |
| Metrics exposure            | Spring Boot Actuator                          |
| Monitoring                  | Prometheus 3.5.0                              |
| Visualization               | Grafana 12.1.1                                |
| Containerization            | Docker, Docker Compose                        |
| Frontend web server         | Nginx                                         |
| Version control             | Git, GitHub                                   |

## Features

- Investment application submission and tracking.
- Requester and approver roles.
- Session-based authentication and authorization.
- CSRF protection.
- Category and cost center reference data.
- Amount-based approval thresholds.
- Multiple distinct approver support.
- Immediate rejection workflow.
- Immutable decision history.
- Transactional decision processing.
- Pessimistic database locking.
- Duplicate decision prevention.
- Application filtering and pagination.
- Request validation and structured error responses.
- Transactional finalization events.
- PostgreSQL database migrations.
- Angular user interface.
- Docker Compose deployment.
- Application health monitoring.
- JVM, CPU, HTTP and database connection pool monitoring.
- Custom investment approval business metrics.
- Automatically provisioned Grafana dashboard.
- Prometheus alerting rules.
- Persistent database and monitoring volumes.

## Quick Start (Windows PowerShell)

Install Docker Desktop with Linux containers and WSL 2 support.

From the repository root:

```powershell
docker compose up --build -d
docker compose ps
docker compose logs -f backend
```

Open the application:

http://localhost:4201

Wait for the backend health endpoint to return `UP`:

http://localhost:8085/actuator/health

All demo application accounts use `local-demo-password` unless the `DEMO_PASSWORD` environment variable is set.

### Demo Accounts

| Username   | Role      |
| ---------- | --------- |
| requester1 | REQUESTER |
| requester2 | REQUESTER |
| approver1  | APPROVER  |
| approver2  | APPROVER  |
| approver3  | APPROVER  |
| approver4  | APPROVER  |

### Example Approval Workflow

1. Log in as `requester1`.
2. Create an investment application with an amount of EUR 1,000.01.
3. Select a category and corresponding cost center.
4. Submit the application.
5. Log out.
6. Log in as `approver1` and approve the application.
7. Verify that the application remains PENDING.
8. Log out and log in as `approver2`.
9. Approve the application.
10. Verify that the application becomes APPROVED.
11. Inspect the decision history.

View backend finalization events:

```powershell
docker compose logs backend
```

### Stop the Application

```powershell
docker compose down
```

Database, Prometheus and Grafana named volumes are preserved.

Warning: the following command irreversibly deletes the project's named volumes and their stored data:

```powershell
docker compose down -v
```

## System Architecture

The application follows a modular monolith architecture with separate frontend, backend, database and monitoring components.

```text
                      User Browser
                           |
                           v
                    Angular / Nginx
                           |
                           v
                  Spring Boot Backend
                           |
            +--------------+--------------+
            |                             |
            v                             v
       PostgreSQL                 Actuator / Micrometer
                                          |
                                          v
                                      Prometheus
                                          |
                                          v
                                        Grafana
```

The backend contains the application domain model, REST controllers, application services, repositories, security configuration, transactional event listeners and business metric instrumentation.

Architecture diagrams:

- [Original application architecture](docs/architecture.png)
- [Investment approval workflow](docs/flow.png)
- [Database relationships](docs/erd.png)

The original diagrams describe the core application. The monitoring extension is represented in the architecture overview above and the observability section below.

## Local Deployment Ports

All published Docker Compose service ports are bound to the local loopback interface.

| Service         | Host port | Container port |
| --------------- | --------: | -------------: |
| PostgreSQL      |      5434 |           5432 |
| Spring Boot     |      8085 |           8080 |
| Angular / Nginx |      4201 |             80 |
| Prometheus      |      9091 |           9090 |
| Grafana         |      3001 |           3000 |

### Service Endpoints

| Service              | Local endpoint                              |
| -------------------- | ------------------------------------------- |
| Angular frontend     | http://localhost:4201                       |
| Spring Boot API base | http://localhost:8085                       |
| Backend health       | http://localhost:8085/actuator/health       |
| Prometheus metrics   | http://localhost:8085/actuator/prometheus   |
| PostgreSQL           | localhost:5434                              |
| Prometheus           | http://localhost:9091                       |
| Prometheus targets   | http://localhost:9091/targets               |
| Prometheus alerts    | http://localhost:9091/alerts                |
| Grafana              | http://localhost:3001                       |
| Grafana dashboard    | http://localhost:3001/d/investment-approval |

PostgreSQL uses its native database protocol and is not an HTTP website.

The Spring Boot root endpoint is not a public application page. Use the Angular frontend, documented API endpoints or Actuator health endpoint.

## Develop and Test Without Building Containers

### Prerequisites

- JDK 21.
- Maven Wrapper (included).
- Node.js 22, version 22.12 or newer within the 22 line.
- npm.
- Git.
- Docker Desktop.
- Windows PowerShell.

Stop the containerized backend and frontend before running local development servers on the same host ports.

```powershell
docker compose stop backend frontend
docker compose up -d db
```

### Start the Backend

From the repository root:

```powershell
cd backend

.\mvnw.cmd clean test

.\mvnw.cmd clean spring-boot:run
```

The backend runs on port 8085.

Verify application health:

```powershell
Invoke-RestMethod http://localhost:8085/actuator/health
```

### Start the Frontend

In another terminal, from the repository root:

```powershell
cd frontend

npm ci

npm run build

npm start
```

The Angular development server runs on port 4201 and proxies `/api` requests to the backend.

Open:

http://localhost:4201

### Run Backend Tests Against H2

From the repository root:

```powershell
cd backend

.\mvnw.cmd clean test
```

The test profile uses H2 by default and applies the same Flyway migrations.

### Run Backend Tests Against PostgreSQL

Use a separate disposable PostgreSQL test database.

Warning: the workflow integration tests delete application and decision records. Never point the test configuration at the live `investments` database.

From the repository root, create the test database once:

```powershell
docker compose up -d db

docker compose exec db createdb -U investment investment_test
```

If the database already exists, skip the creation command.

Run the tests:

```powershell
cd backend

$env:TEST_DB_URL = "jdbc:postgresql://localhost:5434/investment_test"
$env:TEST_DB_USER = "investment"
$env:TEST_DB_PASSWORD = "local-db-password"

try {
    .\mvnw.cmd clean test
}
finally {
    Remove-Item Env:TEST_DB_URL,Env:TEST_DB_USER,Env:TEST_DB_PASSWORD
}
```

Set matching credentials if the database password has been customized.

PostgreSQL integration testing is important because H2 is not a substitute for PostgreSQL locking semantics.

### Validate the Angular Production Build

From the repository root:

```powershell
cd frontend

npm ci

npx tsc --noEmit -p tsconfig.json

npm run build
```

## Business Rules

### Approval Thresholds

Every started 1,000 currency units requires one distinct approver.

| Investment amount | Required approvals |
| ----------------: | -----------------: |
|              0.01 |                  1 |
|            500.00 |                  1 |
|          1,000.00 |                  1 |
|          1,000.01 |                  2 |
|          2,000.00 |                  2 |
|          2,000.01 |                  3 |
|          3,000.01 |                  4 |
|          4,000.01 |                  5 |

The approval threshold is calculated when an application is created and persisted with the application.

Supported currencies:

- EUR
- USD
- GBP

Amounts are compared as entered. Foreign exchange conversion is not implemented.

### Application Status

| Status   | Description                                            |
| -------- | ------------------------------------------------------ |
| PENDING  | Application is awaiting sufficient approvals           |
| APPROVED | Required number of distinct approvals has been reached |
| REJECTED | An authorized approver has rejected the application    |

### Decision Rules

- Only authorized approvers can submit decisions.
- An approver cannot decide their own application.
- Each approver can submit only one decision per application.
- Approval decisions accumulate until the required threshold is reached.
- Any rejection immediately finalizes a pending application as REJECTED.
- Finalized applications cannot receive additional decisions.
- Decisions are immutable.
- Concurrent decisions are processed using transactional pessimistic locking.
- A database uniqueness constraint independently prevents duplicate decisions.

The demo contains four approver accounts. Applications requiring more than four distinct approvals cannot reach APPROVED status using the supplied demo accounts alone.

## Database Design

The PostgreSQL schema is managed using Flyway migrations.

| Table                  | Purpose                                    |
| ---------------------- | ------------------------------------------ |
| category               | Investment categories                      |
| cost_center            | Cost centers associated with categories    |
| investment_application | Investment requests and approval status    |
| decision               | Immutable approval and rejection decisions |
| flyway_schema_history  | Database migration history                 |

### Database Migrations

```text
backend/src/main/resources/db/migration/
├── V1__schema.sql
└── V2__reference_data.sql
```

- `V1__schema.sql`: Creates the database schema, constraints and indexes.
- `V2__reference_data.sql`: Inserts initial categories and cost centers.

### Reference Data

| Category   | Cost center    |
| ---------- | -------------- |
| IT         | Infrastructure |
| IT         | Software       |
| Operations | Facilities     |
| People     | Training       |

Hibernate validates the database schema instead of generating it automatically.

## REST API

All application and reference endpoints require an authenticated session.

Login uses form-urlencoded requests. Application mutations use JSON.

Obtain a CSRF token from `GET /api/csrf` and use the returned header name and token for POST requests.

Obtain a fresh CSRF token after authentication.

The Angular frontend handles authentication cookies and CSRF tokens automatically.

### API Endpoints

| HTTP | Path                                            | Access / response                                    |
| ---- | ----------------------------------------------- | ---------------------------------------------------- |
| GET  | /api/csrf                                       | Public; returns CSRF token information               |
| POST | /api/login                                      | Public with CSRF; form username/password; 204 or 401 |
| POST | /api/logout                                     | Authenticated session with CSRF; 204                 |
| GET  | /api/me                                         | Both roles; username and roles                       |
| GET  | /api/categories                                 | Both roles; category ID/name array                   |
| GET  | /api/categories/{id}/cost-centers               | Both roles; cost center ID/name array                |
| POST | /api/applications                               | REQUESTER; 201 and Location header                   |
| GET  | /api/applications?status=PENDING&page=0&size=10 | Both roles; paginated scoped content                 |
| GET  | /api/applications/{id}                          | Both roles; application detail and decision history  |
| POST | /api/applications/{id}/decisions                | APPROVER; 200 and updated application detail         |
| GET  | /actuator/health                                | Public; basic application health                     |
| GET  | /actuator/prometheus                            | Public; operational and business metrics             |

Requesters can access only their own investment applications. Approvers can access all applications.

The public Actuator endpoints are intended for the local demonstration environment.

### Create Application Example

```json
{
  "title": "IT equipment",
  "description": "Replace the laptops",
  "amount": 1000.01,
  "currency": "EUR",
  "categoryId": 1,
  "costCenterId": 1
}
```

Fetch reference data before creating an application. The example IDs are illustrative.

### Approve Application Example

```json
{
  "decision": "APPROVE",
  "comment": "Reviewed and approved"
}
```

### Reject Application Example

```json
{
  "decision": "REJECT",
  "comment": "Insufficient business justification"
}
```

### Pagination

- Page numbers are zero-based.
- Page size ranges from 1 to 100.
- Default page size is 10.
- Applications are sorted newest first with an ID tie-breaker.
- List responses include content, page, size, totalElements and totalPages.
- Decision history is populated in detail and mutation responses only.

### HTTP Response Codes

| Status | Description                                            |
| ------ | ------------------------------------------------------ |
| 200    | Successful request                                     |
| 201    | Application created                                    |
| 204    | Successful login or logout                             |
| 400    | Invalid input or validation failure                    |
| 401    | Authentication required or invalid credentials         |
| 403    | Access forbidden                                       |
| 404    | Resource missing or hidden from the authenticated user |
| 409    | Duplicate decision or finalized application conflict   |

Domain and validation errors use ProblemDetail responses. Some framework and security errors may return generic response bodies.

## Example PowerShell API Walkthrough

### Authenticate and Create an Application

```powershell
$base = "http://localhost:8085"

$csrf = Invoke-RestMethod "$base/api/csrf" -SessionVariable s

Invoke-RestMethod "$base/api/login" -Method Post -WebSession $s `
    -Headers @{"X-CSRF-TOKEN"=$csrf.token} `
    -ContentType "application/x-www-form-urlencoded" `
    -Body @{username="requester1";password="local-demo-password"}

$csrf = Invoke-RestMethod "$base/api/csrf" -WebSession $s

$category = (
    Invoke-RestMethod "$base/api/categories" -WebSession $s |
    Where-Object name -eq IT
)

$center = (
    Invoke-RestMethod "$base/api/categories/$($category.id)/cost-centers" -WebSession $s |
    Select-Object -First 1
)

$body = @{
    title = "Laptops"
    description = "Replace equipment"
    amount = 1000.01
    currency = "EUR"
    categoryId = $category.id
    costCenterId = $center.id
} | ConvertTo-Json

$ia = Invoke-RestMethod "$base/api/applications" `
    -Method Post `
    -WebSession $s `
    -Headers @{"X-CSRF-TOKEN"=$csrf.token} `
    -ContentType "application/json" `
    -Body $body

$ia

Invoke-RestMethod "$base/api/applications/$($ia.id)" -WebSession $s
```

### Approve Using Separate Authenticated Sessions

```powershell
foreach ($approver in @("approver1", "approver2")) {

    $ac = Invoke-RestMethod "$base/api/csrf" -SessionVariable aSession

    Invoke-RestMethod "$base/api/login" `
        -Method Post `
        -WebSession $aSession `
        -Headers @{"X-CSRF-TOKEN"=$ac.token} `
        -ContentType "application/x-www-form-urlencoded" `
        -Body @{username=$approver;password="local-demo-password"}

    $ac = Invoke-RestMethod "$base/api/csrf" -WebSession $aSession

    Invoke-RestMethod "$base/api/applications/$($ia.id)/decisions" `
        -Method Post `
        -WebSession $aSession `
        -Headers @{"X-CSRF-TOKEN"=$ac.token} `
        -ContentType "application/json" `
        -Body '{"decision":"APPROVE","comment":"Reviewed"}'
}
```

The first response should be PENDING and the second APPROVED.

## Design Decisions and Assumptions

### Modular Monolith

The application uses a single backend process with controllers, domain objects, services, repositories and transactional event listeners.

The core business workflow does not require distributed application services.

### Money and Approval Policy

Investment amounts use BigDecimal with a maximum of 10 integer digits and 2 fractional digits.

Amounts must be positive.

Every started 1,000 currency units requires a distinct approval.

The calculated approval threshold is persisted at application creation.

### Category and Cost Center

Reference data is populated using Flyway.

Both category and cost center IDs are required when submitting an application.

The application service validates their relationship.

Only the cost center is stored directly in the application; the category is derived through the relationship.

Reference data is treated as immutable in the demonstration.

### Identity and Authorization

- Two application roles: REQUESTER and APPROVER.
- In-memory demo users with BCrypt password encoding.
- Session-cookie form authentication.
- CSRF protection, including login and logout.
- Same-origin frontend API proxy.
- HTTP-only session cookies.
- SameSite=Lax cookie configuration.
- Server-side authorization enforcement.
- User identity obtained from the authenticated principal, never the request body.

Public endpoints include login, CSRF, basic health and Prometheus metrics.

The application uses local HTTP for demonstration. Configure HTTPS and `COOKIE_SECURE=true` for a suitable production deployment.

### Finality

Applications transition from PENDING to APPROVED when the required number of distinct approvals is reached.

Any rejection transitions a pending application to REJECTED.

Finalized applications cannot be reopened, edited or receive additional decisions.

### Concurrency

Decision processing uses a transactional pessimistic write lock on the investment application row.

Concurrent requests are serialized at the application row level.

The subsequent transaction observes the committed application state.

A database uniqueness constraint independently protects against duplicate decisions by the same approver.

### Transactional Events

An immutable FinalizedEvent is published when an application transitions to APPROVED or REJECTED.

A transactional event listener processes the event after successful transaction commit.

The notification listener produces a structured finalization log.

The current implementation does not include a message broker, durable event queue, retry mechanism or exactly-once delivery guarantee across application crashes.

A transactional outbox with retry and idempotent consumers would be an appropriate production extension.

### Persistence

PostgreSQL, Spring Data JPA, Hibernate and Flyway provide persistence and schema management.

Explicit DTOs are used instead of direct entity serialization.

Stable pagination and omission of decision history from list responses reduce response payloads.

The current mapping performs additional reference and count queries for list items. Aggregate projections or joined fetching could improve performance at larger workloads.

### Observability

The application integrates Spring Boot Actuator, Micrometer, Prometheus and Grafana.

Operational metrics include CPU, JVM memory, HTTP requests, response times, application uptime and database connection pool usage.

Business metrics are recorded through transactional event listeners.

Five Prometheus alerting rules monitor availability and operational conditions.

Structured finalization logs provide additional workflow visibility.

Application titles, descriptions, comments, passwords and authentication tokens should not be logged.

## Observability and Monitoring

The Investment Approval Service includes an integrated observability stack for application health, infrastructure performance and business workflow monitoring.

### Observability Architecture

```text
Angular Frontend
       |
       v
Spring Boot Backend ------> PostgreSQL
       |
       v
Actuator / Micrometer
       ^
       | HTTP metrics scrape every 15 seconds
       |
Prometheus
       ^
       | PromQL queries
       |
Grafana Dashboards
```

Micrometer instruments the Spring Boot application and exposes operational and business metrics through the Actuator Prometheus endpoint.

Prometheus scrapes and stores these metrics every 15 seconds.

Grafana queries Prometheus and provides automatically provisioned dashboards.

Prometheus also evaluates alerting rules every 15 seconds.

### Monitoring Stack

| Component                      | Technology                |
| ------------------------------ | ------------------------- |
| Application instrumentation    | Micrometer                |
| Metrics exposure               | Spring Boot Actuator      |
| Metrics collection and storage | Prometheus 3.5.0          |
| Metrics query language         | PromQL                    |
| Visualization                  | Grafana 12.1.1            |
| Alert evaluation               | Prometheus alerting rules |
| Deployment                     | Docker Compose            |
| Monitoring persistence         | Docker named volumes      |

### Prometheus Access

Open:

http://localhost:9091

View monitored targets:

http://localhost:9091/targets

The investment approval backend is monitored using:

```text
Job: investment-approval-service
Target: backend:8080
Metrics path: /actuator/prometheus
Scrape interval: 15 seconds
Evaluation interval: 15 seconds
```

The expected target state is UP.

### Example PromQL Queries

Application availability:

```promql
up{job="investment-approval-service"}
```

Backend CPU usage percentage:

```promql
process_cpu_usage{job="investment-approval-service"} * 100
```

JVM memory usage:

```promql
sum by (area) (
  jvm_memory_used_bytes{job="investment-approval-service"}
)
```

Active database connections:

```promql
hikaricp_connections_active{job="investment-approval-service"}
```

Submitted investment applications:

```promql
investment_applications_submitted_total{job="investment-approval-service"}
```

Approved investment applications:

```promql
investment_applications_approved_total{job="investment-approval-service"}
```

Rejected investment applications:

```promql
investment_applications_rejected_total{job="investment-approval-service"}
```

Average application processing duration:

```promql
investment_applications_processing_seconds_sum{job="investment-approval-service"}
/
(
  investment_applications_processing_seconds_count{job="investment-approval-service"} > 0
)
```

### Grafana Access

Open:

http://localhost:3001

Default local demonstration credentials:

| Field    | Value                  |
| -------- | ---------------------- |
| Username | admin                  |
| Password | local-grafana-password |

The initial administrator password can be overridden using the `GRAFANA_PASSWORD` environment variable before Grafana initializes its persistent database.

Changing the environment variable does not automatically reset an existing administrator password stored in the Grafana volume.

The Prometheus data source and Investment Approval Service dashboard are automatically provisioned.

Direct dashboard access:

http://localhost:3001/d/investment-approval

### Grafana Dashboard Panels

The dashboard contains 14 operational and business monitoring panels.

| No. | Panel                               | Category       |
| --: | ----------------------------------- | -------------- |
|   1 | Application Availability            | Availability   |
|   2 | Process CPU Usage                   | Infrastructure |
|   3 | Application Uptime                  | Availability   |
|   4 | JVM Memory Usage                    | JVM            |
|   5 | Database Connection Pool            | Database       |
|   6 | HTTP Request Rate                   | API            |
|   7 | HTTP Average Response Time          | API            |
|   8 | HTTP 5xx Error Rate                 | API            |
|   9 | JVM Live Threads                    | JVM            |
|  10 | Submitted Applications              | Business       |
|  11 | Approved Applications               | Business       |
|  12 | Rejected Applications               | Business       |
|  13 | Recorded Decisions                  | Business       |
|  14 | Average Application Processing Time | Business       |

The dashboard refreshes every 15 seconds.

### Custom Business Metrics

| Prometheus metric                                  | Description                                                         |
| -------------------------------------------------- | ------------------------------------------------------------------- |
| `investment_applications_submitted_total`          | Successfully submitted applications                                 |
| `investment_applications_approved_total`           | Applications finalized as approved                                  |
| `investment_applications_rejected_total`           | Applications finalized as rejected                                  |
| `investment_decisions_recorded_total`              | Successfully recorded approval and rejection decisions              |
| `investment_applications_processing_seconds_count` | Number of measured application finalizations                        |
| `investment_applications_processing_seconds_sum`   | Total measured application processing duration                      |
| `investment_applications_processing_seconds_max`   | Maximum processing duration within the configured timer time window |

Business metrics are implemented using Micrometer counters and a timer.

Transactional event listeners record metrics after successful database transaction commits.

The application processing timer measures the elapsed time between application submission and finalization, including human approval waiting time.

Business counters represent activity since backend startup rather than lifetime database totals.

The average processing duration is undefined until at least one application finalization has been recorded.

### Prometheus Alerting Rules

The application includes five alerting rules.

| Alert                           | Condition                                               | Duration  | Severity |
| ------------------------------- | ------------------------------------------------------- | --------- | -------- |
| InvestmentApprovalServiceDown   | Backend scrape fails                                    | 1 minute  | Critical |
| HighProcessCpuUsage             | CPU usage exceeds 80%                                   | 2 minutes | Warning  |
| HighJvmHeapUsage                | JVM heap usage exceeds 85% of reported maximum capacity | 2 minutes | Warning  |
| DatabaseConnectionPoolExhausted | All pool connections are active                         | 1 minute  | Critical |
| HighHttpServerErrorRate         | HTTP 5xx ratio exceeds 5%                               | 2 minutes | Warning  |

Alert states can be inspected at:

http://localhost:9091/alerts

### Monitoring Configuration

```text
monitoring/
├── prometheus/
│   ├── prometheus.yml
│   └── alert-rules.yml
└── grafana/
    ├── dashboards/
    │   └── investment-approval.json
    └── provisioning/
        ├── dashboards/
        │   └── dashboards.yml
        └── datasources/
            └── prometheus.yml
```

The configuration files are mounted into their corresponding monitoring containers.

Grafana automatically provisions the Prometheus data source and dashboard from the repository configuration.

### Validate Prometheus Configuration

```powershell
docker compose config --quiet

docker compose exec prometheus /bin/promtool check config /etc/prometheus/prometheus.yml

docker compose exec prometheus /bin/promtool check rules /etc/prometheus/alert-rules.yml
```

Expected results:

- Valid Prometheus configuration.
- One alerting rule file.
- Five successfully validated alerting rules.

### Test Availability Alert

This procedure deliberately interrupts the local backend service.

Do not perform this test against a production deployment.

Stop the backend:

```powershell
docker compose stop backend

Start-Sleep -Seconds 100
```

Open the Prometheus alerts page.

Expected result:

```text
InvestmentApprovalServiceDown
State: FIRING
Severity: critical
```

Restore the backend:

```powershell
docker compose start backend

Start-Sleep -Seconds 60

Invoke-RestMethod http://localhost:8085/actuator/health

docker compose ps
```

Expected result:

- Backend health returns UP.
- The availability alert automatically returns to inactive after subsequent evaluations.
- All five Docker services are running.
- Existing PostgreSQL records remain stored in the database volume.

Restarting the backend resets its in-memory business counters.

## Docker Compose Deployment

The complete deployment consists of five services.

| Service    | Responsibility                                   |
| ---------- | ------------------------------------------------ |
| db         | PostgreSQL database                              |
| backend    | Spring Boot application                          |
| frontend   | Angular application served by Nginx              |
| prometheus | Metrics collection, storage and alert evaluation |
| grafana    | Operational and business monitoring dashboards   |

### Persistent Volumes

| Volume          | Purpose                                        |
| --------------- | ---------------------------------------------- |
| investment-data | PostgreSQL database persistence                |
| prometheus-data | Prometheus time-series data persistence        |
| grafana-data    | Grafana configuration and database persistence |

### Start the Complete Stack

```powershell
docker compose up --build -d

docker compose ps
```

### View Service Logs

```powershell
docker compose logs backend

docker compose logs db

docker compose logs prometheus

docker compose logs grafana
```

### Environment Variables

| Variable         | Purpose                                | Default demonstration value                  |
| ---------------- | -------------------------------------- | -------------------------------------------- |
| DB_URL           | Backend database JDBC URL              | jdbc:postgresql://localhost:5434/investments |
| DB_USER          | Backend database username              | investment                                   |
| DB_PASSWORD      | Database password                      | local-db-password                            |
| DEMO_PASSWORD    | Demo application user password         | local-demo-password                          |
| SERVER_PORT      | Backend HTTP port                      | 8085 for local development                   |
| COOKIE_SECURE    | Secure session cookie configuration    | false                                        |
| GRAFANA_PASSWORD | Initial Grafana administrator password | local-grafana-password                       |

Docker Compose configures the backend to use the internal database address `db:5432` and internal HTTP port 8080.

All default credentials are intended for local demonstration only.

## Implementation Verification

Core application acceptance verification was completed on 22 December 2026.

Observability implementation and alert recovery verification were completed on 24 December 2026.

### Backend Test Results

The current automated test suite contains 16 JUnit test executions.

| Test category              | Executions |
| -------------------------- | ---------: |
| Approval policy unit tests |          7 |
| Workflow integration tests |          7 |
| Spring Boot context test   |          1 |
| Business metrics unit test |          1 |
| Total                      |         16 |

Verified test results:

| Test environment                       | Executions passed | Failures | Errors |
| -------------------------------------- | ----------------: | -------: | -----: |
| H2 - core implementation               |                15 |        0 |      0 |
| PostgreSQL 17.11 - core implementation |                15 |        0 |      0 |
| H2 - observability extension           |                16 |        0 |      0 |

The final PostgreSQL execution of the expanded 16-test suite is a remaining acceptance verification step.

The business metrics unit test uses a SimpleMeterRegistry to verify counters and processing duration recording.

### Core Application Verification

- Java 21 and Spring Boot 3.5.8 verified.
- PostgreSQL 17.11 verified.
- Both Flyway migrations successfully applied and validated.
- PostgreSQL workflow tests executed against an isolated test database.
- Approval policy boundary conditions verified.
- Approval and rejection workflows verified.
- Concurrent decision processing verified.
- Approval and rejection finalization events verified.
- Angular TypeScript validation passed.
- Angular production build passed.
- Previously measured Angular initial production bundle size: 254.20 kB.
- Browser-based investment submission and approval workflow verified.
- Browser-based rejection workflow verified.
- Docker Compose deployment verified.
- Existing PostgreSQL application records preserved.
- Backend Actuator health endpoint returned UP.

### Observability Verification Results

The following monitoring capabilities were successfully verified:

| Verification                                  | Result |
| --------------------------------------------- | ------ |
| Actuator Prometheus metrics endpoint          | Passed |
| Micrometer operational metrics                | Passed |
| Prometheus backend target scraping            | Passed |
| Grafana health endpoint                       | Passed |
| Automatic Prometheus data source provisioning | Passed |
| Automatic dashboard provisioning              | Passed |
| All 14 Grafana dashboard panels loaded        | Passed |
| Business submission counter                   | Passed |
| Business approval counter                     | Passed |
| Business rejection counter                    | Passed |
| Business decision counter                     | Passed |
| Business processing duration metric           | Passed |
| Five Prometheus alerting rules validated      | Passed |
| Backend shutdown detection                    | Passed |
| Critical availability alert firing            | Passed |
| Backend restart and health recovery           | Passed |
| Automatic availability alert resolution       | Passed |
| Five Docker services running after recovery   | Passed |

### Observed Business Metrics

The following values were recorded during manual observability workflow testing.

| Metric                             | Observed value |
| ---------------------------------- | -------------: |
| Submitted applications             |              2 |
| Approved applications              |              1 |
| Rejected applications              |              1 |
| Recorded decisions                 |              2 |
| Measured application finalizations |              2 |
| Total processing duration          |  95.39 seconds |
| Average processing duration        |  47.70 seconds |

The processing duration was calculated from the Prometheus timer metrics.

The observed values describe the verification session and are not permanent database totals.

### Alert Failure and Recovery Verification

The availability alert was verified by deliberately stopping the backend container.

Prometheus detected the unavailable backend and transitioned the InvestmentApprovalServiceDown alert to FIRING with critical severity.

After restarting the backend:

- The Actuator health endpoint returned UP.
- Prometheus resumed successful backend scraping.
- The availability alert automatically resolved.
- All five configured alerts returned to inactive.
- All five Docker Compose services were running.

The remaining four alerting rules passed configuration validation but were not deliberately triggered through simulated operational failures.

### Final Infrastructure Verification Commands

```powershell
docker compose config --quiet

docker compose ps

Invoke-RestMethod http://localhost:8085/actuator/health

Invoke-RestMethod http://localhost:3001/api/health

docker compose exec prometheus /bin/promtool check config /etc/prometheus/prometheus.yml
```

Verify the Prometheus target:

```powershell
$result = Invoke-RestMethod 'http://localhost:9091/api/v1/query?query=up%7Bjob%3D%22investment-approval-service%22%7D'

$result.data.result | ConvertTo-Json -Depth 10
```

Expected target metric value: `1`.

Verify persisted investment applications:

```powershell
docker compose exec db psql -U investment -d investments -c "SELECT id, title, amount, status FROM investment_application;"
```

## Known Limitations and Future Improvements

### Application Limitations

- No external identity provider.
- No administrative user or role management.
- No dynamic approver assignment.
- Applications requiring more than four distinct approvals cannot be approved using the supplied demo accounts alone.
- No foreign exchange conversion.
- No application editing, withdrawal or reopening.
- No durable notification delivery.
- No production TLS or reverse proxy configuration.
- No audit export functionality.
- No frontend end-to-end automation.
- No OpenAPI generator.
- No production-grade secret management.
- Additional database queries during list response mapping may require optimization for larger workloads.

### Observability Limitations

- Business counters represent activity since backend startup rather than lifetime database totals.
- Business counters reset when the backend restarts.
- Prometheus historical metrics are stored separately from application business records.
- Monitoring data persistence across container recreation has not undergone dedicated acceptance testing.
- Alert thresholds are demonstration values and require production workload calibration.
- Only the availability alert has undergone deliberate failure and recovery testing.
- The HTTP error rate dashboard can display zero when matching error series are absent; application availability should be checked alongside it.
- Dedicated transaction rollback metric testing has not been performed.
- Transactional event listeners do not provide durable or exactly-once metric recording across application crashes.
- Alertmanager and external notification delivery are not configured.
- Distributed tracing is outside the current implementation scope.
- Centralized log aggregation is outside the current implementation scope.
- Public monitoring endpoints and default credentials are intended for local demonstration.

### Potential Production Extensions

- External identity provider integration using OAuth 2.0 or OpenID Connect.
- Dynamic approver assignment and capacity management.
- Transactional outbox and durable event delivery.
- OpenAPI documentation.
- Automated frontend end-to-end tests.
- CI/CD pipeline.
- Production secret management.
- HTTPS and secure monitoring access.
- Alertmanager integration.
- Email or Slack alert notifications.
- Distributed tracing using OpenTelemetry.
- Centralized log aggregation using Grafana Loki.
- Service-level objectives and error budget monitoring.
- Load testing and performance optimization.

## AI Usage

ChatGPT assisted with architecture, implementation, testing, documentation and troubleshooting.

The implementation was developed through incremental Git commits, with local build, test and deployment verification performed on Windows.

## References

- Spring Boot: https://docs.spring.io/spring-boot/
- Spring Boot Actuator: https://docs.spring.io/spring-boot/reference/actuator/
- Spring Security CSRF: https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html
- Spring Data JPA locking: https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html
- Spring Framework transaction-bound events: https://docs.spring.io/spring-framework/reference/data-access/transaction/event.html
- Angular: https://angular.dev/
- PostgreSQL: https://www.postgresql.org/docs/
- Micrometer: https://docs.micrometer.io/micrometer/reference/
- Prometheus: https://prometheus.io/docs/
- Grafana: https://grafana.com/docs/grafana/latest/
- Docker Compose: https://docs.docker.com/compose/
