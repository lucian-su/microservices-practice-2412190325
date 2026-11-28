#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
if command -v java >/dev/null 2>&1 && java -version 2>&1 | head -1 | grep -Eq 'version "(2[5-9]|[3-9][0-9])'; then
  for svc in member-service activity-service registration-service; do (cd "services/$svc" && ./mvnw -B -ntp test); done
else
  docker compose build member-service activity-service registration-service
fi
