#!/usr/bin/env bash
# Checks every part's architecture rules. Runs only the rules, not the test suite, and writes no JUnit reports
# where test-reports looks.
#   api/  ArchUnit rules in dev.weather.api.ArchitectureTest (reports go to api/target/architecture-reports)
#   ui/   dependency-cruiser rules in ui/.dependency-cruiser.cjs
set -euo pipefail
REPO_ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
# api_mvn ARGS...: the API's Maven wrapper, run in api/ through sh since the exec bit may not survive a checkout.
api_mvn() { (cd "$REPO_ROOT/api" && sh ./mvnw -B -ntp "$@"); }
# ui_deps: installs the web page's npm packages from the lockfile when ui/node_modules is missing.
ui_deps() { if [[ ! -d $REPO_ROOT/ui/node_modules ]]; then (cd "$REPO_ROOT/ui" && npm ci --no-audit --no-fund); fi; }

echo "== api: ArchUnit =="
api_mvn test -Dtest=ArchitectureTest \
  -Dtest.reports.dir=target/architecture-reports

echo "== ui: dependency-cruiser =="
ui_deps
cd "$REPO_ROOT/ui"
npx depcruise src --config .dependency-cruiser.cjs
