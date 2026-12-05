# Week 6: Distributed Tracing with OpenTelemetry

## Goal

Follow one ShopLab checkout across gateway, order, and payment services as one distributed trace.

## Architecture

```text
ShopLab gateway
  -> ShopLab order service
    -> ShopLab payment service

All three services
  -> OTLP
OpenTelemetry Collector
  -> Tempo
  -> Grafana
```

## Instrumentation

Week 6 uses the OpenTelemetry Java agent. It adds broad HTTP and Spring Boot spans without adding manual spans to every controller method.

For containers, each Dockerfile downloads and attaches:

```text
opentelemetry-javaagent.jar
JAVA_TOOL_OPTIONS=-javaagent:/app/opentelemetry-javaagent.jar
```

For native JVMs, download the agent:

```bash
chmod +x app/scripts/observability/download-java-agent.sh
app/scripts/observability/download-java-agent.sh
```

Start one service with tracing:

```bash
export JAVA_TOOL_OPTIONS="-javaagent:/Users/armdoor/Desktop/forgeOps/app/infra/observability/opentelemetry-javaagent.jar"
export OTEL_SERVICE_NAME=shoplab-gateway
export OTEL_EXPORTER_OTLP_ENDPOINT=http://localhost:4318
export OTEL_RESOURCE_ATTRIBUTES="service.name=shoplab-gateway,deployment.environment=local"
export OTEL_METRICS_EXPORTER=none
export OTEL_LOGS_EXPORTER=none

mvn spring-boot:run
```

Use the matching service name for order and payment, and set `OTEL_EXPORTER_OTLP_ENDPOINT` to `http://localhost:4318` for native JVMs.

## Trace propagation

The ShopLab gateway creates or receives `X-Correlation-ID`, but tracing context is propagated by OpenTelemetry headers, not by that application-specific ID.

The Java agent instruments HTTP and `RestClient` spans and propagates the W3C trace context between services.

A successful checkout should contain one trace similar to:

```text
shoplab-gateway  POST /checkout
  shoplab-order-service  POST /orders
    shoplab-payment-service  POST /payments
```

Three separate traces indicate context propagation or exporter configuration is broken.

## Services

Prometheus: `http://localhost:9090`

Grafana: `http://localhost:3001`

Tempo API: `http://localhost:3200`

Collector OTLP HTTP: `http://localhost:4318`

Collector OTLP gRPC: `localhost:4317`

## Start tracing infrastructure

```bash
docker compose -f app/infra/local/docker-compose.yml up -d \
  tempo otel-collector prometheus loki promtail grafana
```

Check readiness:

```bash
curl -f http://localhost:3200/ready
curl -f http://localhost:4318/v1/traces -X POST -H 'Content-Type: application/json' -d '{}'
```

The second command only checks that the Collector accepts OTLP HTTP traffic; an empty payload may return an expected protocol response.

## Generate a traced checkout

Start gateway, order, and payment with the Java agent.

Send one request:

```bash
CORRELATION_ID="week6-trace-test-$(date +%s)"

curl -i -X POST http://localhost:8081/checkout \
  -H 'Content-Type: application/json' \
  -H "X-Correlation-ID: $CORRELATION_ID" \
  -d '{"items":[{"sku":"demo","quantity":1}]}'
```

In Grafana:

1. Open Explore.
2. Select Tempo.
3. Search for service `shoplab-gateway` or use the TraceQL editor.
4. Open the latest checkout trace.
5. Confirm gateway, order, and payment spans belong to one trace.

TraceQL examples:

```traceql
{ resource.service.name = "shoplab-gateway" }
```

```traceql
{ resource.service.name = "shoplab-payment-service" }
```

## Slow payment span

Enable latency:

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"latencyMillis":3000}'
```

Run another checkout and open the latest trace. The payment HTTP span should visibly take approximately three seconds.

Reset:

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"latencyMillis":0}'
```

## Error span

Enable forced payment errors:

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"failWith500":true}'
```

Run a checkout. It should return gateway `502`, payment `500`, and an error mark on the relevant payment span.

Reset:

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"failWith500":false}'

curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"unavailable":false}'
```

## Logs and traces

ShopLab JSON logs include:

- `correlationId`
- `traceId`
- `spanId`

In Loki, search by correlation ID:

```logql
{job="shoplab-native"} |= "week6-trace-test"
```

Or search by trace ID from the Tempo trace view:

```logql
{job="shoplab-native"} |= "<TRACE_ID>"
```

The workflow becomes:

```text
Grafana 5xx or latency panel
  -> relevant time window
  -> Loki log
  -> traceId
  -> Tempo distributed trace
  -> slow or failing span
```

## Week 6 exit test

- One checkout creates one multi-service trace.
- Gateway, order, and payment appear under the same trace ID.
- Three unrelated traces indicate propagation or exporter failure.
- A three-second payment fault is visible on the payment span.
- A forced 500 marks the payment span as an error.
- Gateway, order, and payment logs contain trace IDs.
