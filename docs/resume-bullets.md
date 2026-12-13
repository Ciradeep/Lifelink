# Resume bullets

Pick 3-4 depending on space - they're written to stand alone, so any subset works.

- Designed and built **LifeLink**, a full-stack blood-donor matching platform
  (Java 21, Spring Boot 3, MySQL, WebSocket) where hospitals raise blood
  requests and compatible nearby donors are alerted and can accept/decline in
  real time, using an exact ABO/Rh compatibility matrix and Haversine
  distance-based geo-matching with a configurable radius and donation-cooldown
  exclusion.
- Implemented a defense-in-depth auth system: short-lived JWT access tokens,
  rotating HttpOnly refresh tokens with SHA-256-hashed storage, CSRF
  double-submit protection, and reuse-detection that revokes every active
  session when a retired refresh token is replayed - verified end-to-end with
  curl-driven theft-scenario tests.
- Delivered authenticated, real-time alerts over WebSocket (STOMP/SockJS),
  with every alert and response persisted first so offline donors still see
  pending requests at their next login - diagnosed and fixed a subtle Spring
  message-header propagation bug that silently broke per-user delivery.
- Wrote 18+ unit tests and 3 Testcontainers-backed integration tests (real
  MySQL in Docker) covering compatibility logic, distance math, and complete
  auth/request/response flows; documented the full REST API with OpenAPI/
  Swagger.
- Containerized the app with a multi-stage Docker build and a full
  docker-compose stack (app + MySQL, health-check gated startup), and set up
  a GitHub Actions CI pipeline that runs the entire test suite - including
  the Dockerized integration tests - and builds the image on every push.
- Researched and documented a concrete, cost-free deployment path (Render +
  Oracle Cloud MySQL) to a public HTTPS URL, with sourced, dated notes on
  each free tier's real limits rather than assuming they hadn't changed.
