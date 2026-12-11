#!/usr/bin/env bash
# Mutation-tests every part, failing when the score is under the factory's mutation minimum, FM_MUTATION_MIN
# (a percentage, 0-100; 60 when unset). Writes no JUnit reports where test-reports looks.
#   api/  PIT       -> api/target/pit-reports
#   ui/   Stryker   -> ui/reports/mutation
set -euo pipefail
REPO_ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
# api_mvn ARGS...: the API's Maven wrapper, run in api/ through sh since the exec bit may not survive a checkout.
api_mvn() { (cd "$REPO_ROOT/api" && sh ./mvnw -B -ntp "$@"); }
# ui_deps: installs the web page's npm packages from the lockfile when ui/node_modules is missing.
ui_deps() { if [[ ! -d $REPO_ROOT/ui/node_modules ]]; then (cd "$REPO_ROOT/ui" && npm ci --no-audit --no-fund); fi; }
FM_MUTATION_MIN=${FM_MUTATION_MIN:-60}

echo "== api: PIT (minimum $FM_MUTATION_MIN%) =="
api_mvn test-compile org.pitest:pitest-maven:mutationCoverage "-DmutationThreshold=$FM_MUTATION_MIN"

echo "== ui: Stryker (minimum $FM_MUTATION_MIN%) =="
ui_deps
cd "$REPO_ROOT/ui"
node stryker-run.mjs --thresholds.break "$FM_MUTATION_MIN"
