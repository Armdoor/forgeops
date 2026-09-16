# ForgeOps - From Zero to Working System

> A no-code implementation roadmap for learning and building ForgeOps. This tells you **what to learn, what to build, in what order, and how to verify it**. It intentionally does not provide implementation source code.

## Core rule
Build the simplest synchronous version first. Add a technology only when the system has a concrete problem that the technology solves.

## Build order

### Phase 0 - Setup
Install Git, Java 21, Node LTS, Docker, IDE, API client. Create monorepo. Run empty Spring Boot + Next.js apps.

### Phase 1 - First full-stack slice
Build monitored Service create/list/get. Controller -> service -> repository. Add PostgreSQL + Flyway. Connect the Next.js Services screen.

### Phase 2 - Auth + tenancy
Add users, organizations, memberships, roles, backend authorization, and cross-tenant denial tests.

### Phase 3 - Deployments + incidents
Build deployment model, incident state machine, timeline, audit events, and manual deployment correlation.

### Phase 4 - ShopLab
Build a tiny checkout demo app with development-only failure injection.

### Phase 5 - Logs + metrics
Structured logs, Actuator/Micrometer, Prometheus, Grafana. Diagnose an error spike manually.

### Phase 6 - Traces
Instrument ShopLab with OpenTelemetry and view cross-service traces in Tempo/Grafana.

### Phase 7 - Automatic detection
Implement deterministic incident rules, deduplication, recovery, and real-time UI updates.

### Phase 8 - GitHub integration
Create GitHub App, validate webhook signatures, deduplicate deliveries, create deployment records automatically.

### Phase 9 - Kafka
Move expensive webhook/downstream processing to events. Add idempotent consumers, retry and DLQ. Add outbox if needed.

### Phase 10 - Redis
Cache one expensive aggregation and add distributed rate limiting. Measure before/after.

### Phase 11 - AI RCA
Build evidence package first, then asynchronous structured AI analysis grounded in evidence.

### Phase 12 - CI/CD + AWS
PR checks, container images, staging, ECS Fargate, RDS, secrets, health checks, rollback, Terraform after manual understanding.

## Definition of done for every feature
- API/UI contract is explicit.
- Input validation exists.
- Authorization is enforced server-side.
- Failure behavior is known.
- Important logic is tested.
- Logs/metrics are useful.
- Configuration is environment-driven.
- You deliberately broke it once and understood the failure.
- You committed it as a coherent change.

## Debugging ladder
1. Reproduce.
2. Read client status/error.
3. Find server log/correlation ID.
4. Confirm route/controller.
5. Validate input.
6. Step through business logic.
7. Inspect database.
8. Check dependency connectivity.
9. Check environment/config.
10. Only then search broadly or change architecture.

## Technology order
`HTTP/REST -> Spring Boot -> PostgreSQL/JPA -> Next.js -> Auth/RBAC -> Docker -> ShopLab -> Logs/Metrics -> OpenTelemetry -> Incident Detection -> GitHub Webhooks -> Kafka -> Redis -> AI RCA -> CI/CD -> AWS -> Terraform`

## Official documentation
- Spring Boot: https://spring.io/projects/spring-boot
- Next.js: https://nextjs.org/docs
- Docker: https://docs.docker.com/
- PostgreSQL: https://www.postgresql.org/docs/
- GitHub Apps/Webhooks: https://docs.github.com/en/apps and https://docs.github.com/en/webhooks
- OpenTelemetry: https://opentelemetry.io/docs/zero-code/java/
- Prometheus: https://prometheus.io/docs/
- Grafana/Loki/Tempo: https://grafana.com/docs/
- Redis: https://redis.io/docs/latest/develop/
- Kafka: https://kafka.apache.org/
- Testcontainers: https://java.testcontainers.org/
- AWS ECS: https://docs.aws.amazon.com/AmazonECS/latest/developerguide/
- Terraform: https://developer.hashicorp.com/terraform/docs


The PDF contains the full beginner-oriented workflow, learning checkpoints, failure cases, build gates, security/reliability checks, and exact week-by-week progression.
