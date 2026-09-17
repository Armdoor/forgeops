# ForgeOps - Hands-On Implementation Playbook

**Purpose:** Build ForgeOps from an empty folder to a deployed, production-style full-stack system without giving you the application source code.

This is not a programming tutorial. It assumes you already know how to code. It tells you **what to install, what to create, what to wire together, what to test, and what “done” looks like at each stage**.

> Core rule: do not add a technology because it looks impressive. Add it only when the previous version works and the next technology solves a specific engineering problem.

---

## What you are building

ForgeOps is a developer platform that:

1. knows which services your team owns,
2. records deployments from GitHub,
3. collects application metrics, logs, and traces,
4. detects production incidents,
5. correlates failures with deployments and telemetry,
6. shows the evidence in a real-time dashboard,
7. optionally runs an evidence-bounded AI root-cause analysis.

Your demo application, **ShopLab**, exists only to generate realistic traffic, deployments, and failures for ForgeOps to observe.

### Final system at a glance

```text
Browser / Next.js
       |
       v
ForgeOps API (Spring Boot)
       |
       +--> PostgreSQL     product data, users, incidents, deployments
       +--> Redis          cache, rate limits, short-lived live state
       +--> Kafka          asynchronous domain events
       |
       +--> GitHub         deployment / push / PR webhooks
       |
       +--> Observability stack
              Prometheus  metrics
              Loki        logs
              Tempo       traces
              Grafana     inspection
              OTel        collection/instrumentation
       |
       +--> AI RCA service

ShopLab services ---> OpenTelemetry ---> observability stack ---> ForgeOps
```

---

# Week 0 - Machine setup and repository skeleton

## Software to install

The instructions below assume macOS / Apple Silicon. If a tool is already installed, keep it.

| Tool | Why you need it | Recommended install |
|---|---|---|
| **Homebrew** | Package manager | Install from brew.sh if missing |
| **Git** | Version control | `brew install git` |
| **Java 21** | Main backend runtime | `brew install openjdk@21` |
| **Maven** | Spring Boot builds | `brew install maven` |
| **Node.js 24 LTS** | Next.js frontend | `brew install node@24` or use `nvm` |
| **Docker Desktop** | Runs infrastructure locally | `brew install --cask docker` |
| **DBeaver** | Inspect PostgreSQL | `brew install --cask dbeaver-community` |
| **IntelliJ IDEA Community** | Java/Spring development | `brew install --cask intellij-idea-ce` |
| **VS Code** | Frontend/config work | `brew install --cask visual-studio-code` |
| **HTTP client** | Test APIs | Bruno/Postman/Insomnia |
| **jq** | Inspect JSON from terminal | `brew install jq` |

Current Spring Boot 4.1.x supports Java 17-26; Java 21 is a good LTS target for this project. Node 24 is the current LTS line as of September 2026.

### Sanity check

```bash
java -version
mvn -version
node --version
npm --version
docker --version
docker compose version
git --version
```

Start Docker Desktop once and verify:

```bash
docker run --rm hello-world
```

Do **not** continue until this works.

---

## Create the repository

```bash
mkdir forgeops
cd forgeops
git init
```

Start with this structure:

```text
forgeops/
|-- apps/
|   |-- web/                 # Next.js dashboard
|   `-- api/                 # Spring Boot ForgeOps API
|-- services/
|   `-- rca-worker/          # added much later
|-- shoplab/                 # demo system to monitor
|-- infra/
|   |-- local/               # Docker Compose + local configs
|   |-- observability/       # Prometheus/Grafana/Loki/Tempo/OTel
|   `-- terraform/           # added near the end
|-- docs/
|   |-- architecture/
|   |-- adr/
|   `-- runbooks/
|-- scripts/
|-- .github/workflows/
|-- .env.example
|-- Makefile                 # optional convenience commands
`-- README.md
```

### Create your first docs now

Create:

```text
docs/architecture/overview.md
docs/adr/0001-monorepo.md
```

In the ADR, record one decision only:

> ForgeOps will use a monorepo while the project is being developed by one person because cross-service changes are easier to coordinate and operate locally.

This gets you used to documenting engineering decisions while they are fresh.

### Week 0 exit test

You are done when:

- all tools above run from the terminal,
- Docker can run a container,
- the repository exists on GitHub,
- the folder structure is committed,
- there are no secrets in Git.

Suggested commit:

```text
chore: initialize ForgeOps monorepo and local development structure
```

---

# Week 1 - Spring Boot API + PostgreSQL

**Goal:** Build the smallest useful backend slice: create and view monitored services.

Do not build authentication, Kafka, Redis, AI, or observability yet.

## 1. Generate the Spring Boot application

Use Spring Initializr and create `apps/api`.

Choose:

```text
Project: Maven
Language: Java
Spring Boot: current stable 4.1.x
Java: 21
Packaging: Jar
```

Dependencies:

```text
Spring Web
Spring Data JPA
PostgreSQL Driver
Validation
Flyway Migration
Spring Boot Actuator
```

You do **not** need Spring Security this week.

### First run

From `apps/api`:

```bash
./mvnw spring-boot:run
```

Verify the app starts before adding anything.

---

## 2. Start PostgreSQL in Docker

Create:

```text
infra/local/docker-compose.yml
```

For week 1, the Compose file needs only PostgreSQL.

Use a named volume so your database survives container restarts.

Use environment variables for:

```text
POSTGRES_DB=forgeops
POSTGRES_USER=forgeops
POSTGRES_PASSWORD=local_only_password
```

Expose PostgreSQL on localhost `5432`.

Start it:

```bash
cd infra/local
docker compose up -d postgres
docker compose ps
```

Verify from DBeaver or `psql`.

### Do not install PostgreSQL directly on your Mac

The point is to make the development environment reproducible.

---

## 3. Configure the API to use Postgres

Create separate Spring configuration for local development.

Recommended files:

```text
apps/api/src/main/resources/
|-- application.yml
`-- application-local.yml
```

Put credentials behind environment variables rather than hard-coding them.

Your local environment should supply values such as:

```text
DB_URL
DB_USERNAME
DB_PASSWORD
```

Run Spring with a `local` profile.

### Verify the connection

A clean startup should show:

- datasource initialized,
- Flyway connected,
- no authentication/network error,
- no schema generated automatically by Hibernate.

Set Hibernate schema management to **validate**, not create/update. Flyway should own schema changes.

---

## 4. Create the first database migration

Create:

```text
apps/api/src/main/resources/db/migration/V1__create_services.sql
```

Design a `services` table with fields roughly equivalent to:

```text
id
name
slug
description
environment
status
created_at
updated_at
```

Use a UUID or another deliberate primary-key strategy.

Add constraints where appropriate:

- `name` not null,
- `slug` not null,
- unique `slug`,
- controlled values for environment/status if you choose database constraints.

Run the application and inspect the schema in DBeaver.

---

## 5. Implement one vertical slice

Create packages by responsibility, not one giant folder.

```text
apps/api/src/main/java/.../forgeops/
|-- servicecatalog/
|   |-- api/
|   |-- application/
|   |-- domain/
|   `-- persistence/
|-- shared/
`-- ForgeOpsApplication.java
```

For the first feature, implement only:

```text
POST /api/services
GET  /api/services
GET  /api/services/{id}
```

You should create:

```text
request DTO
response DTO
controller
application/service layer
repository
JPA entity
mapping between entity and API model
validation
error handling
```

Do not expose the JPA entity directly from the controller.

### Expected behavior

Test manually with your HTTP client:

```text
valid create       -> 201
invalid name       -> 400
list               -> 200
existing ID        -> 200
unknown ID         -> 404
```

---

## 6. Add backend tests immediately

At minimum:

```text
service-layer unit tests
controller/API tests
repository integration test
```

For now, you may use a real PostgreSQL container through Testcontainers rather than H2. That avoids testing behavior against a database you do not actually use.

If Testcontainers feels like too much on day one, postpone it until week 2, but do not build a large codebase with zero integration tests.

---

## Week 1 output

By the end of week 1:

```text
Docker Postgres
      ^
      |
Spring Boot API
      |
      +-- create monitored service
      +-- list services
      +-- get service
```

You should be able to delete your local database volume, restart it, run the API, and have Flyway recreate the schema automatically.

### Week 1 exit test

- `docker compose up -d postgres` works from a clean state.
- API starts with one command.
- migrations run automatically.
- API CRUD slice persists real data.
- bad requests return clean JSON errors.
- tests run with `./mvnw test`.
- you can explain controller -> application/service -> repository -> PostgreSQL.

Suggested commits:

```text
feat(api): create monitored service catalog
feat(db): add Flyway migrations for service catalog
 test(api): add service catalog tests
```

---

# Week 2 - Next.js dashboard and real full-stack flow

**Goal:** See your backend data in a professional dashboard.

## 1. Create the frontend

From `apps/`:

```bash
npx create-next-app@latest web
```

Choose:

```text
TypeScript: yes
ESLint: yes
Tailwind CSS: yes
App Router: yes
src directory: yes
```

Use Node 24 LTS.

### Suggested frontend structure

```text
apps/web/src/
|-- app/
|   |-- services/
|   |-- incidents/
|   |-- deployments/
|   `-- settings/
|-- components/
|   |-- layout/
|   |-- service/
|   `-- ui/
|-- lib/
|   |-- api/
|   `-- types/
`-- hooks/
```

Do not build every screen. Only build **Services** first.

---

## 2. Connect browser -> API

Create one API client module that owns:

```text
API base URL
headers
JSON parsing
error normalization
```

Use an environment variable such as:

```text
NEXT_PUBLIC_API_URL=http://localhost:8080
```

Configure CORS intentionally on Spring Boot for your local frontend origin.

Do not solve CORS with `*` and forget about it.

---

## 3. Build the Services page

The page should support:

- list services,
- create a service,
- click into service detail,
- loading state,
- empty state,
- API error state,
- validation error state.

Your goal is not visual perfection yet. Your goal is a clean end-to-end request path:

```text
Form
 -> Next.js
 -> HTTP POST
 -> Spring controller
 -> validation
 -> application layer
 -> JPA
 -> PostgreSQL
 -> response
 -> UI refresh
```

Open DevTools Network tab and inspect it.

---

## 4. Introduce a frontend server-state library only if useful

For a dashboard with repeated fetching/mutations, TanStack Query is a reasonable choice.

Use it for:

```text
fetch services
fetch service detail
create service mutation
cache invalidation
loading/error states
```

Do not use global state for data that already lives on the server.

---

## 5. Containerize nothing yet except Postgres

Run the API and frontend natively while developing. Containerize your applications after you understand their local behavior.

### Week 2 exit test

- browser can create a service,
- refresh does not lose data,
- failed API requests display useful UI state,
- frontend has no duplicated API URLs scattered across components,
- the browser Network tab clearly shows correct HTTP status codes,
- backend still passes tests.

Suggested commit:

```text
feat(web): add monitored services dashboard
```

---

# Week 3 - Authentication, organizations, and RBAC

**Goal:** Turn the project from a toy dashboard into multi-user SaaS.

## 1. Decide the identity model before coding

Use these core entities:

```text
User
Organization
Membership
Service
```

Relationship:

```text
User --- Membership --- Organization --- Service
```

A user can belong to multiple organizations.

Roles:

```text
OWNER
ADMIN
ENGINEER
VIEWER
```

Do not put a single `role` column directly on `users`; the role belongs to the membership.

---

## 2. Add database migrations

Create migrations for:

```text
users
organizations
memberships
```

Then add `organization_id` to `services`.

Every product table you later add should be deliberately scoped to an organization where appropriate.

---

## 3. Add Spring Security

Add the Spring Security dependency.

First milestone:

```text
unauthenticated API request -> 401
```

Second milestone:

```text
authenticated request -> known user principal
```

Third milestone:

```text
user can access only organizations they belong to
```

Fourth milestone:

```text
viewer cannot perform admin operation -> 403
```

For the project, choose one authentication approach and keep it understandable. A hosted identity provider is acceptable, or you can implement session/JWT-based authentication yourself. The important part is **server-side authorization**, not building a password system for its own sake.

---

## 4. Add tenant isolation tests

Create two organizations in tests:

```text
Org A -> User A -> Service A
Org B -> User B -> Service B
```

Verify User A cannot:

```text
GET Service B
UPDATE Service B
DELETE Service B
```

This is one of the most valuable tests in the whole project.

---

## 5. Add frontend auth states

You need:

```text
signed-out state
sign-in flow
current organization
role-aware controls
403 UI
```

Do not rely on hidden buttons for security. Hidden buttons improve UX; backend authorization provides security.

### Week 3 exit test

- two users can sign in independently,
- membership determines access,
- cross-tenant access is denied in integration tests,
- `VIEWER` cannot mutate protected resources,
- the frontend handles 401 vs 403 differently.

Suggested commit:

```text
feat(auth): add organizations, memberships and role-based authorization
```

---

# Week 4 - Build ShopLab, the application ForgeOps will monitor

**Goal:** Create a small system that can fail in controlled, realistic ways.

Do not make ShopLab a second huge portfolio project.

## ShopLab architecture

Build three small Spring Boot services:

```text
shoplab/
|-- gateway/
|-- order-service/
`-- payment-service/
```

Use a simple request path:

```text
Client
  -> Gateway
  -> Order Service
  -> Payment Service
```

You do not need a polished ShopLab frontend. A tiny page or an API script that sends checkout requests is enough.

---

## 1. Give every service an identity

Each service needs consistent metadata:

```text
service.name
environment
version / commit SHA
```

Use environment variables so you can change values without rebuilding code.

---

## 2. Implement one happy-path transaction

A checkout should:

1. enter through gateway,
2. create/validate an order,
3. call payment service,
4. return success.

Keep the business logic intentionally simple.

---

## 3. Add development-only failure controls

Create safe, local-only ways to simulate:

```text
payment returns 500
payment latency = 3 seconds
random error percentage
order DB call becomes slow
payment service unavailable
```

The controls must be impossible to enable accidentally in production.

Good options:

- environment flags,
- a development-only internal endpoint,
- a profile enabled only under `local`.

Do not add “chaos engineering” infrastructure yet. You just need deterministic failures.

---

## 4. Add a traffic generator

Create a script under:

```text
scripts/load/
```

It should continuously send legitimate ShopLab requests at a modest rate.

You need this later because an observability system is boring when nothing is happening.

### Week 4 exit test

- normal checkouts succeed repeatedly,
- you can force payment 500 errors,
- you can force latency,
- turning the fault off restores normal behavior,
- logs clearly identify which service failed.

Suggested commit:

```text
feat(shoplab): add instrumentable checkout demo system and failure controls
```

---

# Week 5 - Metrics, logs, and Grafana

**Goal:** Diagnose a ShopLab failure manually before ForgeOps does it automatically.

## Software/infrastructure added this week

Run via Docker Compose:

```text
Prometheus
Grafana
Loki
Promtail or OpenTelemetry Collector for log shipping
```

You do not need to install these directly on macOS.

Extend:

```text
infra/local/docker-compose.yml
```

Create configuration under:

```text
infra/observability/
|-- prometheus/
|-- grafana/
`-- loki/
```

---

## 1. Expose application metrics

For Spring Boot services, use Actuator/Micrometer.

Expose only the endpoints you actually need locally.

Confirm Prometheus can scrape each ShopLab service.

Your minimum useful metrics:

```text
HTTP request count
HTTP error count
request latency
JVM memory
JVM CPU/process usage
DB connection-pool usage if applicable
```

Do not create 50 custom metrics.

---

## 2. Use structured logs

Every request log should allow you to answer:

```text
which service?
which environment?
which request/correlation ID?
what route?
what status?
what error type?
when?
```

Prefer structured JSON in the pipeline even if you use readable local console output during development.

Never put:

```text
passwords
tokens
API keys
full payment information
sensitive user data
```

in logs.

---

## 3. Create one useful Grafana dashboard

Dashboard panels:

```text
request rate
5xx rate
p95 latency
service status
JVM memory
```

Then trigger payment failures.

You should visually see:

```text
normal traffic
 -> deployment/fault point
 -> error spike
 -> recovery
```

---

## 4. Learn to diagnose manually

Before writing automated incident detection, answer manually:

1. Which service is unhealthy?
2. When did the error rate increase?
3. Is it errors, latency, or both?
4. What do logs say during that interval?
5. Did upstream services also fail?

Write the workflow in:

```text
docs/runbooks/shoplab-payment-failure.md
```

### Week 5 exit test

- Prometheus lists ShopLab targets as UP,
- Grafana shows live request/error/latency metrics,
- logs are searchable by service and correlation ID,
- you can induce a failure and diagnose it without reading application source code.

Suggested commit:

```text
feat(observability): add metrics, structured logs and local Grafana stack
```

---

# Week 6 - Distributed tracing with OpenTelemetry

**Goal:** Follow one checkout across multiple services.

## Infrastructure added

Add to Docker Compose:

```text
OpenTelemetry Collector
Tempo
```

Directory:

```text
infra/observability/
|-- otel-collector/
`-- tempo/
```

OpenTelemetry currently recommends the Java agent as the default zero-code option for broad Spring Boot instrumentation. Start there; add manual instrumentation later only where it improves the product.

---

## 1. Instrument ShopLab

Attach the OpenTelemetry Java agent to each ShopLab JVM.

Configure via environment variables:

```text
OTEL_SERVICE_NAME
OTEL_EXPORTER_OTLP_ENDPOINT
OTEL_RESOURCE_ATTRIBUTES
```

Send telemetry to the Collector, not directly from every application to every backend.

Target path:

```text
ShopLab service
    -> OTLP
OTel Collector
    -> Tempo
```

---

## 2. Verify context propagation

Make one checkout request.

In Tempo/Grafana, you want a single trace with spans similar to:

```text
gateway
  order-service
    payment-service
```

If you see three unrelated traces, propagation is broken.

---

## 3. Tie logs to traces

Arrange for logs to include trace/span identifiers.

Your debugging workflow should become:

```text
Grafana error metric
 -> relevant time window
 -> matching log
 -> trace ID
 -> distributed trace
 -> slow/failing span
```

That is the workflow ForgeOps will later automate.

### Week 6 exit test

- one checkout produces one cross-service trace,
- a forced slow payment is visibly the slow span,
- a 500 error is attached to the relevant span,
- logs can be related back to a trace.

Suggested commit:

```text
feat(tracing): instrument ShopLab with OpenTelemetry and Tempo
```

---

# Week 7 - Incidents and deterministic detection in ForgeOps

**Goal:** ForgeOps should automatically turn telemetry symptoms into an incident.

Do **not** add AI yet.

## 1. Add incident tables

Create Flyway migrations for:

```text
incidents
incident_events
```

Incident fields should support at least:

```text
organization
service
title
severity
status
started_at
resolved_at
detection_rule
deduplication_key
summary
```

Incident state machine:

```text
OPEN -> ACKNOWLEDGED -> RESOLVED
```

Keep the transitions explicit.

---

## 2. Add a metric-query boundary

ForgeOps needs a component that can ask Prometheus questions.

Do not scatter Prometheus HTTP calls across controllers.

Create a boundary such as:

```text
TelemetryQueryService
```

Responsibilities:

```text
query error rate
query latency
query request volume
translate backend response into your domain model
handle timeout/failure cleanly
```

---

## 3. Implement one detection rule

Start simple and deterministic:

```text
IF request volume is meaningful
AND 5xx error rate > threshold
FOR several consecutive evaluations
THEN create/update incident
```

The exact threshold matters less than avoiding obvious false positives.

Do not open a new incident every poll.

Use a stable deduplication key such as:

```text
organization + service + environment + rule
```

---

## 4. Add recovery behavior

When metrics return to healthy range for long enough:

```text
append recovery timeline event
mark incident resolved
set resolved_at
```

Store timeline events, not just the final status.

---

## 5. Add incident UI

Create:

```text
/incidents
/incidents/[id]
```

Show:

```text
severity
status
service
start time
metric evidence
timeline
resolution state
```

### Week 7 exit test

With traffic generator running:

1. ShopLab healthy -> no incident.
2. Enable payment 500 fault.
3. Metrics cross threshold.
4. ForgeOps opens exactly one incident.
5. Dashboard shows it.
6. Disable fault.
7. ForgeOps resolves that incident.

Suggested commit:

```text
feat(incidents): detect and manage incidents from Prometheus signals
```

---

# Week 8 - GitHub integration and deployment correlation

**Goal:** ForgeOps knows when code was deployed and can display “failure started 40 seconds after deployment X.”

## 1. Create a GitHub App

Use a GitHub App rather than a long-lived personal token.

For local development, expose your webhook endpoint with a secure tunnel such as Cloudflare Tunnel or ngrok.

Subscribe only to the events you need initially.

Suggested starting events:

```text
deployment
deployment_status
push
```

Later you can add pull request metadata.

---

## 2. Add a webhook ingress endpoint

Create a dedicated boundary in the API:

```text
/integrations/github/webhook
```

The handler should be responsible for:

```text
read raw body
validate GitHub signature
identify event type
extract delivery ID
reject malformed requests
store/queue accepted delivery
return quickly
```

GitHub signs webhook deliveries using the webhook secret and `X-Hub-Signature-256`; validate the signature before processing business logic.

Never hard-code the webhook secret.

---

## 3. Deduplicate deliveries

Persist the GitHub delivery ID.

If the same delivery arrives again:

```text
recognize it
return success safely
do not duplicate a deployment
```

This is your first explicit idempotency feature.

---

## 4. Add deployment records

Create a migration for `deployments`.

Store useful fields such as:

```text
service
repository
environment
commit_sha
branch
actor
status
started_at
completed_at
external URL
```

Create a service -> repository mapping in ForgeOps settings.

---

## 5. Correlate deployments to incidents

When an incident opens, query for recent deployments affecting the same service/environment.

Start with a transparent rule:

```text
recent deployment within N minutes before incident start
```

Do not call it “root cause.” Call it a **correlated deployment** or **candidate deployment**.

### Week 8 exit test

- GitHub webhook signature validation is mandatory,
- replaying one webhook does not create duplicates,
- a deployment appears on the service page,
- an incident can show a recent deployment in its evidence section,
- ForgeOps remains usable if GitHub is temporarily unavailable.

Suggested commit:

```text
feat(github): ingest and correlate deployment events
```

---

# Week 9 - Kafka: make the heavy work asynchronous

**Goal:** Introduce Kafka only now, after synchronous workflows already work.

## Why Kafka enters here

Your webhook request should not eventually do all of this inline:

```text
verify webhook
store deployment
query telemetry
recalculate correlations
update incident
run AI analysis
notify UI
```

Kafka separates fast ingestion from slower downstream processing.

## 1. Add Kafka to Docker Compose

Use the official Apache Kafka Docker image.

The current Apache quickstart supports running Kafka directly in Docker; as of September 2026 the official quickstart shows Kafka 4.3.1 and requires Java 17+ for local JVM use.

Keep local topology simple:

```text
single Kafka broker
no production cluster simulation
```

Verify it starts before touching application code.

---

## 2. Define events before producers/consumers

Create documentation under:

```text
docs/events/
```

Start with:

```text
DeploymentRecorded
IncidentOpened
IncidentResolved
```

For every event define:

```text
event name
version
event ID
occurred_at
organization ID
payload
producer
consumers
```

Avoid passing JPA entities as event schemas.

---

## 3. Publish one event

First use case:

```text
deployment stored successfully
 -> publish DeploymentRecorded
```

Create one consumer that reacts to it, for example by updating incident correlation data.

Do not migrate everything to Kafka at once.

---

## 4. Make the consumer idempotent

Assume a message may be delivered more than once.

Persist processed event IDs or design updates that are naturally idempotent.

Test:

```text
same event twice -> final state still correct
```

---

## 5. Add retry + dead-letter behavior

Create a failure policy:

```text
transient dependency failure -> retry
permanently malformed event -> DLQ
```

Record enough metadata to debug a DLQ event.

Do not create infinite retries.

---

## 6. Consider an outbox only when you can explain the problem

The problem:

```text
DB transaction commits
Kafka publish fails
```

Now your database says deployment exists but consumers never receive the event.

Once you can reproduce/explain that consistency gap, implement an outbox pattern.

That is much better than adding an outbox because an architecture diagram told you to.

### Week 9 exit test

- Kafka runs locally via Compose,
- event contracts are documented,
- deployment processing publishes an event,
- consumer works after restart,
- duplicate delivery is safe,
- failed events have bounded retry/DLQ behavior.

Suggested commit:

```text
feat(events): add Kafka-backed deployment and incident event processing
```

---

# Week 10 - Redis and real-time dashboard updates

**Goal:** Use Redis for problems it is actually good at.

## Infrastructure

Add Redis to Docker Compose.

Redis can also be installed via Homebrew, but for this project keep it containerized so the local environment is reproducible.

Verify with:

```bash
redis-cli -h localhost ping
```

Expected:

```text
PONG
```

---

## 1. Cache one expensive dashboard query

Choose a dashboard aggregation that now performs multiple DB/telemetry calls.

Measure its latency first.

Then cache the final result for a short TTL.

Measure again.

Document:

```text
cache key
TTL
invalidation strategy
what happens if Redis is down
```

Your application should degrade, not catastrophically fail, if a nonessential cache is unavailable.

---

## 2. Add distributed rate limiting

Protect a reasonable endpoint, especially one that triggers expensive telemetry/AI work.

Use Redis to maintain rate-limit state across multiple API instances.

Return correct HTTP semantics:

```text
429 Too Many Requests
```

---

## 3. Add real-time incident updates

Choose either:

```text
Server-Sent Events (simpler for one-way server -> browser updates)
```

or:

```text
WebSockets (if you want richer bidirectional behavior)
```

For ForgeOps, SSE is enough unless you have a concrete need for bidirectional messaging.

The browser should receive:

```text
incident opened
incident updated
incident resolved
```

without manual refresh.

### Week 10 exit test

- Redis cache has measured benefit,
- Redis outage does not destroy core product behavior,
- rate limit works across repeated requests,
- incident page updates live when an incident changes.

Suggested commit:

```text
feat(platform): add Redis caching, rate limiting and live incident updates
```

---

# Week 11 - AI root-cause analysis, added safely

**Goal:** AI summarizes evidence; it does not magically “know” the cause.

## 1. Build the evidence package first

Before calling any model, create a deterministic `IncidentEvidencePackage` concept.

For an incident, gather:

```text
incident metadata
service and environment
metric anomalies
relevant logs
slow/error traces
recent deployments
changed files / commit metadata if available
known service dependencies
```

The evidence package should be inspectable as JSON.

Save a few examples under:

```text
docs/examples/evidence/
```

---

## 2. Make an RCA job asynchronous

Do not block the incident API waiting on an LLM.

Flow:

```text
IncidentOpened event
 -> enqueue RCA request
 -> RCA worker loads evidence
 -> model analyzes evidence
 -> structured result persisted
 -> UI receives update
```

Now Kafka has a natural role.

---

## 3. Require structured output

Persist an RCA result with fields like:

```text
summary
likely_cause
confidence band
evidence references
alternative hypotheses
recommended investigation steps
model metadata
created_at
```

Do not store only a giant blob of Markdown.

---

## 4. Enforce evidence grounding

The UI should let the user move from each claim to supporting evidence.

Example:

```text
Claim: error spike followed deployment abc123
Evidence: deployment timestamp + metric time window
```

If the evidence is insufficient, the model should be allowed to say so.

Never present AI output as guaranteed truth.

---

## 5. Redact or minimize sensitive data

Before sending telemetry to an external model:

```text
strip secrets
strip authorization headers
minimize personally identifiable data
truncate irrelevant log volume
```

### Week 11 exit test

- incident works without AI,
- AI job is asynchronous,
- evidence package can be inspected independently,
- RCA claims reference actual evidence,
- failed AI requests do not break incident management,
- users can tell AI analysis from deterministic system facts.

Suggested commit:

```text
feat(rca): add evidence-grounded asynchronous incident analysis
```

---

# Week 12 - Tests, Docker images, and CI/CD

**Goal:** Make the repository behave like a team-owned production repository.

## 1. Establish the test pyramid

Backend:

```text
unit tests
Spring MVC/controller tests
repository/integration tests with Testcontainers
security/tenant isolation tests
Kafka consumer tests
```

Frontend:

```text
component tests where useful
Playwright E2E for critical flows
```

System tests:

```text
ShopLab healthy -> no incident
inject failure -> incident opens
recover -> incident resolves
GitHub deployment -> appears and correlates
```

Do not chase an arbitrary 100% coverage number.

---

## 2. Containerize the applications

Create Dockerfiles for:

```text
ForgeOps API
ForgeOps web
RCA worker
ShopLab services
```

Use multi-stage builds where useful.

Do not bake secrets into images.

Once everything is containerized, a new developer should be able to reach a useful local state with a short documented sequence.

---

## 3. Create separate Compose profiles

For example:

```text
core       postgres + redis + kafka
obs        prometheus + grafana + loki + tempo + otel collector
shoplab    demo services
full       everything
```

The exact mechanism is flexible; the goal is to avoid forcing every component to run for every task.

---

## 4. Add GitHub Actions

PR workflow:

```text
checkout
set up Java
set up Node
backend unit/integration tests
frontend lint/test
build frontend
build backend
optional container build validation
```

Main branch workflow later:

```text
all tests
build images
push images to registry
deploy staging
smoke test
```

Do not deploy to production automatically until staging is reliable.

---

## 5. Add a real smoke test

After deployment, verify at least:

```text
web reachable
API health reachable
database connectivity works
one authenticated read succeeds
```

### Week 12 exit test

- a failing test blocks PR checks,
- Docker images build reproducibly,
- local full stack runs from documented commands,
- staging pipeline can deploy and smoke test,
- rollback path is documented.

Suggested commit:

```text
ci: add test, image build and staging deployment pipelines
```

---

# Week 13 - AWS deployment

**Goal:** Deploy the system without prematurely learning every AWS service.

## Use this first production topology

```text
Route 53 / DNS
      |
      v
Application Load Balancer
      |
      +--> ForgeOps API on ECS Fargate
      +--> ForgeOps web on ECS Fargate (or another suitable web hosting option)
      +--> RCA worker on ECS Fargate

RDS PostgreSQL
ElastiCache Redis
ECR container registry
Secrets Manager / Parameter Store
CloudWatch logs
```

For Kafka, do **not** start by operating your own production Kafka cluster. Options:

- use a managed Kafka service later,
- temporarily keep event processing simpler in the first deployed version,
- or use a managed offering only after local Kafka behavior is solid.

The portfolio value is understanding why you made the tradeoff, not spending money to run an oversized cluster.

---

## 1. Create ECR repositories

One repository per deployable image is reasonable.

Pipeline:

```text
GitHub Actions
 -> build image
 -> authenticate to AWS
 -> push to ECR
```

Tag images with:

```text
commit SHA
```

Do not rely only on `latest`.

---

## 2. Create RDS PostgreSQL

Use a private network where possible.

Your API should receive DB credentials through secret/config injection.

After deploying:

```text
Flyway migration runs exactly once/safely
API connects
health check passes
```

Have backups enabled.

---

## 3. Deploy API to ECS Fargate

You need to understand these AWS concepts:

```text
cluster
task definition
service
task
container port
security group
load balancer target group
health check
execution role
task role
environment/secrets
```

Deploy **one** API task first.

Only add horizontal scaling after it works.

---

## 4. Add production configuration separation

Do not reuse local `.env` files.

Production values should live in appropriate AWS configuration/secrets services.

Examples:

```text
DB URL
DB password
GitHub App private key
webhook secret
AI API key
```

---

## 5. Test failure and rollback

Deploy a deliberately bad non-destructive version to staging.

Verify:

```text
health check fails or smoke test fails
pipeline stops
previous revision can be restored
```

Document:

```text
docs/runbooks/rollback.md
```

### Week 13 exit test

- real URL serves the dashboard,
- API runs on ECS,
- DB is RDS,
- secrets are not in repository/images,
- image is traceable to Git commit,
- you have performed at least one rollback in staging.

Suggested commit:

```text
infra: deploy ForgeOps staging environment on AWS
```

---

# Week 14 - Terraform, only after manual AWS understanding

**Goal:** Convert infrastructure knowledge into reproducible infrastructure-as-code.

## 1. Install Terraform

```bash
brew tap hashicorp/tap
brew install hashicorp/tap/terraform
terraform version
```

Create:

```text
infra/terraform/
|-- modules/
|   |-- network/
|   |-- database/
|   |-- ecs-service/
|   `-- observability/
|-- environments/
|   `-- staging/
`-- README.md
```

Do not begin by making extremely generic modules.

---

## 2. Import/recreate one infrastructure slice at a time

Suggested order:

```text
network/VPC
security groups
RDS
ECR
ECS cluster
API task/service
ALB
Redis
secrets references
```

For every change:

```bash
terraform fmt
terraform validate
terraform plan
```

Read the plan before applying it.

---

## 3. Do not commit Terraform state

Use remote state when you are ready.

Add local state and `.terraform` directories to `.gitignore` immediately.

### Week 14 exit test

- staging infrastructure can be understood from Terraform,
- `terraform plan` is meaningful to you,
- secrets are not stored in `.tf` files,
- state is not committed,
- you can explain what Terraform manages and what the deployment pipeline manages.

Suggested commit:

```text
infra(terraform): codify ForgeOps staging infrastructure
```

---

# Final repository structure

By the end, your repository will look approximately like this:

```text
forgeops/
|-- apps/
|   |-- api/
|   |   |-- src/main/java/...
|   |   |-- src/main/resources/
|   |   |   `-- db/migration/
|   |   `-- src/test/
|   `-- web/
|       `-- src/
|-- services/
|   `-- rca-worker/
|-- shoplab/
|   |-- gateway/
|   |-- order-service/
|   `-- payment-service/
|-- infra/
|   |-- local/
|   |   `-- docker-compose.yml
|   |-- observability/
|   |   |-- prometheus/
|   |   |-- grafana/
|   |   |-- loki/
|   |   |-- tempo/
|   |   `-- otel-collector/
|   `-- terraform/
|-- docs/
|   |-- architecture/
|   |-- adr/
|   |-- events/
|   |-- examples/
|   `-- runbooks/
|-- scripts/
|   `-- load/
|-- .github/
|   `-- workflows/
|-- .env.example
|-- Makefile
`-- README.md
```

---

# What to put in the README while you build

Do not wait until the project is finished.

Maintain these sections:

```text
1. What ForgeOps does
2. Architecture diagram
3. Current feature status
4. Local development
5. Environment variables
6. How to run tests
7. Demo workflow
8. Design decisions
9. Known limitations
10. Roadmap
```

Use a checklist for unfinished work rather than pretending everything exists.

---

# Your final 5-minute recruiter demo

The project should eventually support this exact flow.

## Minute 0-1: show healthy system

```text
ShopLab traffic flowing
all services green
normal latency
no active incidents
```

## Minute 1-2: show a deployment

Trigger or show a recorded deployment:

```text
payment-service
commit abc123
version 1.8.3
```

## Minute 2-3: inject a failure

Enable payment failure or latency.

Show:

```text
Grafana error spike
ForgeOps detects it
incident appears automatically
```

## Minute 3-4: investigate

Open incident detail:

```text
affected service
metric anomaly
relevant logs
distributed trace
recent deployment
AI analysis with evidence
```

## Minute 4-5: recover

Disable the fault or roll back.

Show:

```text
metrics recover
incident resolves
incident timeline records recovery
```

That demo proves much more than a static CRUD application.

---

# Things you should deliberately NOT build first

| Technology/idea | When to add it |
|---|---|
| Kubernetes | Only after ECS/Docker deployment is solid and you specifically want K8s experience |
| Elasticsearch/OpenSearch | When PostgreSQL/Loki search is genuinely insufficient |
| GraphQL | Only if the API shape creates a concrete client problem |
| Service mesh | Not needed for this portfolio version |
| Multi-region | Not needed |
| Custom authentication server | Only if auth itself is a learning target |
| ML anomaly detection | After deterministic detection works and you have enough data to justify it |
| Multiple Kafka brokers locally | Unnecessary for learning application event patterns |
| Dozens of microservices | Keep ForgeOps itself mostly modular; ShopLab only needs enough services to demonstrate tracing |

---

# When you are stuck: debugging order

Use this order before randomly changing code.

## Browser/API issue

```text
1. Browser console
2. Network tab request URL/method/status
3. API controller route
4. validation/error response
5. backend logs
6. database state
```

## Container issue

```bash
docker compose ps
docker compose logs <service>
docker inspect <container>
```

Check:

```text
container healthy/running?
correct port?
correct hostname inside Docker network?
environment variable present?
volume mounted?
```

Remember: inside Docker, `localhost` means **that container**, not your Mac and not another container.

## PostgreSQL issue

Check in this order:

```text
container up
credentials
host/port
database exists
Flyway history table
latest migration applied
SQL constraint failure
```

## Kafka issue

Check:

```text
broker running
topic exists
producer connected
message published
consumer group connected
offset moving
consumer logs
DLQ
```

## Telemetry issue

Check:

```text
application generates telemetry
OTel agent/starter enabled
collector receives OTLP
collector exports successfully
backend contains data
Grafana datasource points to backend
```

Do not begin debugging in Grafana if telemetry never reached the Collector.

---

# Recommended working rhythm

For each feature:

```text
1. Define expected behavior in plain English.
2. Define API/event contract.
3. Write/modify migration if data changes.
4. Implement backend behavior.
5. Verify manually.
6. Add tests.
7. Build UI.
8. Add useful logs/metrics.
9. Break it intentionally once.
10. Update docs.
11. Commit a coherent change.
```

This is the production-SWE habit you are trying to develop.

---

# Suggested milestone tags

Tag the repository when each meaningful system exists:

```text
v0.1-fullstack-crud
v0.2-auth-tenancy
v0.3-shoplab
v0.4-observability
v0.5-incidents
v0.6-github-deployments
v0.7-event-driven
v0.8-ai-rca
v0.9-staging
v1.0-portfolio-release
```

This gives you a visible engineering progression in Git history.

---

# Official references to keep bookmarked

These are the documents to use when you need implementation details. Prefer them over random tutorials.

- Spring Boot: https://docs.spring.io/spring-boot/
- Spring Initializr: https://start.spring.io/
- Spring Data JPA: https://spring.io/projects/spring-data-jpa
- Flyway: https://documentation.red-gate.com/flyway
- PostgreSQL: https://www.postgresql.org/docs/
- Next.js: https://nextjs.org/docs
- Docker: https://docs.docker.com/
- Testcontainers Java: https://java.testcontainers.org/
- OpenTelemetry Java: https://opentelemetry.io/docs/languages/java/
- OpenTelemetry Spring: https://opentelemetry.io/docs/zero-code/java/spring-boot-starter/
- Prometheus: https://prometheus.io/docs/
- Grafana: https://grafana.com/docs/grafana/latest/
- Loki: https://grafana.com/docs/loki/latest/
- Tempo: https://grafana.com/docs/tempo/latest/
- GitHub Webhooks: https://docs.github.com/en/webhooks
- GitHub webhook validation: https://docs.github.com/en/webhooks/using-webhooks/validating-webhook-deliveries
- Apache Kafka: https://kafka.apache.org/
- Redis: https://redis.io/docs/latest/
- GitHub Actions: https://docs.github.com/en/actions
- AWS ECS/Fargate: https://docs.aws.amazon.com/AmazonECS/latest/developerguide/
- AWS RDS: https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/
- Terraform: https://developer.hashicorp.com/terraform/docs

---

# Current-version notes (September 2026)

- Spring Boot 4.1.1 requires Java 17+ and supports through Java 26; this guide standardizes on **Java 21** for an LTS baseline.
- Node.js **24.x is the current LTS line**; use LTS rather than the current non-LTS release.
- PostgreSQL **18** is the current stable major version; using a recent supported major is fine for the project.
- Apache Kafka's current official quickstart shows **4.3.1** and supports Docker-based local startup.
- OpenTelemetry's Java documentation lists traces, metrics, and logs as stable; for Spring Boot, the Java agent is the default broad-instrumentation choice.
- GitHub recommends validating webhook deliveries with the webhook secret and the `X-Hub-Signature-256` header before processing them.

---

# Final definition of done

You can call ForgeOps portfolio-ready when all of the following are true:

- [ ] New developer can run the local environment from README instructions.
- [ ] Authentication and tenant isolation are tested.
- [ ] ShopLab creates real cross-service traffic.
- [ ] Metrics, logs, and traces work.
- [ ] A controlled failure automatically opens an incident.
- [ ] Recovery automatically resolves the incident.
- [ ] GitHub deployment data is ingested securely and idempotently.
- [ ] Kafka processing is retry-safe.
- [ ] Redis is used for a measured reason.
- [ ] AI RCA is grounded in evidence and optional to core operation.
- [ ] Critical backend integration tests use realistic dependencies.
- [ ] CI blocks broken changes.
- [ ] Staging is deployed on AWS.
- [ ] Secrets are not committed or baked into images.
- [ ] A rollback has been tested.
- [ ] Architecture and runbooks are documented.
- [ ] The 5-minute incident demo works reliably.
- [ ] README contains screenshots/GIF/video and a clear architecture diagram.

**At that point, stop adding technology and start applying to jobs with it.**
