#!/bin/sh

set -eu

AGENT_DIR="$(dirname "$0")/../../../infra/observability"
AGENT_FILE="$AGENT_DIR/opentelemetry-javaagent.jar"
AGENT_VERSION="2.21.0"

mkdir -p "$AGENT_DIR"

curl -fL \
  "https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v${AGENT_VERSION}/opentelemetry-javaagent.jar" \
  -o "$AGENT_FILE"

printf 'Downloaded OpenTelemetry Java agent to %s\n' "$AGENT_FILE"
