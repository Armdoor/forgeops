#!/bin/sh

URL="${SHOPLAB_URL:-http://localhost:8081}"
INTERVAL_SECONDS="${INTERVAL_SECONDS:-1}"

printf 'Sending checkout traffic to %s every %s second(s). Press Ctrl+C to stop.\n' "$URL" "$INTERVAL_SECONDS"

while true; do
  response=$(curl -sS -w '\n%{http_code}' -X POST "$URL/checkout" \
    -H 'Content-Type: application/json' \
    -d '{"items":[{"sku":"demo","quantity":1}]}' 2>/dev/null)

  status=$(printf '%s\n' "$response" | tail -n 1)
  body=$(printf '%s\n' "$response" | sed '$d')

  printf '%s %s\n' "$(date '+%H:%M:%S')" "$status"
  printf '%s\n' "$body"

  sleep "$INTERVAL_SECONDS"
done
