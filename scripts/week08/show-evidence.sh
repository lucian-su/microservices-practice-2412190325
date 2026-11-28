#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
case "${1:-}" in
  code)
    for file in MemberClient ActivityClient; do
      path="services/registration-service/src/main/java/com/zjgsu/scy/registration/client/$file.java"
      printf '\n%s\n' "$path"
      nl -ba "$path"
    done
    ;;
  lb)
    head -n 2 docs/homework/week-08/evidence/e2e-native.log
    cat docs/homework/week-08/evidence/02-load-balancer.log
    ;;
  failure)
    grep -E 'Week08 /|DOWN HTTP|FAILURE CHECK|RECOVERY HTTP|E2E PASS' docs/homework/week-08/evidence/e2e-native.log
    ;;
  tests)
    cd docs/homework/week-08/evidence
    cat test-reports/*.txt
    ;;
  classcode)
    for file in StudentClient CatalogClient; do
      path="course-practice/week-08/enrollment-service/src/main/java/com/zjgsu/scy/course/client/$file.java"
      printf '\n%s\n' "$path"
      nl -ba "$path"
    done
    ;;
  classflow)
    cat docs/homework/week-08/evidence/classroom-e2e.log
    ;;
  *) printf 'Use code | lb | failure | tests | classcode | classflow\n';exit 2;;
esac
