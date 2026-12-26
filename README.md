# Investment Application Approval Service

**Version: 1.0.0**

A Spring Boot / Angular modular monolith that manages investment applications, approval workflows, immutable decisions, and operational and business monitoring.

The application is intended for local evaluation and demonstration, not public production deployment.

## Technology Stack

| Component           | Technology                       |
| ------------------- | -------------------------------- |
| Backend             | Java 21, Spring Boot 3.5.8       |
| Frontend            | Angular 20.3.36, TypeScript      |
| Angular CLI         | 20.3.43                          |
| Database            | PostgreSQL 17                    |
| Persistence         | Spring Data JPA, Hibernate       |
| Database migrations | Flyway                           |
| Authentication      | Spring Security                  |
| Authorization       | Role-based access control        |
| Testing             | JUnit, Mockito, Spring Boot Test |
| Test databases      | H2, PostgreSQL                   |
| Build tools         | Maven Wrapper, npm               |
| Instrumentation     | Micrometer                       |
| Metrics exposure    | Spring Boot Actuator             |
| Monitoring          | Prometheus 3.5.0                 |
| Visualization       | Grafana 12.1.1                   |
| Containerization    | Docker, Docker Compose           |
| Frontend web server | Nginx                            |
| Version control     | Git, GitHub                      |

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

All demo application accounts use `local-demo-password` unless `DEMO_PASSWORD` is configured.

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
5. Log out and log in as `approver1`.
6. Approve the application.
7. Verify that the application remains PENDING.
8. Log out and log in as `approver2`.
9. Approve the application.
10. Verify that the application becomes APPROVED.
11. Inspect the decision history.

View the finalization event:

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
                                        ^
                                        |
                                  Prometheus
                                        ^
                                        |
                                     Grafana
```

Prometheus scrapes metrics exposed by Spring Boot Actuator. Grafana queries Prometheus to visualize operational and business metrics.

Architecture diagrams:

- [System architecture](docs/architecture.png)
- [Investment approval workflow](docs/flow.png)
- [Database relationships](docs/erd.png)

The original diagrams describe the core application. The monitoring extension is represented in the architecture overview above.

### Local Deployment Ports

All published Docker Compose service ports are bound to the local loopback interface.

| Service         | Host port | Container port |
| --------------- | --------: | -------------: |
| PostgreSQL      |      5434 |           5432 |
| Spring Boot     |      8085 |           8080 |
| Angular / Nginx |      4201 |             80 |
| Prometheus      |      9091 |           9090 |
| Grafana         |      3001 |           3000 |

### Service Endpoints

| Service            | Local endpoint                            |
| ------------------ | ----------------------------------------- |
| Angular frontend   | http://localhost:4201                     |
| Spring Boot API    | http://localhost:8085                     |
| Backend health     | http://localhost:8085/actuator/health     |
| Backend metrics    | http://localhost:8085/actuator/prometheus |
| PostgreSQL         | localhost:5434                            |
| Prometheus         | http://localhost:9091                     |
| Prometheus targets | http://localhost:9091/targets             |
| Prometheus alerts  | http://localhost:9091/alerts              |
| Grafana            | http://localhost:3001                     |

PostgreSQL uses its native database protocol and is not an HTTP website.

The Spring Boot root endpoint is not a public application page.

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

.\mvnw.cmd spring-boot:run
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

The test profile uses H2 by default and applies the same Flyway migrations as PostgreSQL.

### Run Backend Tests Against PostgreSQL

Use a separate disposable PostgreSQL test database.

**Warning:** The workflow integration tests delete application and decision records. Never point the test configuration at the live `investments` database.

From the repository root:

```powershell
docker run --name ia-release-test17 `
    -e POSTGRES_DB=investment_test `
    -e POSTGRES_USER=investment `
    -e POSTGRES_PASSWORD=test-password `
    -p 127.0.0.1:5544:5432 `
    -d postgres:17-alpine
```

Check database readiness:

```powershell
docker exec ia-release-test17 pg_isready -U investment -d investment_test
```

Wait until PostgreSQL reports `accepting connections`.

Run the tests:

```powershell
cd backend

$env:TEST_DB_URL = "jdbc:postgresql://localhost:5544/investment_test"
$env:TEST_DB_USER = "investment"
$env:TEST_DB_PASSWORD = "test-password"

try {
    .\mvnw.cmd clean test
}
finally {
    Remove-Item Env:TEST_DB_URL,Env:TEST_DB_USER,Env:TEST_DB_PASSWORD
}
```

Remove the disposable test container and its anonymous volume:

```powershell
docker rm -f -v ia-release-test17
```

PostgreSQL integration testing is important because H2 is not a substitute for PostgreSQL locking semantics.

### Validate the Angular Production Build

From the repository root:

```powershell
cd frontend

npm ci

npx tsc --noEmit -p tsconfig.json

npm run build
```

### Build the Backend Release

From the repository root:

```powershell
cd backend

.\mvnw.cmd clean verify
```

Generated executable artifact:

```text
backend/target/approval-service-1.0.0.jar
```

## Implementation Verification

Final release verification was completed on 26 December 2026 using Windows PowerShell, Java 21 and Docker Desktop.

### Backend Test Results

The automated test suite contains 16 JUnit test executions.

| Test category              | Executions |
| -------------------------- | ---------: |
| Approval policy unit tests |          7 |
| Workflow integration tests |          7 |
| Spring Boot context test   |          1 |
| Business metrics unit test |          1 |
| Total                      |         16 |

Verified results:

| Test environment | Passed | Failures | Errors | Skipped |
| ---------------- | -----: | -------: | -----: | ------: |
| H2               |     16 |        0 |      0 |       0 |
| PostgreSQL 16.16 |     16 |        0 |      0 |       0 |
| PostgreSQL 17.11 |     16 |        0 |      0 |       0 |

The PostgreSQL 16 tests were completed before the Maven version change. H2 and PostgreSQL 17 tests were repeated after changing the backend version to 1.0.0.

Both Flyway migrations were successfully validated and applied.

The business metrics unit test uses a SimpleMeterRegistry to verify counters and processing duration recording.

### Core Application Verification

- Java 21 compilation successful.
- Spring Boot 3.5.8 verified.
- Approval policy boundary conditions verified.
- Approval and rejection workflows verified.
- Authentication and authorization tests passed.
- CSRF protection tests passed.
- Requester ownership restrictions verified.
- Duplicate decision prevention verified.
- Concurrent decision processing verified.
- Transactional finalization events verified.
- PostgreSQL integration tests passed.
- Angular TypeScript validation passed.
- Angular production build passed.
- Browser-based application submission verified.
- Browser-based approval and rejection verified.
- Existing PostgreSQL application records preserved.

### Release Build Verification

| Verification                  | Result  |
| ----------------------------- | ------- |
| Maven clean verify            | Passed  |
| Backend version               | 1.0.0   |
| Executable JAR generation     | Passed  |
| Angular production build      | Passed  |
| Docker Compose configuration  | Passed  |
| Backend Docker image build    | Passed  |
| Frontend Docker image build   | Passed  |
| PostgreSQL regression testing | Passed  |
| Backend health endpoint       | UP      |
| Frontend HTTP response        | 200     |
| Prometheus backend target     | UP      |
| Grafana database health       | OK      |
| All five Docker services      | Running |

Frontend, Prometheus and Grafana endpoint checks were completed during release preparation. Backend health was checked again after rebuilding version 1.0.0.

The updated Angular production build produced an initial bundle of approximately 255.98 kB, with an estimated transfer size of 72.24 kB.

### Clean-Checkout Acceptance Verification

Final acceptance testing was completed on 27 December 2026 using Windows PowerShell and Docker Desktop.

Version 1.0.0 was cloned directly from GitHub into a separate directory and deployed using newly created isolated persistent volumes.

| Release property | Verified value |
| --- | --- |
| Release version | 1.0.0 |
| Git tag | v1.0.0 |
| Release commit | 02f6d3c |
| Working tree | Clean |
| Docker build mode | No cache |
| Docker build duration | 374.9 seconds |

#### Infrastructure Verification

| Verification | Result |
| --- | --- |
| GitHub release checkout | Passed |
| Docker Compose configuration | Valid |
| Backend image build without cache | Passed |
| Frontend image build without cache | Passed |
| Angular npm ci | Passed |
| Angular production build | Passed |
| Backend executable JAR | approval-service-1.0.0.jar |
| PostgreSQL | Healthy |
| Backend health endpoint | UP |
| Frontend HTTP response | 200 |
| Grafana database health | OK |
| Prometheus backend target | 1 |
| All five Docker services | Running |
| Isolated persistent volumes | Three created |

#### Functional Acceptance Verification

Two investment applications were submitted through the Angular frontend using requester1.

| ID | Application | Amount (EUR) | Required approvals | Actual approvals | Status |
| --- | --- | ---: | ---: | ---: | --- |
| 1 | Computers for the new office | 1000.01 | 2 | 2 | APPROVED |
| 2 | Upgrading the SW in the company laptops | 1000.01 | 2 | 0 | REJECTED |

Both approval and rejection workflows completed successfully.

#### Persisted Decision History

The following records were verified directly in PostgreSQL:

| Application ID | Approver | Decision |
| --- | --- | --- |
| 1 | approver1 | APPROVE |
| 1 | approver2 | APPROVE |
| 2 | approver1 | REJECT |

Exactly three decision records were present.

The Angular frontend displayed both approval records with their respective timestamps.

#### Finalization Event Verification

The backend logs contained exactly two finalization events:

- `ia_finalized applicationId=1 status=APPROVED requester=requester1`
- `ia_finalized applicationId=2 status=REJECTED requester=requester1`

Each finalized application produced exactly one observed finalization log entry.

This verifies the expected behavior during the tested workflows, not durable exactly-once delivery across application crashes.

#### Authentication and Access Control Verification

| Verification | Result | Method |
| --- | --- | --- |
| Requester authentication | Passed | Browser |
| Approver authentication | Passed | Browser |
| Requester ownership isolation | Passed | Browser and automated tests |
| Approver application visibility | Passed | Browser |
| Approval counts | Passed | Browser and PostgreSQL |
| Decision history | Passed | Browser and PostgreSQL |
| Finalized application decision controls unavailable | Passed | Browser |
| Duplicate decision prevention | Passed | Automated tests |
| Backend role enforcement | Passed | Automated tests |
| CSRF protection | Passed | Automated tests |
| Concurrent finalization protection | Passed | Automated tests |

The requester2 account displayed an empty application list while requester1 owned both applications.

The approver1 account could view both applications and their final statuses.

The approved application displayed its complete decision history without further approval or rejection controls.

#### Original Deployment Restoration

The isolated deployment was stopped without deleting its volumes.

The original deployment was restarted successfully, with all five containers running and PostgreSQL healthy.

The original database records were verified:

| ID | Application | Amount (EUR) | Status |
| --- | --- | ---: | --- |
| 1 | Server Infrastructure Upgrade | 1500.00 | APPROVED |
| 2 | Monitoring Approval Test | 500.00 | APPROVED |
| 3 | Monitoring Rejection Test | 500.00 | REJECTED |

All three original application records were preserved.

#### Final Acceptance Checklist

| Acceptance criterion | Result |
| --- | --- |
| Maven clean test on Windows | Passed |
| PostgreSQL 16 integration testing | Passed: 16/16 |
| PostgreSQL 17 integration testing | Passed: 16/16 |
| Angular npm ci | Passed |
| Angular npm run build | Passed |
| Docker Compose deployment from clean checkout | Passed |
| Authentication | Passed |
| Approval workflow | Passed |
| Rejection workflow | Passed |
| Single finalization event per tested application | Passed |
| Decision history | Passed |
| Access controls | Passed |
| README documentation and incremental Git history | Passed |

**Acceptance checklist completion: 13/13 (100%).**

No application source code, database schema, dependency or Docker configuration changes were required following clean-checkout acceptance testing.

Version 1.0.0 and its original release tag remain unchanged.

The acceptance results apply to the specified local demonstration requirements. The documented production security, dependency and observability limitations remain applicable.


## API

All application and reference endpoints require an authenticated session.

Login is form-urlencoded. Application mutations use JSON.

Obtain a CSRF token from `GET /api/csrf` and include the returned header name and token in POST requests.

Obtain a fresh CSRF token after login. The Angular UI handles this automatically.

### API Endpoints

| HTTP | Path                                | Access / Response                    |
| ---- | ----------------------------------- | ------------------------------------ |
| GET  | `/api/csrf`                         | Public; CSRF token                   |
| POST | `/api/login`                        | Public with CSRF; 204 or 401         |
| POST | `/api/logout`                       | Authenticated with CSRF; 204         |
| GET  | `/api/me`                           | Both roles; username and roles       |
| GET  | `/api/categories`                   | Both roles; category references      |
| GET  | `/api/categories/{id}/cost-centers` | Both roles; cost center references   |
| POST | `/api/applications`                 | REQUESTER; 201 and Location          |
| GET  | `/api/applications`                 | Both roles; scoped paginated content |
| GET  | `/api/applications/{id}`            | Both roles; detail and history       |
| POST | `/api/applications/{id}/decisions`  | APPROVER; updated application        |
| GET  | `/actuator/health`                  | Public; basic health status          |
| GET  | `/actuator/prometheus`              | Public; monitoring metrics           |

Requesters can access only their own investment applications. Approvers can access all applications.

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

Fetch reference data before submitting an application. The IDs above are illustrative.

### Approve Application Example

```json
{
  "decision": "APPROVE",
  "comment": "Reviewed"
}
```

### Reject Application Example

```json
{
  "decision": "REJECT",
  "comment": "Budget not available"
}
```

### Pagination

Example:

```text
GET /api/applications?status=PENDING&page=0&size=10
```

- Pages are zero-based.
- Default page size is 10.
- Supported page size is 1–100.
- Results are sorted newest first with an ID tie-breaker.
- List responses contain content, page, size, totalElements and totalPages.
- Decision history is populated in detail and mutation responses only.

### HTTP Response Codes

| Status | Meaning                                     |
| ------ | ------------------------------------------- |
| 200    | Successful request                          |
| 201    | Application created                         |
| 204    | Successful login or logout                  |
| 400    | Invalid input                               |
| 401    | Unauthenticated request                     |
| 403    | Forbidden operation or invalid CSRF token   |
| 404    | Missing or inaccessible resource            |
| 409    | Duplicate decision or finalized application |

Domain and validation errors use ProblemDetail. Some framework and security errors may have generic response bodies.

### Example PowerShell API Walkthrough

Authenticate and create an investment application:

```powershell
$base = "http://localhost:8085"

$csrf = Invoke-RestMethod "$base/api/csrf" -SessionVariable s

Invoke-RestMethod "$base/api/login" -Method Post -WebSession $s `
    -Headers @{"X-CSRF-TOKEN"=$csrf.token} `
    -ContentType "application/x-www-form-urlencoded" `
    -Body @{username="requester1";password="local-demo-password"}

$csrf = Invoke-RestMethod "$base/api/csrf" -WebSession $s

$category = Invoke-RestMethod "$base/api/categories" -WebSession $s |
    Where-Object name -eq IT

$center = Invoke-RestMethod "$base/api/categories/$($category.id)/cost-centers" -WebSession $s |
    Select-Object -First 1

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

Approve using separate authenticated sessions:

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

The two application responses should be PENDING and APPROVED respectively.

## Design Decisions and Assumptions

### Modular Monolith

One backend process contains REST controllers, domain objects, application services, repositories, security configuration, transactional event listeners and metric instrumentation.

Distributed application infrastructure is not required for this workflow.

### Money and Approval Policy

Investment amounts use BigDecimal.

Amounts must be positive, with at most 10 integer digits and 2 fractional digits.

Supported currencies:

- EUR
- USD
- GBP

Amounts are compared as entered. Foreign exchange conversion is not implemented.

Every started 1,000 currency units requires one distinct approval.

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

The required approval count is calculated and persisted when an application is created.

### Category and Cost Center

Reference data is populated by Flyway.

Both category and cost center IDs are required on submission. The application service validates their relationship.

Only the cost center is stored with the application. The category is derived through its relationship.

Reference data is treated as immutable in the demo.

### Identity and Authorization

- Two roles: REQUESTER and APPROVER.
- In-memory users with BCrypt password encoding.
- Session-cookie form authentication.
- CSRF protection, including login and logout.
- Same-origin frontend API proxy.
- HTTP-only session cookie.
- SameSite=Lax cookie configuration.
- Requesters create and access only their own applications.
- Approvers access all applications but cannot create applications.
- Approvers cannot decide their own applications.
- User identity is obtained from the authenticated principal.
- Backend authorization is authoritative.
- UI visibility restrictions are a convenience, not a security boundary.

Public endpoints include login, CSRF, basic health and Prometheus metrics.

Local HTTP and demo credentials are intended only for local evaluation.

For an HTTPS deployment, secure cookie configuration and additional security hardening are required.

### Finality

| Status   | Description                                     |
| -------- | ----------------------------------------------- |
| PENDING  | Awaiting sufficient approvals                   |
| APPROVED | Required number of distinct approvals reached   |
| REJECTED | An authorized approver rejected the application |

A pending application becomes APPROVED after sufficient distinct approvals or REJECTED after any rejection.

Each approver can submit only one immutable decision per application.

Finalized applications cannot receive additional decisions.

Application editing, withdrawal and reopening are not supported.

The demo contains four approver accounts. Applications requiring more than four distinct approvals cannot reach APPROVED status using the supplied accounts alone.

### Concurrency

Transactional decision processing uses a pessimistic write lock on the investment application row.

Concurrent decisions are serialized through database locking.

The second concurrent request sees the committed application state.

A database uniqueness constraint independently prevents duplicate decisions by the same approver.

### Transactional Events

An immutable FinalizedEvent is published when an application transitions to a terminal state.

A TransactionalEventListener handles the event after successful transaction commit.

The notification listener demonstrates the integration boundary through structured logging.

Business metric recording also uses transaction-bound events.

The implementation does not provide a durable event queue, retry mechanism or exactly-once delivery across application crashes.

A transactional outbox with retry and idempotent consumers is a potential production extension.

### Persistence

PostgreSQL is the primary database.

Spring Data JPA and Hibernate provide persistence.

Flyway manages database migrations.

Hibernate validates the schema instead of automatically generating it.

Explicit DTOs prevent direct entity serialization.

Stable pagination and omission of decision history from list responses reduce response payloads.

Additional reference and count queries during list mapping are acceptable for the demonstration workload but may require optimization for larger datasets.

### Database Design

| Table                  | Purpose                                    |
| ---------------------- | ------------------------------------------ |
| category               | Investment categories                      |
| cost_center            | Cost centers associated with categories    |
| investment_application | Investment requests and approval status    |
| decision               | Immutable approval and rejection decisions |
| flyway_schema_history  | Database migration history                 |

Database migrations:

```text
backend/src/main/resources/db/migration/
├── V1__schema.sql
└── V2__reference_data.sql
```

- `V1__schema.sql`: Creates the database schema, constraints and indexes.
- `V2__reference_data.sql`: Inserts initial categories and cost centers.

Reference data:

| Category   | Cost center    |
| ---------- | -------------- |
| IT         | Infrastructure |
| IT         | Software       |
| Operations | Facilities     |
| People     | Training       |

### Observability

Spring Boot Actuator exposes application health and Prometheus metrics.

Micrometer provides operational and custom business instrumentation.

Prometheus collects metrics and evaluates alerting rules.

Grafana visualizes application performance and business activity.

Finalization events are logged using structured key/value messages.

Application titles, descriptions, comments, passwords and authentication tokens should not be included in operational logs.

## Observability and Monitoring

### Monitoring Stack

| Component            | Responsibility                           |
| -------------------- | ---------------------------------------- |
| Spring Boot Actuator | Health and metrics exposure              |
| Micrometer           | Operational and business instrumentation |
| Prometheus           | Metric collection and alert evaluation   |
| Grafana              | Dashboard visualization                  |

### Prometheus Access

Open:

http://localhost:9091

Targets:

http://localhost:9091/targets

Alerts:

http://localhost:9091/alerts

The backend is scraped through its internal Docker network endpoint:

```text
backend:8080/actuator/prometheus
```

The Prometheus job name is:

```text
investment-approval-service
```

### Example PromQL Queries

Backend availability:

```promql
up{job="investment-approval-service"}
```

HTTP request rate:

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

JVM heap usage:

```promql
sum(jvm_memory_used_bytes{area="heap"})
```

Process CPU usage:

```promql
process_cpu_usage
```

Active database connections:

```promql
hikaricp_connections_active
```

### Grafana Access

Open:

http://localhost:3001

The Prometheus data source and investment approval dashboard are provisioned automatically.

The dashboard contains 14 panels covering operational and business metrics.

### Custom Business Metrics

The application records:

| Business metric        | Purpose                                                 |
| ---------------------- | ------------------------------------------------------- |
| Submitted applications | Counts successful submissions                           |
| Approved applications  | Counts approved finalizations                           |
| Rejected applications  | Counts rejected finalizations                           |
| Recorded decisions     | Counts successful approval and rejection decisions      |
| Processing duration    | Measures time from application creation to finalization |

Business metrics are recorded through transaction-bound application events.

Counters represent activity since backend startup rather than lifetime database totals.

### Prometheus Alerting Rules

Five alerting rules are configured.

The rules cover application availability and operational conditions.

The critical availability alert is:

```text
InvestmentApprovalServiceDown
```

All five rules passed configuration validation.

Only the availability alert underwent deliberate failure and recovery testing.

### Validate Prometheus Configuration

From the repository root:

```powershell
docker compose exec prometheus /bin/promtool check config /etc/prometheus/prometheus.yml
```

### Test Availability Alert

Stop the backend:

```powershell
docker compose stop backend
```

Wait for Prometheus to evaluate the availability alert.

Inspect:

http://localhost:9091/alerts

Restart the backend:

```powershell
docker compose start backend
```

Wait for Spring Boot initialization, then verify health:

```powershell
Invoke-RestMethod http://localhost:8085/actuator/health
```

Prometheus should resume scraping and the availability alert should resolve automatically.

### Observability Verification Results

| Verification                            | Result |
| --------------------------------------- | ------ |
| Actuator Prometheus endpoint            | Passed |
| Micrometer operational metrics          | Passed |
| Prometheus backend scraping             | Passed |
| Grafana health endpoint                 | Passed |
| Automatic data source provisioning      | Passed |
| Automatic dashboard provisioning        | Passed |
| All 14 dashboard panels loaded          | Passed |
| Submission counter                      | Passed |
| Approval counter                        | Passed |
| Rejection counter                       | Passed |
| Decision counter                        | Passed |
| Processing duration metric              | Passed |
| Five alerting rules validated           | Passed |
| Backend shutdown detection              | Passed |
| Critical availability alert firing      | Passed |
| Backend restart and recovery            | Passed |
| Automatic availability alert resolution | Passed |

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

These values describe the verification session and are not permanent database totals.

## Docker Compose Deployment

The deployment consists of five services:

- PostgreSQL.
- Spring Boot backend.
- Angular frontend served by Nginx.
- Prometheus.
- Grafana.

The backend uses a Java 21 runtime and runs as a non-root user.

The frontend uses a multi-stage Docker build and serves the compiled Angular application through Nginx.

### Persistent Volumes

Named volumes preserve:

- PostgreSQL application data.
- Prometheus monitoring data.
- Grafana configuration and stored data.

### Start the Complete Stack

```powershell
docker compose config --quiet

docker compose up -d --build

docker compose ps
```

### View Service Logs

```powershell
docker compose logs backend

docker compose logs frontend

docker compose logs prometheus

docker compose logs grafana
```

### Final Infrastructure Verification

Verify backend health:

```powershell
Invoke-RestMethod http://localhost:8085/actuator/health
```

Verify frontend availability:

```powershell
(Invoke-WebRequest -Uri http://localhost:4201 -UseBasicParsing).StatusCode
```

Verify Grafana health:

```powershell
Invoke-RestMethod http://localhost:3001/api/health
```

Verify Prometheus target availability:

```powershell
$result = Invoke-RestMethod 'http://localhost:9091/api/v1/query?query=up'

$result.data.result | ConvertTo-Json -Depth 10
```

Expected backend target metric value: `1`.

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
- No production TLS configuration.
- No audit export functionality.
- No frontend end-to-end automation.
- No OpenAPI generator.
- No production-grade secret management.
- Additional database queries during list mapping may require optimization.

### Observability Limitations

- Business counters reset when the backend restarts.
- Business counters do not represent lifetime database totals.
- Prometheus historical metrics are stored separately from business records.
- Monitoring persistence across container recreation has not undergone dedicated acceptance testing.
- Alert thresholds require production workload calibration.
- Only the availability alert underwent deliberate failure and recovery testing.
- The HTTP error rate dashboard can display zero when matching error series are absent.
- Dedicated transaction rollback metric testing has not been performed.
- Transactional event listeners do not guarantee durable or exactly-once recording across crashes.
- Alertmanager and external notification delivery are not configured.
- Distributed tracing is not implemented.
- Centralized log aggregation is not implemented.

### Dependency Security Verification

Angular dependencies were updated during release preparation.

| Component             | Previous version | Updated version |
| --------------------- | ---------------- | --------------- |
| Angular framework     | 20.3.0           | 20.3.36         |
| Angular CLI           | 20.3.0           | 20.3.43         |
| Angular build tooling | 20.3.0           | 20.3.43         |

The npm dependency audit results recorded on 26 December 2026 were:

| Audit scope                       | Reported vulnerabilities |
| --------------------------------- | -----------------------: |
| Initial full dependency audit     |                       44 |
| Final full dependency audit       |                       19 |
| Final production dependency audit |                        0 |

Remaining development and build dependency findings:

| Severity | Count |
| -------- | ----: |
| Moderate |    12 |
| High     |     5 |
| Critical |     2 |
| Total    |    19 |

Angular 20 was retained for compatibility with the reference implementation.

Forced breaking dependency upgrades were avoided.

The production dependency audit reported no known vulnerabilities within its scope at the time of verification. This does not constitute a complete application or container security assessment.

Development and build dependency findings remain unresolved and require remediation before production use.

The Angular development server must not be exposed publicly.

Use trusted build environments and retain package-lock.json for reproducible npm installation.

Audit commands:

```powershell
cd frontend

npm audit --omit=dev

npm audit
```

### Potential Production Extensions

- OAuth 2.0 or OpenID Connect integration.
- Dynamic approver assignment and capacity management.
- Transactional outbox and durable event delivery.
- OpenAPI documentation.
- Automated frontend end-to-end tests.
- CI/CD pipeline.
- Production secret management.
- HTTPS and secure monitoring access.
- Dependency and container vulnerability scanning.
- Alertmanager integration.
- External alert notifications.
- Distributed tracing using OpenTelemetry.
- Centralized log aggregation.
- Service-level objectives and error budget monitoring.
- Load testing and performance optimization.

### Release Scope

Version 1.0.0 is a functionally verified local demonstration release.

It is not a production-certified deployment.

Demo credentials, local HTTP configuration, public monitoring endpoints and unresolved development dependency findings require further security hardening before production use.

## AI Usage

ChatGPT assisted with architecture, application implementation, testing, security configuration, documentation, observability integration and troubleshooting.

The implementation was developed through incremental Git commits.

Local build, automated test and deployment verification were performed using Windows PowerShell, Java 21, Maven Wrapper, npm and Docker Desktop.

Project-specific changes include:

- Java package and Maven identifier customization.
- Local deployment port configuration.
- Maven Wrapper integration.
- Prometheus and Grafana integration.
- Custom business metric instrumentation.
- Prometheus alerting configuration.
- Dependency security updates.
- Reference file organization and content alignment.
- Version 1.0.0 release preparation and regression testing.

The documented verification results reflect the recorded local execution results.

## References

- Spring Boot: https://docs.spring.io/spring-boot/
- Spring Boot Actuator: https://docs.spring.io/spring-boot/reference/actuator/
- Spring Security CSRF: https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html
- Spring Data JPA locking: https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html
- Spring Framework transaction-bound events: https://docs.spring.io/spring-framework/reference/data-access/transaction/event.html
- Angular: https://angular.dev/
- PostgreSQL: https://www.postgresql.org/docs/
- Flyway: https://documentation.red-gate.com/flyway
- Micrometer: https://docs.micrometer.io/micrometer/reference/
- Prometheus: https://prometheus.io/docs/
- Grafana: https://grafana.com/docs/grafana/latest/
- Docker Compose: https://docs.docker.com/compose/
