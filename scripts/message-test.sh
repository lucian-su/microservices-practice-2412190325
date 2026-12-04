#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
BASE_URL="${BASE_URL:-http://localhost}"
REGISTRATION_PORT="${REGISTRATION_PORT:-8093}"
NOTIFICATION_PORT="${NOTIFICATION_PORT:-8095}"
MEMBER_ID="${1:-}"
ACTIVITY_ID="${2:-}"
if [[ -z "$MEMBER_ID" || -z "$ACTIVITY_ID" ]]; then
  echo "Usage: bash scripts/message-test.sh <existing-member-id> <available-activity-id>"
  echo "The member/activity must exist, and this member must not already be registered for this activity."
  exit 2
fi
command -v curl >/dev/null
echo '===== 1. Check services ====='
curl -fsS "${BASE_URL}:${REGISTRATION_PORT}/actuator/health" >/dev/null
curl -fsS "${BASE_URL}:${NOTIFICATION_PORT}/actuator/health" >/dev/null
echo 'registration-service and notification-service are healthy.'
echo '===== 2. Create registration ====='
response="$(curl -fsS -X POST "${BASE_URL}:${REGISTRATION_PORT}/api/registrations"   -H 'Content-Type: application/json'   -d "{\"memberId\":${MEMBER_ID},\"activityId\":${ACTIVITY_ID}}")"
printf '%s\n' "$response"
registration_id="$(python3 -c 'import json,sys; print(json.load(sys.stdin)["id"])' <<<"$response")"
echo "registrationId=$registration_id"
echo '===== 3. Wait for asynchronous notification ====='
for attempt in $(seq 1 30); do
  result="$(curl -fsS "${BASE_URL}:${NOTIFICATION_PORT}/api/notifications/member/${MEMBER_ID}")"
  if python3 -c 'import json,sys; rid=int(sys.argv[1]); data=json.load(sys.stdin); sys.exit(0 if any(x.get("registrationId")==rid for x in data) else 1)' "$registration_id" <<<"$result"; then
    echo "$result"
    echo '===== MESSAGE FLOW PASSED ====='
    exit 0
  fi
  sleep 2
done
echo 'ERROR: registration was created, but no notification appeared within 60 seconds.'
exit 1
