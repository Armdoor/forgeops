# Week 5: ShopLab Metrics and Logs

## Goal

Diagnose a ShopLab payment failure using metrics and logs before adding automated incident detection.

## Stack

- Prometheus: metrics collection
- Grafana: metrics and log dashboards
- Loki: log storage and queries
- Promtail: Docker and native ShopLab log collection
- Micrometer: Spring Boot metrics
- JSON console/file logs: structured request and failure logs

## Prometheus metrics

All three ShopLab services expose:

```text
/actuator/health
/actuator/info
/actuator/prometheus
```

Useful defaults include:

- `http_server_requests_seconds_count`
- `http_server_requests_seconds_bucket`
- `jvm_memory_used_bytes`
- `process_cpu_usage`
- `jvm_threads_live_threads`

## Prometheus targets

Open:

```text
http://localhost:9090/targets
```

Configured targets:

- Gateway: `host.docker.internal:8081`
- Order: `host.docker.internal:8082`
- Payment: `host.docker.internal:8083`

All targets should have health `up`.

Prometheus configuration:

```text
app/infra/observability/prometheus/prometheus.yml
```

## Grafana

Open:

```text
http://localhost:3001
```

Local credentials:

```text
admin / admin
```

Provisioned data sources:

- Prometheus
- Loki

Provisioned dashboard:

```text
ForgeOps -> ShopLab Week 5
```

Dashboard panels:

- Request rate
- 5xx rate
- p95 latency
- JVM heap memory

## Loki and Promtail

Loki:

```text
http://localhost:3100
```

Promtail collects:

- Docker container logs
- Native ShopLab JSON log files under `app/shoplab/*/logs/shoplab.log`

Search native logs in Grafana Explore:

```logql
{job="shoplab-native"}
```

Search a correlation ID:

```logql
{job="shoplab-native"} |= "week5-validation-001"
```

## Structured logs

Each request contains:

- timestamp
- level
- service
- environment
- correlation ID
- route
- logger
- message

The gateway, order, and payment services accept and forward:

```text
X-Correlation-ID
```

If the caller does not provide one, each service generates a UUID and returns it in the response header.

## Start observability

```bash
docker compose -f app/infra/local/docker-compose.yml up -d prometheus loki promtail grafana
```

Check container status:

```bash
docker compose -f app/infra/local/docker-compose.yml ps
```

Loki:

```bash
curl http://localhost:3100/ready
```

Prometheus:

```bash
curl http://localhost:9090/-/ready
```

Grafana:

```bash
curl http://localhost:3001/api/health
```

## Start native ShopLab

Payment:

```bash
cd app/shoplab/payment-service
mvn spring-boot:run
```

Order:

```bash
cd app/shoplab/order-service
mvn spring-boot:run
```

Gateway:

```bash
cd app/shoplab/gateway
mvn spring-boot:run
```

## Generate traffic

Normal:

```bash
curl -i -X POST http://localhost:8081/checkout \
  -H 'Content-Type: application/json' \
  -H 'X-Correlation-ID: week5-validation-001' \
  -d '{"items":[{"sku":"normal","quantity":1}]}'
```

Force payment 500:

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"failWith500":true}'
```

Run the failed checkout:

```bash
curl -i -X POST http://localhost:8081/checkout \
  -H 'Content-Type: application/json' \
  -H 'X-Correlation-ID: week5-validation-001-failure' \
  -d '{"items":[{"sku":"fault","quantity":1}]}'
```

Reset:

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"failWith500":false}'
```

## Week 5 exit test

- Prometheus lists three ShopLab targets as `up`.
- Grafana shows live request, error, latency, and JVM panels.
- Loki has ShopLab-native or Docker log streams.
- A known correlation ID is visible across gateway, order, and payment logs.
- A forced payment failure appears as gateway `502`, payment `500`, and Grafana 5xx traffic.
- Resetting the fault returns checkout to `200` and `CONFIRMED`.

Detailed manual diagnosis workflow:

```text
docs/runbooks/shoplab-payment-failure.md
```
