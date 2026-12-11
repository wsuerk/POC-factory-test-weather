#!/usr/bin/env bash
# Builds every part and runs its tests, writing the JUnit XML reports that factory.yaml's test-reports names:
#   api/  Maven: compile and test  -> api/target/surefire-reports/TEST-*.xml
#   ui/   npm:   ng build and Jest -> ui/reports/junit/junit.xml
set -euo pipefail
REPO_ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
# api_mvn ARGS...: the API's Maven wrapper, run in api/ through sh since the exec bit may not survive a checkout.
api_mvn() { (cd "$REPO_ROOT/api" && sh ./mvnw -B -ntp "$@"); }
# ui_deps: installs the web page's npm packages from the lockfile when ui/node_modules is missing.
ui_deps() { if [[ ! -d $REPO_ROOT/ui/node_modules ]]; then (cd "$REPO_ROOT/ui" && npm ci --no-audit --no-fund); fi; }

echo "== api: build and test =="
rm -rf "$REPO_ROOT/api/target/surefire-reports"
api_mvn package

echo "== ui: build and test =="
ui_deps
cd "$REPO_ROOT/ui"
rm -rf reports/junit
npx ng build
JEST_JUNIT_OUTPUT_DIR=reports/junit JEST_JUNIT_OUTPUT_NAME=junit.xml \
  JEST_JUNIT_CLASSNAME='{classname}' JEST_JUNIT_TITLE='{classname} › {title}' JEST_JUNIT_ANCESTOR_SEPARATOR=' › ' \
  npx jest --ci --reporters=default --reporters=jest-junit
