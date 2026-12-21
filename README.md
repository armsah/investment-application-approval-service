# Investment Application Approval Service

A compact Spring Boot / Angular modular monolith that tracks investment requests and immutable decisions. The supplied demo is intended for local evaluation, not public deployment.

## Quick start (Windows PowerShell)

Install Docker Desktop (Linux containers / WSL 2). From this repository's root:

```powershell
docker compose up --build -d
docker compose ps
docker compose logs -f backend
```

Open http://localhost:4201. Wait for http://localhost:8085/actuator/health to return `UP`. All demo accounts use `local-demo-password` unless DEMO_PASSWORD is set.

- Requesters: requester1, requester2.
- Approvers: approver1, approver2, approver3, approver4.

Create an EUR 1,000.01 application as requester1; log out and approve as approver1 and approver2. The first approval leaves it pending; the second finalizes it. Inspect the decision history and `docker compose logs backend` for the event.

Stop with `docker compose down`. The database volume persists; `docker compose down -v` irreversibly deletes the local demo data.

## Develop and test without building containers

Prerequisites: JDK 21, Maven Wrapper (included), Node.js 22 (22.12 or newer within the 22 line), npm, Git, Docker Desktop. In PowerShell from the root:

```powershell
docker compose up -d db
cd backend
.\mvnw.cmd clean test
.\mvnw.cmd clean spring-boot:run
```

In another terminal:

```powershell
cd frontend
npm ci
npm run build
npm start
```

Angular development server proxies /api to the backend. Visit http://localhost:4201, not the backend port. To run the same integration tests against PostgreSQL, use a **separate disposable test database** (the tests delete all application and decision rows).

```powershell
docker compose exec db createdb -U investment investment_test
cd backend
$env:TEST_DB_URL = "jdbc:postgresql://localhost:5434/investment_test"
$env:TEST_DB_USER = "investment"
$env:TEST_DB_PASSWORD = "local-db-password"
.\mvnw.cmd clean test
Remove-Item Env:TEST_DB_URL,Env:TEST_DB_USER,Env:TEST_DB_PASSWORD
```

Set matching DB_PASSWORD if you customize the Compose setup. The normal H2 tests are fast and use the exact same Flyway migrations; the optional PostgreSQL run is important because H2 is not a substitute for PostgreSQL locking semantics.

## Implementation verification

Final acceptance verification completed on 22 December 2026.

- Windows PowerShell, Java 21 and Spring Boot 3.5.8.
- All 15 JUnit test executions passed against both H2 and PostgreSQL 17.11:
  - 7 approval policy unit tests.
  - 7 workflow integration tests.
  - 1 Spring Boot context test.
- Zero test failures, errors or skipped tests.
- PostgreSQL workflow tests executed against an isolated test database.
- Both Flyway migrations successfully applied and validated.
- Approval and rejection finalization notifications verified.
- Angular TypeScript validation and production build passed.
- Final Angular bundle size: 254.20 kB.
- End-to-end browser-based approval workflow verified.
- Docker Compose deployment successfully verified.
- Existing PostgreSQL application records preserved.
- Backend Actuator health endpoint returned UP.

### Local deployment ports

| Service         | Host port | Container port |
| --------------- | --------: | -------------: |
| PostgreSQL      |      5434 |           5432 |
| Spring Boot     |      8085 |           8080 |
| Angular / Nginx |      4201 |             80 |

All automated tests and executed deployment acceptance checks passed successfully.

See [system architecture](docs/architecture.png), [workflow](docs/flow.png) and [database relationships](docs/erd.png).

## API

All application/reference endpoints require an authenticated session. Login is form-urlencoded, all application mutations are JSON. Obtain a CSRF token from GET /api/csrf; use the returned headerName and token on POSTs. Cookies are handled by your HTTP client. Obtain a fresh token after login. The UI handles this automatically.

| HTTP | Path                                            | Access / response                                    |
| ---- | ----------------------------------------------- | ---------------------------------------------------- |
| GET  | /api/csrf                                       | Public, returns headerName, token, parameterName     |
| POST | /api/login                                      | Public with CSRF; form username/password; 204 or 401 |
| POST | /api/logout                                     | Authenticated session with CSRF; 204                 |
| GET  | /api/me                                         | Both roles; username, roles                          |
| GET  | /api/categories                                 | Both roles; id/name array                            |
| GET  | /api/categories/{id}/cost-centers               | Both roles; id/name array                            |
| POST | /api/applications                               | REQUESTER; 201 and Location                          |
| GET  | /api/applications?status=PENDING&page=0&size=10 | Both roles; paginated scoped content                 |
| GET  | /api/applications/{id}                          | Both roles, requester limited to own; detail/history |
| POST | /api/applications/{id}/decisions                | APPROVER; 200 updated detail                         |
| GET  | /actuator/health                                | Public; basic health status only                     |

Create example:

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

Fetch references first; the initial IDs are illustrative. Decision format: `{"decision":"APPROVE","comment":"Reviewed"}`. Other choice is REJECT. Status is PENDING, APPROVED, or REJECTED. Pages are zero-based, size 1-100, default 10, sorted newest first with ID tie-breaker. List responses have content, page, size, totalElements, totalPages; decision history is populated in detail and mutation responses only. Invalid inputs return 400, unauthenticated access 401, forbidden 403, missing or hidden resources 404, duplicate/finalized decisions 409. Some framework/security errors have generic bodies; domain and validation errors use ProblemDetail.

### Example PowerShell API walkthrough

```powershell
$base = "http://localhost:8085"
$csrf = Invoke-RestMethod "$base/api/csrf" -SessionVariable s
Invoke-RestMethod "$base/api/login" -Method Post -WebSession $s `
  -Headers @{"X-CSRF-TOKEN"=$csrf.token} -ContentType "application/x-www-form-urlencoded" `
  -Body @{username="requester1";password="local-demo-password"}
$csrf = Invoke-RestMethod "$base/api/csrf" -WebSession $s
$category = (Invoke-RestMethod "$base/api/categories" -WebSession $s | Where-Object name -eq IT)
$center = (Invoke-RestMethod "$base/api/categories/$($category.id)/cost-centers" -WebSession $s | Select-Object -First 1)
$body = @{title="Laptops";description="Replace equipment";amount=1000.01;currency="EUR";categoryId=$category.id;costCenterId=$center.id} | ConvertTo-Json
$ia = Invoke-RestMethod "$base/api/applications" -Method Post -WebSession $s `
  -Headers @{"X-CSRF-TOKEN"=$csrf.token} -ContentType "application/json" -Body $body
$ia
Invoke-RestMethod "$base/api/applications/$($ia.id)" -WebSession $s
```

Approve using separate authenticated sessions:

```powershell
foreach ($approver in @("approver1", "approver2")) {
    $ac = Invoke-RestMethod "$base/api/csrf" -SessionVariable aSession
    Invoke-RestMethod "$base/api/login" -Method Post -WebSession $aSession `
        -Headers @{"X-CSRF-TOKEN"=$ac.token} -ContentType "application/x-www-form-urlencoded" `
        -Body @{username=$approver;password="local-demo-password"}
    $ac = Invoke-RestMethod "$base/api/csrf" -WebSession $aSession
    Invoke-RestMethod "$base/api/applications/$($ia.id)/decisions" -Method Post -WebSession $aSession `
        -Headers @{"X-CSRF-TOKEN"=$ac.token} -ContentType "application/json" `
        -Body '{"decision":"APPROVE","comment":"Reviewed"}'
}
```

The two responses should be PENDING and APPROVED respectively.

## Design decisions and assumptions

- **Monolith:** one backend process with controllers, domain objects, service, repositories and event listener. No distributed infrastructure is needed.
- **Money:** BigDecimal, positive, at most 10 integer and 2 fractional digits. Supported currencies EUR/USD/GBP, amounts compared as entered (no FX conversion). Every started 1000 requires a distinct approval, with the required count computed and persisted at creation.
- **Category/cost center:** reference data is populated by Flyway. Both IDs are required on submission; service validates their relationship. Only the cost center is stored; category is derived. Reference data is treated as immutable in the demo.
- **Identity and authorization:** two roles, in-memory users with BCrypt, session-cookie form login; CSRF enabled including login/logout, same-origin API proxy, HTTP-only session cookie and SameSite=Lax. Requesters create and see only their own applications; approvers see all but cannot create or decide their own IA. Backend is authoritative; UI hiding is a convenience. Identities come from the authenticated principal, never the body. Public endpoints: login/CSRF and basic health. Local HTTP; set COOKIE_SECURE=true behind HTTPS in real deployment. Credentials are documented demo-only defaults; do not expose this service publicly.
- **Finality:** PENDING moves to APPROVED upon enough distinct approvals, or REJECTED after any rejection. One immutable decision per approver/application; no decisions after terminal state. No edits, withdrawals, re-opening or approval assignment. If required approvers exceed the demo population, application remains pending; production needs assignment/capacity management.
- **Concurrency:** transactional decision processing uses a pessimistic write lock on the IA row. The second concurrent request sees the committed state, and the unique DB constraint independently protects one decision per actor. No need for optimistic conflict retries in this small workflow. Concurrent order is whichever obtains the lock first.
- **Event:** publish immutable FinalizedEvent only at transition; @TransactionalEventListener handles it after successful commit. A log listener demonstrates the integration boundary. No broker, durable event queue, retry or exactly-once guarantee across crashes. A transactional outbox with retry/idempotent consumer is the production extension.
- **Persistence:** PostgreSQL, JPA, Flyway; validate instead of auto-generate schema. Explicit DTO responses; no entity serialization. Stable paging; no list history, reducing payload. Current mapping does extra reference/count queries per list item, acceptable at small page size; use aggregate projection or joined fetch if needed.
- **Observability:** Spring Boot Actuator health; final transition structured key/value log. Avoid logging titles, descriptions, comments, passwords or tokens.

## Known limitations and improvements

No external identity provider, role admin, approver assignment, durable notifications, production TLS/reverse proxy configuration, audit export, frontend end-to-end automation or OpenAPI generator. API contract is documented here. Demo credential management is local only. Frontend and backend are version-pinned at the direct dependency level; keep the supplied package-lock.json and use npm ci, and review dependency updates.

## AI usage

ChatGPT assisted with architecture, implementation, testing,
documentation and troubleshooting. The implementation was
developed through incremental Git commits, with local build,
test and deployment verification performed on Windows.

## References

Spring Security CSRF: https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html
Spring Data JPA locking: https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html
Spring Framework transaction-bound events: https://docs.spring.io/spring-framework/reference/data-access/transaction/event.html
