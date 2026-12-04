#!/usr/bin/env bash
# Builds and tests every part. The only check script that writes JUnit reports:
#   api/target/surefire-reports/TEST-*.xml and ui/test-results/junit.xml
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

section "api: build and test (Maven)"
mvnw clean verify

section "ui: build and test (npm, Angular)"
ui_deps
cd "$ROOT/ui"
rm -rf test-results
npx ng build
npx ng test --watch=false --reporters=default --reporters=junit --output-file=test-results/junit.xml
