# Deploying LifeLink to a free public HTTPS URL

This covers what's actually free right now (checked December 2026 - free tiers
change often, so re-check pricing pages before you commit to a provider), and
a step-by-step path using the combination that best fits LifeLink: Docker app
+ external MySQL.

## Why two separate providers

Free *app-hosting* platforms (Render, Railway, Fly.io, Koyeb) almost never
bundle a free, always-on MySQL database - the database add-ons they sell cost
money even when the app hosting itself is free. So the practical free setup
is: one provider runs the Docker container, a different provider runs MySQL.

LifeLink's frontend is static HTML/JS served *by* the same Spring Boot app
(Phase 6), so there's only one thing to deploy for the whole app - no separate
frontend hosting step.

## What's currently free (and the catches)

**App hosting - Render (recommended):**
- Free Web Service, deployed straight from your Dockerfile, no card required.
- 512 MB RAM. Spins down after 15 minutes idle; the next request wakes it
  back up, taking roughly a minute.
- One source reports Render cut free-tier bandwidth from 100 GB to 5 GB/month
  in April 2026 - fine for a placement-project demo, not for real traffic.
- Alternative: Railway. Builds from a Dockerfile too, but its "free" plan is
  now a small monthly usage credit (sources disagree on the exact amount -
  somewhere between $1-5/month) rather than an unlimited free tier, and
  services sleep after 5-10 minutes idle. Use it if you'd rather avoid Oracle's
  card requirement below and are fine with the credit running out.
- Fly.io and Koyeb: multiple sources report they now require a card or have
  pulled back their free tier as of early/late 2026. Not recommended here.

**Database - Oracle Cloud "Always Free" MySQL HeatWave (recommended):**
- A genuine standalone MySQL instance (not just MySQL-*compatible*), 50 GB
  storage + 50 GB backup storage, no stated end date (unlike a 30-day trial).
- **Requires a credit/debit card** for identity verification. Oracle states
  this is a temporary hold, not a real charge. If you don't want to hand over
  a card at all, see the Railway-only alternative below.
- One account per person; accounts left idle 30+ days risk suspension, so
  don't deploy this and then abandon it for a month.
- No SLA, community support only - expected for a free tier, fine for this
  project.
- Alternative if you want to avoid Oracle entirely: run MySQL as a second
  service on Railway, from the same monthly credit as the app. It will sleep
  with no traffic the same way the app does, which is an odd fit for a
  database but workable for a demo you don't need always-on.

## Recommended path: Render (app) + Oracle Always Free (MySQL)

### 1. Push to GitHub
Render deploys from a GitHub repo it can see, so commit and push this
project to GitHub first (public or private - Render supports both once you
grant it repo access).

### 2. Create the Oracle MySQL database
1. Sign up at Oracle Cloud's Always Free tier (requires the card mentioned
   above).
2. Create a **MySQL HeatWave DB System**, "Standalone" shape, on the Always
   Free shape. Set an admin username and a strong password - save both.
3. Under the DB system's networking settings, make sure it has a **public
   endpoint** reachable from outside Oracle's network, and open **inbound
   port 3306** on its associated Network Security Group / Security List
   (Oracle's console walks you through this under the DB system's
   "Networking" tab). Without this step Render's servers can't reach it.
4. Note the DB system's public hostname, the port (3306), and your chosen
   database name.
5. Build the JDBC URL you'll need in step 4 below:
   ```
   jdbc:mysql://<oracle-hostname>:3306/<db-name>?useSSL=true&requireSSL=true&serverTimezone=UTC
   ```
   (Oracle's MySQL requires SSL for external connections - `useSSL=true` is
   not optional here, unlike local dev.)

You do **not** need to run the Flyway migrations by hand - the app runs them
automatically on startup (Phase 2), so the first successful deploy creates
every table.

### 3. Create the Render Web Service
1. In Render, **New -> Web Service**, connect the GitHub repo.
2. Render auto-detects the `Dockerfile` at the repo root and picks
   "Docker" as the environment - leave that as is.
3. Pick an instance name now (e.g. `lifelink-api`) - Render's URL is
   predictable from it: `https://lifelink-api.onrender.com`. Knowing the URL
   up front lets you set `CORS_ALLOWED_ORIGINS` correctly on the first deploy
   instead of redeploying after the fact.
4. Instance type: **Free**.
5. Health Check Path: `/actuator/health` (the endpoint already exists from
   Phase 2 - this just tells Render's own platform to use it too).

### 4. Set environment variables on Render
Add these under the service's Environment tab:

| Key | Value |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DB_URL` | the JDBC URL you built in step 2.5 |
| `DB_USERNAME` | your Oracle MySQL admin username |
| `DB_PASSWORD` | your Oracle MySQL admin password |
| `JWT_SECRET` | a random string, 32+ characters (generate your own, don't reuse the dev one) |
| `JWT_ACCESS_EXPIRATION_MS` | `900000` |
| `JWT_REFRESH_EXPIRATION_MS` | `604800000` |
| `ADMIN_EMAIL` | the only admin account the app will ever seed - pick a real address you control |
| `ADMIN_PASSWORD` | a strong password |
| `CORS_ALLOWED_ORIGINS` | `https://lifelink-api.onrender.com` (your chosen service name from step 3.3) |

### 5. Deploy and verify
1. Trigger the first deploy. Render builds the Docker image from the
   Dockerfile (same one tested locally in Phase 9) and starts the container.
2. Watch the deploy logs for `Started LifeLinkApplication` and the Flyway
   migration lines (`Migrating schema ... to version ...`).
3. Visit `https://<your-service>.onrender.com/actuator/health` - expect
   `{"status":"UP"}`.
4. Visit `https://<your-service>.onrender.com/` - the frontend login page
   should load (same static files from Phase 6, now served over HTTPS).
5. Log in as the admin account you set in step 4 to confirm the database
   connection and seeding worked.

### What to expect day-to-day
- **Cold starts**: after 15 minutes with no traffic, Render spins the
  container down. The next request takes ~30-60 seconds while it restarts -
  normal for a free tier, not a bug.
- **No rate limiting yet**: still explicitly deferred (noted in the Phase 7
  security review) - fine for a placement-project demo with controlled
  traffic, but call this out if anyone asks about production-readiness.
- **CI**: the GitHub Actions workflow from this phase runs the full test
  suite (including the Testcontainers integration tests, which GitHub's
  hosted runners can run natively) and builds the Docker image on every
  push - it does not deploy anywhere automatically. Render's own GitHub
  integration handles redeploys on push to your default branch once you've
  connected the repo.

## Sources
Free-tier details above were checked against:
- [Where to host a Spring Boot app in 2026](https://dev.to/hpoyrazk/where-to-host-a-spring-boot-app-in-2026-and-how-long-it-takes-to-cold-start-m7h)
- [State of Free Hosting 2026](https://snapdeploy.dev/state-of-free-hosting)
- [Free Backend Hosting in 2026: 9 API Hosts Compared](https://snapdeploy.dev/blog/free-backend-hosting-2026-apis-servers)
- [Free backend hosting in 2026 (Gregale)](https://gregale.dev/articles/free-backend-hosting-tiers-compared)
- [Aiven: the MySQL free tier is retired](https://aiven.io/free-mysql-database)
- [Free MySQL Database Hosting: 8 Options Compared (2026)](https://fastero.com/blog/free-mysql-database)
- [Oracle Cloud Free Tier FAQ](https://www.oracle.com/cloud/free/faq/)

Several of these are secondary blog posts that disagree with each other on
exact numbers (Railway's credit amount, Koyeb's card requirement) - the
Oracle and Aiven links are the two primary sources among them. Re-verify on
the provider's own pricing page before you commit, since these tiers
change often.
