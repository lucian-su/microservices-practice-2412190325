#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

dc() {
    docker compose -f compose.yaml -f compose.week12.yaml "$@"
}

BASE=http://127.0.0.1:8090/api/members
RUN=$(date +%y%m%d%H%M%S)
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

TOKEN=$(python3 - <<'PY'
import base64, hashlib, hmac, json, time
from pathlib import Path
secret = next(x.split("=",1)[1] for x in Path(".env").read_text().splitlines() if x.startswith("W12_JWT_SECRET="))
key = base64.b64decode(secret)
def enc(x):
    return base64.urlsafe_b64encode(x).rstrip(b"=").decode()
h = enc(json.dumps({"alg":"HS512","typ":"JWT"}).encode())
p = enc(json.dumps({"sub":"2412190325","username":"week12-test","role":"USER","exp":int(time.time())+3600}).encode())
m = h+"."+p
print(m+"."+enc(hmac.new(key,m.encode(),hashlib.sha512).digest()))
PY
)

request() {
    curl -fsS --max-time 8 \
        -H "Authorization: Bearer $TOKEN" "$@"
}

wait_instance() {
    local expected="$1"
    local actual
    local consecutive=0
    local required="${2:-5}"
    for i in $(seq 1 90); do
        if request -D "$TMP/headers" -o "$TMP/body" "$BASE" 2>/dev/null; then
            actual=$(awk 'tolower($1)=="x-instance-id:" {gsub(/\r/,"",$2);print $2}' "$TMP/headers")
            if [ "$actual" = "$expected" ]; then
                consecutive=$((consecutive+1))
                if [ "$consecutive" -ge "$required" ]; then
                    return 0
                fi
            else
                consecutive=0
            fi
        else
            consecutive=0
        fi
        sleep 2
    done
    echo "FAIL: instance $expected unavailable"
    return 1
}

create_member() {
    request -H "Content-Type: application/json" \
        -X POST \
        -d "{\"memberNo\":\"W12-$RUN-$1\",\"name\":\"Week12 Member $1\"}" \
        "$BASE"
}

verify_member() {
    request --retry 8 --retry-delay 3 -D "$TMP/headers" "$BASE/$1" > "$TMP/body"
    python3 - "$1" "$TMP/body" <<'PY'
import json,sys
data=json.load(open(sys.argv[2]))
assert str(data["id"]) == sys.argv[1]
print(json.dumps(data,ensure_ascii=False))
PY
    grep -i '^X-Instance-Id:' "$TMP/headers"
}

capture() {
    if [ "${CAPTURE:-0}" = "1" ]; then
        echo "Screenshot: $1"
        screencapture -i "docs/homework/week-12/screenshots/$1"
    fi
}

dc stop member-service-2
dc up -d --no-build --pull never mysql nacos member-service gateway-service
wait_instance member-a

ORIGINAL=$(dc ps -q member-service)

clear
echo "===== WEEK 12: SINGLE INSTANCE ====="
echo "Original container: $ORIGINAL"

A=$(create_member A)
A_ID=$(printf '%s' "$A" | python3 -c 'import sys,json;print(json.load(sys.stdin)["id"])')

echo "Created A: $A"
verify_member "$A_ID"

echo
echo "===== SCALE OUT: 1 -> 2 ====="

dc up -d --no-build --pull never member-service-2
wait_instance member-b 1

SEEN=""
for i in $(seq 1 10); do
    request -D "$TMP/headers" -o "$TMP/body" "$BASE/$A_ID"
    INSTANCE=$(awk 'tolower($1)=="x-instance-id:" {gsub(/\r/,"",$2);print $2}' "$TMP/headers")
    python3 - "$A_ID" "$TMP/body" <<'PY'
import json,sys
assert str(json.load(open(sys.argv[2]))["id"]) == sys.argv[1]
PY
    echo "Request $i: HTTP 200 | Member $A_ID | $INSTANCE"
    SEEN="$SEEN $INSTANCE"
done

[[ "$SEEN" == *member-a* ]]
[[ "$SEEN" == *member-b* ]]

echo "PASS: Both instances served the same member"
dc ps member-service member-service-2

capture 03-member-scaling.png

dc stop member-service
sleep 40
wait_instance member-b

clear
echo "===== FAILOVER: ORIGINAL INSTANCE STOPPED ====="
echo "Original container: $ORIGINAL"

dc ps -a member-service member-service-2

echo "Read existing member A:"
verify_member "$A_ID"

B=$(create_member B)
B_ID=$(printf '%s' "$B" | python3 -c 'import sys,json;print(json.load(sys.stdin)["id"])')

echo "Created B: $B"
verify_member "$B_ID"

echo
echo "===== RESTORE ORIGINAL INSTANCE ====="
dc start member-service
wait_instance member-a 1

echo "===== SCALE DOWN: 2 -> 1 ====="
dc stop member-service-2
sleep 40
wait_instance member-a

echo "Verify A:"
verify_member "$A_ID"

echo "Verify B:"
verify_member "$B_ID"

dc ps -a member-service member-service-2

echo "===== ALL SCALING TESTS PASSED ====="

capture 04-member-failover.png
