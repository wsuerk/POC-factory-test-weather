#!/usr/bin/env bash
# Builds every part and runs its unit and scenario tests, writing the JUnit reports `test-reports` names:
#   api/  ./mvnw verify: Surefire (*Test)   -> api/target/surefire-reports/TEST-*.xml
#                        Failsafe (*IT)     -> api/target/failsafe-reports/TEST-*.xml
#   ui/   Jest (src/**/*.spec.ts)           -> ui/reports/junit/jest.xml
#         Playwright (e2e/)                 -> ui/reports/junit/playwright.xml
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

echo "== api: build, unit tests (Surefire) and scenario tests (Failsafe)"
rm -rf api/target/surefire-reports api/target/failsafe-reports
(cd api && ./mvnw -B verify)

ensure_ui_deps
cd ui
rm -rf reports/junit

echo "== ui: build"
npx ng build

echo "== ui: unit tests (Jest)"
JEST_JUNIT_OUTPUT_DIR=reports/junit JEST_JUNIT_OUTPUT_NAME=jest.xml \
  npx jest --ci --reporters=default --reporters=jest-junit

echo "== ui: scenario tests (Playwright)"
npx playwright install chromium
PLAYWRIGHT_JUNIT_OUTPUT_FILE=reports/junit/playwright.xml npx playwright test --reporter=list,junit
