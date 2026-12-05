# ShopLab Payment Failure Runbook

## Symptoms

- Gateway checkout requests return HTTP 502.
- Order service reports a payment failure.
- Payment service returns HTTP 500 or 503.
- Grafana shows an increase in 5xx responses or latency.

## 1. Identify the failing service

Open Prometheus:

```text
http://localhost:9090
```

Check targets:

```text
Status -> Target health
```

All three targets should be `UP`:

- `shoplab-gateway`
- `shoplab-order`
- `shoplab-payment`

If payment is down, start with payment logs. If payment is UP but returning 500/503, inspect the payment fault controls.

## 2. Find the time of the error spike

Open Grafana:

```text
http://localhost:3001
```

Sign in with:

```text
admin / admin
```

Open **ForgeOps -> ShopLab Week 5** and inspect:

- Request Rate
- 5xx Rate
- p95 Latency
- JVM Memory Used

Compare the 5xx spike with any latency increase. A payment 500 can be isolated to 5xx without latency. A 3000 ms payment latency appears as p95 latency.

## 3. Follow one request by correlation ID

Run a normal or faulted checkout:

```bash
CORRELATION_ID="incident-$(date +%s)"

curl -i -X POST http://localhost:8081/checkout \
  -H 'Content-Type: application/json' \
  -H "X-Correlation-ID: $CORRELATION_ID" \
  -d '{"items":[{"sku":"demo","quantity":1}]}'
```

The gateway returns the same `X-Correlation-ID` response header.

In Grafana Explore, select Loki and run:

```logql
{job="shoplab-native"} |= "incident-"
```

Replace `incident-` with the exact correlation ID.

Useful filters:

```logql
{job="shoplab-native"} |= "payment 500 fault active"
{job="shoplab-native"} |= "Payment service unavailable"
{job="shoplab-native"} |= "request completed"
```

## 4. Confirm upstream and downstream impact

With a payment failure:

- Payment logs show `payment 500 fault active` or `payment service unavailable fault active`.
- Order logs show the order ID and payment failure.
- Gateway logs show the final `502 Bad Gateway` and failure reason.

All three logs should carry the same correlation ID.

## 5. Reset the fault

Reset a forced 500:

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"failWith500":false}'
```

Reset latency:

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"latencyMillis":0}'
```

Reset unavailable:

```bash
curl -X POST http://localhost:8083/payments/control \
  -H 'Content-Type: application/json' \
  -d '{"unavailable":false}'
```

Run another checkout:

```bash
curl -i -X POST http://localhost:8081/checkout \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"sku":"demo","quantity":1}]}'
```

Recovery is expected:

- Checkout returns `200`.
- Order status is `CONFIRMED`.
- Payment status is `APPROVED`.
- The Grafana 5xx panel returns to baseline.
