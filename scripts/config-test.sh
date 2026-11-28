#!/usr/bin/env bash
set -euo pipefail
RESULT="$(curl -fsS http://127.0.0.1:8093/api/config/info)"
echo "$RESULT" | python3 -m json.tool
python3 - "$RESULT" "${1:-dev}" "${2:-0.8}" <<'CHECK'
import json
import sys
d = json.loads(sys.argv[1])
assert d["environment"] == sys.argv[2], d
assert abs(float(d["warningThreshold"]) - float(sys.argv[3])) < 0.00001, d
print("PASS: Nacos configuration verified")
CHECK
