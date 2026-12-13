# LifeLink - 20 interview questions and answers

Written from the actual decisions made building this project, so you can
defend every one of them, not just recite the answer.

## 1. Why a monolith instead of microservices?

The domain is small (donors, hospitals, requests, alerts) and there's one
team. Microservices would add network calls, service discovery, and
distributed-transaction headaches for zero real benefit here - matching a
request to donors needs one consistent view of availability and location,
which is trivial in a single database and painful across services. A
monolith is also what most interviewers expect you to justify, not apologize
for, when the domain fits it.

## 2. Walk me through how blood compatibility matching works.

`CompatibilityService` holds an `EnumMap<BloodGroup, Set<BloodGroup>>` built
once at startup mapping each **recipient** group to the donor groups that can
give to it (e.g. `AB+` accepts all eight groups, `O-` only accepts `O-`).
Given a request's recipient group, `compatibleDonorGroups()` returns that set
directly - O(1) lookup, no runtime logic, and the table is exactly the
textbook ABO/Rh chart, so it's trivially reviewable against a reference and
unit-tested once per recipient group (9 tests total).

## 3. Why Haversine instead of a spatial database extension (e.g. MySQL's ST_Distance)?

Haversine is a pure function - no DB-specific syntax, testable in isolation
with no database at all, and portable if the project ever moved database
engines. For this data volume (a handful of donors per request after the
blood-group and availability filters already narrow it down), computing
distance in the JVM over a small candidate set is simpler to read, test, and
reason about than pushing geo-math into SQL. A spatial index would matter at
a scale this project doesn't have.

## 4. Why compute matches on request instead of pre-materializing them with a background job?

A pre-materialized "who's near whom" table goes stale the moment a donor
moves, toggles availability, or donates - keeping it fresh needs its own
invalidation logic, which is more moving parts than the problem needs.
Computing matches at request time against live donor state is simpler,
always correct, and fast enough because the filters (compatible group →
available → not in cooldown) are applied before the O(n) distance loop, not
after.

## 5. Explain the access token + refresh token split and why both exist.

Access tokens are short-lived (15 min), stateless JWTs carrying the user's
role - every request validates them with zero DB lookup, which is what makes
JWT auth fast. But a 15-minute token means re-logging in constantly, which is
bad UX, and a long-lived JWT you can't revoke is a liability if it leaks. The
refresh token solves both: it's long-lived (7 days) but stored server-side
(hashed) so it CAN be revoked, delivered only in an HttpOnly cookie so
JavaScript (and therefore XSS) can't read it, and used solely to mint new
access tokens - never to authorize API calls directly.

## 6. Tell me about the refresh-token reuse-detection bug you found and fixed.

`rotate()` detects a stolen, already-used refresh token being replayed and
responds by revoking every active session for that user - the standard
"theft implies compromise, kill everything" response. My first version threw
`InvalidRefreshTokenException` right after calling `revokeAllForUser()` as a
plain in-class call. Spring's default rollback-on-unchecked-exception then
silently undid the revocation within the same transaction - the "kill all
sessions" response was erased by the very exception that reported the theft.
I only caught it because I tested the *full* scenario (rotate, replay the
retired token, then try the freshly-rotated one too) instead of just the
happy path. The fix: inject the service into itself via a `@Lazy
RefreshTokenService self` constructor parameter so `self.revokeAllForUser()`
goes through Spring's AOP proxy, with that method annotated
`@Transactional(propagation = REQUIRES_NEW)` so it commits independently of
the caller's transaction.

## 7. Why store a hash of the refresh token instead of the raw value?

Same reason you never store a plaintext password: if the database leaks, a
raw refresh token is a live, long-lived credential an attacker can use
immediately. A SHA-256 hash lets the server verify a presented token
(hash it, compare) without ever holding a value worth stealing from the DB
itself.

## 8. Explain the CSRF protection and why it's needed here specifically.

Because the refresh token lives in a cookie, the browser attaches it
automatically to any request to that origin - including one triggered by a
malicious site the user has open in another tab. That's the CSRF risk a
pure-header JWT scheme doesn't have. The fix is the double-submit pattern:
a second, non-HttpOnly cookie carries a CSRF token that JavaScript reads and
sends back as a request header. A cross-site attacker can trigger the cookie
to be sent but can't read its value to replay it as a header (same-origin
policy blocks that), so the two have to match for the request to succeed.

## 9. Why HttpOnly, Secure, and SameSite=Strict on the refresh cookie specifically?

Three independent defenses for three different attack shapes: `HttpOnly`
stops JavaScript (and therefore XSS) from reading the token at all; `Secure`
stops it from ever being sent over plain HTTP, where a network observer could
capture it; `SameSite=Strict` stops the browser from attaching it to
cross-site requests in the first place, which is a stronger, earlier
defense than CSRF tokens alone and covers request types CSRF tokens don't
(like a plain `<img>` tag).

## 10. How is "show a donor's phone only to that request's hospital, after accept" actually enforced?

This needed no schema change - it's an authorization/serialization rule in
the service layer. The hospital-facing response DTO only populates
`donor.phone` when it finds a matching `ACCEPTED` row in `responses` for that
exact `(request_id, donor_id)` pair. Donors who were alerted but haven't
accepted, or declined, never have their phone number put into any DTO that
leaves the service - there's no "phone field, blanked out" risk, because the
field simply isn't set unless that check passes.

## 11. Walk me through WebSocket authentication and the bug you fixed there.

The client connects to a SockJS endpoint and sends the JWT as a STOMP
CONNECT frame header (not a cookie - WebSocket upgrade requests don't carry
auth headers the same way, so this project authenticates at the STOMP
protocol layer via a `ChannelInterceptor`). My first version read headers
with `StompHeaderAccessor.wrap(message)` and called `setUser()` on that
wrapper - which silently didn't stick, because `wrap()` doesn't share the
underlying message's mutable header map. Connections "succeeded" with no
error, but `convertAndSendToUser()` could never find the session, because the
user principal was never actually attached to it. The fix was
`MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class)`,
which gets the message's own accessor instead of a disconnected copy. I only
found this by building a scratch test page and checking delivery actually
arrived, not by reading the connection logs, which looked completely normal.

## 12. Why persist every alert and response before pushing it over the socket, instead of treating the socket as the source of truth?

Because WebSocket delivery is best-effort - if a donor is offline, there's no
connection to push to. Writing the `alerts` row first means the request
"happened" regardless of whether anyone was listening; the socket push is
purely a UX nicety for whoever's online right now. This is what makes "a
donor who was offline sees their pending alert at next login" nearly free -
it's just a query against the same table real-time delivery already uses.

## 13. How do you stop a donor from responding twice to the same request?

Two layers: a `UNIQUE(request_id, donor_id)` constraint on the `responses`
table, which is the actual guarantee, and a service-level check that returns
a clean 409 Conflict before even attempting the insert, so the UI gets a
proper error instead of a raw constraint-violation stack trace. The DB
constraint is what you'd point to in an interview as the real correctness
guarantee - the service check is purely for a better error message.

## 14. Why Flyway instead of Hibernate's `ddl-auto: update`?

`ddl-auto: update` infers schema changes from your entities, which means the
actual schema history lives nowhere - you can't review a diff of what
changed, roll back a bad migration, or know what state a given deployment's
database is in. Flyway migrations are plain, versioned, reviewable SQL files
that run in order and record exactly which ones a given database has
applied - standard practice, and a question interviewers specifically probe
because `ddl-auto: update` in production is a common junior mistake.

## 15. Explain the `@MapsId` relationship between `User` and `Donor`/`Hospital`.

`Donor` and `Hospital` each have their own table, but share their primary key
with `users.id` via `@MapsId` (and a `@OneToOne` back to `User`) rather than
JPA's table-per-class or single-table inheritance strategies. This keeps
auth concerns (email, password hash, role) in one place that's identical
regardless of role, while letting donor-only and hospital-only columns live
in their own tables without a wide table full of nullable columns, or the
extra-join overhead of a generic inheritance hierarchy. An admin needs no
profile table at all - it's just a `users` row with `role = ADMIN`.

## 16. Why a custom `PageResponse<T>` instead of returning Spring Data's `Page<T>` directly?

Spring's `Page` serializes with a lot of internal pageable metadata not
meant for API consumers (sort objects, pageable echoes) and its shape isn't
something you control if Spring Data's internals change. `PageResponse`
is a small DTO with exactly `{content, page, size, totalElements}` - a
stable, intentional contract for every paginated endpoint in the API, built
once and reused everywhere rather than redesigned per-endpoint.

## 17. Describe the exception-handling strategy.

A single `@RestControllerAdvice` (`GlobalExceptionHandler`) maps every domain
exception (not found, conflict, invalid refresh token, validation failures)
to one consistent `ApiError` envelope -
`{timestamp, status, error, message, path}` - so every failure from every
endpoint has the same shape. Controllers and services throw specific,
named exceptions (`DonorNotFoundException`, `DuplicateResponseException`,
etc.) rather than generic ones or raw HTTP status codes scattered through
business logic, which keeps the "what went wrong" decision in the exception
type and the "how to report it" decision in one place.

## 18. Why Testcontainers instead of mocking the database for integration tests, and what's the "singleton container" pattern?

Mocking the database in an integration test only proves your mocks behave
the way you assumed the database would - it doesn't catch a wrong SQL type,
a missing index that changes query semantics, or a Flyway migration that
doesn't actually apply cleanly. Testcontainers runs a real MySQL in Docker,
so integration tests exercise the real driver, real constraints, and the
real migrations. The "singleton container" pattern - one `static` container
field in a shared abstract base test class - starts MySQL once for the whole
test run instead of once per test class, which is the difference between a
few seconds of container startup and minutes of it.

## 19. What security work did the Phase 7 review cover, and what's explicitly still missing?

Covered: BCrypt password hashing, ownership checks on every mutating
endpoint (a donor can only edit their own profile, a hospital only its own
requests), authenticated WebSocket connections, restricted CORS (explicit
allowed origins, not `*`), an XSS-safe frontend (everything rendered via
`textContent`/DOM APIs, never `innerHTML` with user input - verified by
registering a hospital literally named `<script>alert(1)</script>` and
confirming it renders as inert text), and secrets only ever coming from
environment variables, never hardcoded. Explicitly **not** done:
rate limiting - called out honestly in both the Phase 7 review and this
project's docs, rather than silently skipped, because a placement project
should be upfront about scope boundaries instead of implying production-
readiness it doesn't have.

## 20. How did you approach deployment given the constraint of using only free hosting, and what would change for real traffic?

Researched current (not assumed-from-memory) free-tier terms, since they
change often and several providers disagree with each other in secondhand
sources - see `docs/deployment-guide.md` for the dated findings and sources.
Landed on two separate providers (Render for the Dockerized app, Oracle
Cloud's Always Free MySQL for the database) because free app-hosting tiers
essentially never bundle a persistent free database. For real traffic, the
first things to change are: add rate limiting (explicitly deferred, see
above), move off a sleep-after-idle free tier so cold starts don't hit real
users, and add a CDN/cache in front of the static frontend assets - none of
which the current architecture would need to be rebuilt to support, since
the app and its static assets are already served from the same artifact.
