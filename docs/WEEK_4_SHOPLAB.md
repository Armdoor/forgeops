# Week 4: ShopLab Demo System

## Goal

ShopLab provides controlled traffic and failures for ForgeOps to observe. It is a tiny instrumentable demo, not a third portfolio application.

## Architecture

```text
Client
  -> ShopLab Gateway :8081
  -> ShopLab Order Service :8082
  -> ShopLab Payment Service :8083
```

## Service identity

Each service reads identity data from environment variables:

- `SERVICE_NAME`: stable service name
- `ENVIRONMENT`: deployment environment
- `VERSION`: application version or commit SHA
- `SPRING_PROFILES_ACTIVE`: `local` for development fault controls

Actuator exposes health and identity information locally.

## Happy path

1. A client sends `POST /checkout` to the gateway.
2. The gateway calls `POST /orders` on the order service.
3. The order service creates an order ID and calls `POST /payments`.
4. The payment service returns `APPROVED`.
5. The order service returns `CONFIRMED`.
6. The gateway returns the successful checkout response.

## Local fault controls

Fault controls exist only when `SPRING_PROFILES_ACTIVE=local`.

They are intentionally not production-enabled.

### Force payment 500

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"failWith500":true}'
```

Turn it off:

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"failWith500":false}'
```

### Payment latency

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"latencyMillis":3000}'
```

Reset:

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"latencyMillis":0}'
```

### Random payment errors

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"randomErrorPercent":25}'
```

Reset:

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"randomErrorPercent":0}'
```

### Payment unavailable

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"unavailable":true}'
```

Reset:

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"unavailable":false}'
```

### Order latency and unavailable faults

```bash
curl -X POST http://localhost:8082/orders/control \
  -H 'Content-Type: application/json' \
  -d '{"latencyMillis":3000}'

curl -X POST http://localhost:8082/orders/control \
  -H 'Content-Type: application/json' \
  -d '{"unavailable":true}'
```

Reset both:

```bash
curl -X POST http://localhost:8082/orders/control \
  -H 'Content-Type: application/json' \
  -d '{"latencyMillis":0,"unavailable":false}'
```

## Start ShopLab

From `app/infra/local`:

```bash
docker compose up -d --build postgres shoplab-payment shoplab-order shoplab-gateway
docker compose ps
```

Check service health:

```bash
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
curl http://localhost:8083/actuator/health
```

Run one checkout:

```bash
curl -i -X POST http://localhost:8081/checkout \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"sku":"demo","quantity":1}]}'
```

Expected: HTTP `200` and an order with `status: CONFIRMED`.

## Traffic generator

Run:

```bash
chmod +x app/scripts/load/shoplab-load.sh
INTERVAL_SECONDS=1 app/scripts/load/shoplab-load.sh
```

Press Ctrl+C to stop it.

To target another host:

```bash
SHOPLAB_URL=http://localhost:8081 INTERVAL_SECONDS=2 app/scripts/load/shoplab-load.sh
```

## Week 4 exit test

- Normal checkouts succeed repeatedly.
- A forced payment `500` reaches the gateway as a failure.
- Payment or order latency is observable in the response time.
- Turning each fault off restores `CONFIRMED` checkouts.
- Gateway, order, and payment logs identify the failure or successful flow.
