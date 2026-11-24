#!/usr/bin/env bash
set -euo pipefail
base="${GATEWAY_URL:-http://localhost:8080}"
: "${DEMO_USER_PASSWORD:?set DEMO_USER_PASSWORD}"
command -v jq >/dev/null || { printf 'jq is required\n' >&2; exit 1; }
status="$(curl -sS -o /dev/null -w '%{http_code}' "$base/api/users")"
[[ "$status" == 401 ]] || { printf 'expected 401, got %s\n' "$status" >&2; exit 1; }
body="$(jq -n --arg password "$DEMO_USER_PASSWORD" '{username:"user1",password:$password}')"
token="$(curl -fsS -H 'Content-Type: application/json' -d "$body" "$base/api/auth/login" | jq -er '.token')"
curl -fsS -o /dev/null -H "Authorization: Bearer $token" "$base/api/users"
curl -fsS -o /dev/null -H "Authorization: Bearer $token" "$base/api/todos"
printf 'Gateway login and routing checks passed.\n'
