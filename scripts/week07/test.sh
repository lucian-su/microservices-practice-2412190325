#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"

JAVA_MAJOR=0
if command -v java >/dev/null 2>&1; then
  JAVA_LINE="$(java -version 2>&1 | head -n 1)"
  JAVA_MAJOR="$(printf '%s' "$JAVA_LINE" | sed -E 's/.*version "([0-9]+).*/\1/' || true)"
fi

if [[ "$JAVA_MAJOR" =~ ^[0-9]+$ ]] && (( JAVA_MAJOR >= 25 )); then
  for service in member-service activity-service registration-service; do
    echo "== Tests: $service (local JDK $JAVA_MAJOR) =="
    (cd "services/$service" && ./mvnw -B -ntp test)
  done
else
  echo "本机未检测到 JDK 25，改用 Dockerfile 中的 Maven + Temurin 25 构建阶段执行测试。"
  echo "请先运行 bash scripts/week07/setup-env.sh；该操作只构建镜像，不启动 Nacos 或 MySQL。"
  for service in member-service activity-service registration-service; do
    echo "== Tests: $service (Docker JDK 25) =="
    docker compose build "$service"
  done
fi
