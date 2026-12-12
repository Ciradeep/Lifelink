# LifeLink — Phase 1: Architecture, Schema, API List, Folder Structure

## 1. Architecture

**Style:** Layered monolith (Controller → Service → Repository), single deployable Spring Boot
JAR serving both the REST/WebSocket API and the static frontend. A monolith is the right call
here — the domain is small, there's one team (you), and splitting into microservices would add
deployment/ops overhead with no real benefit for a placement project.

```
Browser (HTML/CSS/JS)
        |
        | REST (JWT) + WebSocket (STOMP over SockJS)
        v
+----------------------------------------------------+
|  Spring Boot App                                     |
|  Controller -> Service -> Repository (Spring Data JPA)|
|  Security: JWT filter chain, role-based access         |
|  WebSocket: STOMP broker for live alerts/responses     |
+----------------------------------------------------+
        |
        v
      MySQL (Flyway-versioned schema)
```

**Key decisions**

- **Single `users` table + role-specific tables** (`donors`, `hospitals`) instead of one giant
  table or full table-per-role inheritance. Keeps auth (email/password/role) in one place while
  letting donor- and hospital-only fields live where they belong. Admins only need the `users`
  row (no profile table).
- **Matching is computed on request, not pre-materialized.** When a hospital raises a request,
  the service queries eligible donors (blood group compatible, available, not in cooldown,
  within radius via Haversine) at that moment and creates `alerts` rows. No background job needed
  for the MVP.
- **WebSocket is for delivery, not source of truth.** Every alert/response is persisted first;
  the socket just pushes it live. If a donor is offline, the alert row still exists and shows up
  on next login — satisfies the "offline donors see pending alerts" rule without extra plumbing.
- **DTOs are hand-written, not generated.** For a project this size, MapStruct/AutoMapper adds a
  build-time dependency to explain in interviews for little savings. Manual mapping is explicit
  and easy to defend.
- **Flyway owns the schema.** No `ddl-auto: update` — every change is a reviewable, versioned SQL
  migration. This is a standard interview talking point and prevents silent schema drift.

## 2. Database Schema

All tables use `BIGINT AUTO_INCREMENT` primary keys and `created_at` / `updated_at`
(`DATETIME(6)`, UTC) audit columns unless noted. Engine: InnoDB, charset `utf8mb4`.

### `users`
Common identity/auth row for every actor (donor, hospital, admin).

| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| email | VARCHAR(255) | UNIQUE, NOT NULL |
| password_hash | VARCHAR(255) | NOT NULL (BCrypt) |
| role | VARCHAR(20) | NOT NULL — `DONOR`, `HOSPITAL`, `ADMIN` |
| enabled | BOOLEAN | NOT NULL DEFAULT TRUE (for future lock/disable) |
| created_at | DATETIME(6) | NOT NULL |
| updated_at | DATETIME(6) | NOT NULL |

Indexes: `UNIQUE (email)`, `INDEX (role)`.

### `donors`
1:1 extension of `users` for role=DONOR.

| Column | Type | Constraints |
|---|---|---|
| user_id | BIGINT | PK, FK → users.id |
| full_name | VARCHAR(120) | NOT NULL |
| phone | VARCHAR(20) | NOT NULL |
| blood_group | VARCHAR(3) | NOT NULL — `O+`,`O-`,`A+`,`A-`,`B+`,`B-`,`AB+`,`AB-` |
| latitude | DECIMAL(9,6) | NOT NULL |
| longitude | DECIMAL(9,6) | NOT NULL |
| available | BOOLEAN | NOT NULL DEFAULT TRUE |
| last_donation_date | DATE | NULL |

Indexes: `INDEX (blood_group, available)` — this is the hot path for matching (filter by group +
availability before distance math). `INDEX (latitude, longitude)` as a coarse pre-filter.

### `hospitals`
1:1 extension of `users` for role=HOSPITAL.

| Column | Type | Constraints |
|---|---|---|
| user_id | BIGINT | PK, FK → users.id |
| name | VARCHAR(150) | NOT NULL |
| address | VARCHAR(255) | NOT NULL |
| phone | VARCHAR(20) | NOT NULL |
| latitude | DECIMAL(9,6) | NOT NULL |
| longitude | DECIMAL(9,6) | NOT NULL |
| license_no | VARCHAR(50) | NOT NULL |
| approval_status | VARCHAR(20) | NOT NULL DEFAULT `PENDING` — `PENDING`,`APPROVED`,`BLOCKED` |

Index: `INDEX (approval_status)` (admin dashboard filters by this).

### `requests`
A blood request raised by an approved hospital.

| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| hospital_id | BIGINT | FK → hospitals.user_id, NOT NULL |
| blood_group | VARCHAR(3) | NOT NULL (recipient's group) |
| units_needed | INT | NOT NULL |
| radius_km | DECIMAL(5,2) | NOT NULL DEFAULT 10.00 |
| status | VARCHAR(20) | NOT NULL DEFAULT `OPEN` — `OPEN`,`FULFILLED`,`CANCELLED`,`EXPIRED` |
| notes | VARCHAR(500) | NULL |
| expires_at | DATETIME(6) | NOT NULL |
| created_at | DATETIME(6) | NOT NULL |
| updated_at | DATETIME(6) | NOT NULL |

Indexes: `INDEX (hospital_id)`, `INDEX (status)`, `INDEX (status, expires_at)` (used by the
scheduled job that flips OPEN → EXPIRED).

### `alerts`
One row per donor notified for a request — this is what powers "offline donors see pending
alerts at next login" and the donor's alert inbox.

| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| request_id | BIGINT | FK → requests.id, NOT NULL |
| donor_id | BIGINT | FK → donors.user_id, NOT NULL |
| delivered_live | BOOLEAN | NOT NULL DEFAULT FALSE (true if a socket push succeeded) |
| created_at | DATETIME(6) | NOT NULL |

Indexes: `UNIQUE (request_id, donor_id)` (never alert the same donor twice for one request),
`INDEX (donor_id, created_at)` (donor's alert feed, newest first).

### `responses`
A donor's accept/decline for a request they were alerted on.

| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| request_id | BIGINT | FK → requests.id, NOT NULL |
| donor_id | BIGINT | FK → donors.user_id, NOT NULL |
| decision | VARCHAR(10) | NOT NULL — `ACCEPTED`,`DECLINED` |
| responded_at | DATETIME(6) | NOT NULL |

Indexes: `UNIQUE (request_id, donor_id)` — enforces "one response per donor per request" at the
DB level, not just in service code. `INDEX (request_id)` for the hospital's live response list.

> Phone number rule ("show a donor's phone only to that request's hospital, after accept") needs
> no schema support — it's an **authorization/serialization** rule enforced in the service/DTO
> layer: the hospital-facing response DTO only includes `donor.phone` when a matching `ACCEPTED`
> row exists for that `(request_id, donor_id)`.

### `refresh_tokens` (added in Phase 7, noted now so the schema story is complete)

| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| user_id | BIGINT | FK → users.id, NOT NULL |
| token_hash | VARCHAR(255) | UNIQUE, NOT NULL (store a hash, never the raw token) |
| expires_at | DATETIME(6) | NOT NULL |
| revoked | BOOLEAN | NOT NULL DEFAULT FALSE |
| created_at | DATETIME(6) | NOT NULL |

Index: `INDEX (user_id, revoked)`.

## 3. REST API List (`/api/v1`)

All responses use a consistent envelope: success → the payload (or paginated `{content, page,
size, totalElements}`); failure → `{timestamp, status, error, message, path}`. Mutating admin/
hospital actions return `204 No Content` where there's nothing to give back.

**Auth** — public
- `POST /api/v1/auth/register/donor`
- `POST /api/v1/auth/register/hospital`
- `POST /api/v1/auth/login`

**Donor** — role DONOR
- `GET /api/v1/donors/me`
- `PUT /api/v1/donors/me`
- `PATCH /api/v1/donors/me/availability`
- `GET /api/v1/donors/me/alerts?status=&page=&size=`
- `POST /api/v1/alerts/{alertId}/respond` — body `{decision: ACCEPTED|DECLINED}`
- `GET /api/v1/donors/me/responses` (history)

**Hospital** — role HOSPITAL, approval_status=APPROVED enforced in service
- `GET /api/v1/hospitals/me`
- `PUT /api/v1/hospitals/me`
- `POST /api/v1/requests`
- `GET /api/v1/requests/{id}`
- `GET /api/v1/requests?status=&page=&size=` (hospital's own requests)
- `GET /api/v1/requests/{id}/responses`
- `PATCH /api/v1/requests/{id}/close` — body `{status: FULFILLED|CANCELLED}`

**Admin** — role ADMIN
- `GET /api/v1/admin/hospitals?status=PENDING&page=&size=`
- `PATCH /api/v1/admin/hospitals/{id}/approve`
- `PATCH /api/v1/admin/hospitals/{id}/block`
- `GET /api/v1/admin/stats` — counts: donors, hospitals, open requests, fulfilled today, etc.

**WebSocket** (STOMP over SockJS, endpoint `/ws`, JWT passed as a STOMP CONNECT header)
- Donor subscribes: `/user/queue/alerts` — receives new alert payloads live.
- Hospital subscribes: `/topic/requests/{requestId}.responses` — receives live accept/decline
  events for its own request (server checks the hospital owns `requestId` before allowing the
  subscription).

## 4. Project Folder Structure

Single Maven module, package-by-feature (not package-by-layer) — easier to navigate as the app
grows, and it's the structure most interviewers expect from a Spring Boot candidate.

```
lifelink/
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── .github/workflows/ci.yml
├── src/
│   ├── main/
│   │   ├── java/com/lifelink/
│   │   │   ├── LifeLinkApplication.java
│   │   │   ├── config/            SecurityConfig, WebSocketConfig, OpenApiConfig, CorsConfig
│   │   │   ├── common/            ApiError, GlobalExceptionHandler, PageResponse, exceptions
│   │   │   ├── security/          JwtService, JwtAuthFilter, CustomUserDetailsService, CustomUserDetails
│   │   │   ├── user/              User entity, Role enum, UserRepository
│   │   │   ├── donor/             Donor entity/repo/service/controller + dto/
│   │   │   ├── hospital/          Hospital entity/repo/service/controller + dto/
│   │   │   ├── request/           BloodRequest entity, RequestStatus enum, repo/service/controller + dto/
│   │   │   ├── alert/             Alert entity/repo/service
│   │   │   ├── response/          DonorResponse entity/repo/service
│   │   │   ├── matching/          CompatibilityService, DistanceService (Haversine), MatchingService
│   │   │   ├── admin/             AdminController, AdminService
│   │   │   └── websocket/         AlertPublisher, WebSocketEventListener
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-dev.yml
│   │       ├── application-prod.yml
│   │       ├── db/migration/      V1__init_schema.sql, V2__seed_dev_data.sql, ...
│   │       └── static/            index.html, donor.html, hospital.html, admin.html, css/, js/
│   └── test/
│       └── java/com/lifelink/     mirrors main/, + integration/ for Testcontainers tests
└── docs/
    └── phase1-architecture.md     (this file)
```

Git and the actual Maven project (`pom.xml`, `src/`) are created in **Phase 2**.
