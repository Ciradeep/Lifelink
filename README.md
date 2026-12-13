# LifeLink - Blood Donor Finder

Hospitals raise blood requests. Compatible donors nearby get a live alert and
accept or decline. The hospital sees responses instantly.

A full-stack placement project built one phase at a time: architecture and
schema first, then auth, core features, live alerts, the frontend, a
security hardening pass, tests, and finally Docker/CI/deployment - see
[Project phases](#project-phases) below for the whole build log.

## Features

- **Donor**: register, edit profile, toggle availability, view live and
  pending alerts, accept/decline, see response history.
- **Hospital**: register, raise a blood request (blood group, units, radius,
  expiry), watch responses arrive live, close a request as fulfilled or
  cancelled.
- **Admin**: approve/block hospitals, view platform stats. The only way an
  admin account is created is seeding it from environment variables at
  startup - there is no admin registration endpoint, by design.
- **Matching**: exact ABO/Rh compatibility table, Haversine distance within a
  configurable radius (default 10 km), excludes unavailable donors and those
  who donated in the last 120 days (configurable).
- **Live delivery**: WebSocket (STOMP/SockJS) push for new alerts and
  responses, with every alert/response persisted first - an offline donor
  still sees their pending alert at next login. The WebSocket push only
  reaches a donor with the site open in a browser tab; optionally (off by
  default, `MAIL_ENABLED=true`) also emails the donor so they're reached even
  when the site isn't open - sent asynchronously and best-effort, so a mail
  failure never affects matching or the in-app alert itself.
- **Privacy rule**: a donor's phone number is only ever included in a
  hospital-facing response once that donor has accepted that specific
  request.

## Tech stack

Java 21 - Spring Boot 3 (Web, Security, Data JPA, WebSocket, Validation) -
MySQL 8 + Flyway - JWT access tokens + rotating HttpOnly refresh tokens -
JUnit 5 + Mockito + AssertJ - Testcontainers - springdoc-openapi/Swagger -
vanilla HTML/CSS/JS frontend (served by the same Spring Boot app) - Docker +
docker-compose - GitHub Actions CI.

## Architecture

```mermaid
flowchart TB
    Browser["Browser<br/>(HTML/CSS/JS, served by the app itself)"]

    subgraph App["Spring Boot application"]
        Security["Security filter chain<br/>(JWT access token + role checks)"]
        Controllers["Controllers"]
        Services["Services<br/>(matching, requests, alerts, responses)"]
        Repos["Spring Data JPA repositories"]
        WS["STOMP broker<br/>(authenticated WebSocket)"]
    end

    DB[("MySQL<br/>(Flyway-versioned schema)")]

    Browser -- "REST, JWT bearer + refresh cookie" --> Security
    Browser <-. "STOMP over SockJS" .-> WS
    Security --> Controllers --> Services --> Repos --> DB
    WS -. "live push, alerts/responses already persisted" .-> Services
```

Single deployable JAR, package-by-feature (`donor/`, `hospital/`, `request/`,
`alert/`, `response/`, `matching/`, `admin/`, `security/`...) rather than
package-by-layer - see [docs/phase1-architecture.md](docs/phase1-architecture.md)
for the full schema, API list, and the reasoning behind each architectural
decision (why a monolith, why matching is computed on request rather than
pre-materialized, why Flyway over `ddl-auto`, and so on).

## Screenshots

| | |
|---|---|
| ![Login](docs/screenshots/01-login.jpg) Login / register | ![Donor dashboard](docs/screenshots/02-donor-dashboard.jpg) Donor dashboard |
| ![Hospital dashboard](docs/screenshots/03-hospital-dashboard.jpg) Hospital dashboard | ![Raising a request](docs/screenshots/04-hospital-raise-request.jpg) Raising a blood request |
| ![Donor alert](docs/screenshots/05-donor-alert.jpg) Live alert reaching the donor | ![Donor accepted](docs/screenshots/06-donor-accepted.jpg) Donor's response history after accepting |
| ![Hospital sees the response](docs/screenshots/07-hospital-responses.jpg) Hospital sees the response live, phone revealed | ![Admin dashboard](docs/screenshots/08-admin-dashboard.png) Admin: stats + hospital approval |
| ![Swagger UI](docs/screenshots/09-swagger-ui.jpg) API docs (Swagger/OpenAPI) | |

All captured from a real run of the app against its dev seed data - the full
request -> alert -> accept -> phone-reveal flow shown above is one continuous,
working trace through the system, not separately staged screens.

## Getting started

### Run with Docker (full stack, closest to production)

```powershell
cp .env.example .env
# edit .env with your own values first
docker compose up -d --build
```

Visit `http://localhost:8080`. See [docs/deployment-guide.md](docs/deployment-guide.md)
for taking this further to a public HTTPS URL on free hosting.

### Run locally for development

Needs a local MySQL - see [docs/local-mysql-setup.md](docs/local-mysql-setup.md)
if you don't have one. Then:

```powershell
$env:SPRING_PROFILES_ACTIVE="dev"
$env:DB_HOST="localhost"; $env:DB_PORT="3306"; $env:DB_NAME="lifelink_dev"
$env:DB_USERNAME="lifelink"; $env:DB_PASSWORD="lifelink"
$env:JWT_SECRET="dev-only-secret-key-please-change-1234567890"
$env:ADMIN_EMAIL="admin@lifelink.local"; $env:ADMIN_PASSWORD="AdminPass123!"
.\mvnw.cmd spring-boot:run
```

The `dev` profile also seeds sample donors and hospitals on startup (see
`DevDataSeeder`) - check the startup log for their credentials.

### API docs

With the app running: `http://localhost:8080/swagger-ui/index.html`.

## Testing

```powershell
.\mvnw.cmd test
```

Runs 18 unit tests (compatibility matrix, Haversine distance, matching
filters - no Docker needed) plus 3 Testcontainers-backed integration tests
(full auth, access-control, and request/alert/response flows against a real
MySQL container - **needs Docker running locally**; GitHub Actions' hosted
runners have it by default, see `.github/workflows/ci.yml`).

## Security notes

JWT access tokens (15 min) + rotating refresh tokens in an HttpOnly/Secure
cookie, with logout revocation and reuse-detection (replaying a retired
refresh token revokes every session for that user). CSRF double-submit
cookie. BCrypt passwords. Ownership checks on every mutating endpoint.
Authenticated WebSocket. Restricted CORS. XSS-safe frontend (`textContent`,
never `innerHTML`, for anything user-supplied). Secrets only from environment
variables. **Not yet implemented: rate limiting** - called out explicitly
rather than silently skipped; see [docs/interview-qa.md](docs/interview-qa.md#19-what-security-work-did-the-phase-7-review-cover-and-whats-explicitly-still-missing).

## Project phases

1. Architecture, database schema, API list, folder structure
2. Project setup and JWT login
3. Donor, hospital and admin features
4. Requests, matching and responses
5. WebSocket alerts
6. Frontend
7. Refresh tokens and security review
8. Tests, Swagger and seed data
9. Docker, CI and deployment
10. This README, screenshots, resume bullets, interview Q&A

## More docs

- [docs/phase1-architecture.md](docs/phase1-architecture.md) - full schema, API list, design decisions
- [docs/local-mysql-setup.md](docs/local-mysql-setup.md) - local MySQL setup for dev
- [docs/deployment-guide.md](docs/deployment-guide.md) - researched free-hosting options and a step-by-step deploy path
- [docs/resume-bullets.md](docs/resume-bullets.md) - resume-ready bullet points for this project
- [docs/interview-qa.md](docs/interview-qa.md) - 20 interview questions and answers, written from the actual decisions made building this
