#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
bash scripts/week07/setup-env.sh
printf '%s\n' 'Week08 environment ready. Existing credentials preserved.'
