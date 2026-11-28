#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
bash scripts/week08/setup-env.sh
docker info >/dev/null
docker compose config --quiet
# Existing Week07 Nacos/MySQL volumes and credentials are reused.
docker compose up -d --build --wait --wait-timeout 300
bash scripts/e2e-test.sh | tee docs/homework/week-08/evidence/e2e-mac.log
docker compose ps
printf '\nMac Docker/MySQL verification passed. Capture this Terminal window with Shift+Command+4.\n'
printf 'Save as docs/homework/week-08/screenshots/06-mac-compose.png, then review git diff and push.\n'
