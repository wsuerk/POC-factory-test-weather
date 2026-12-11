#!/usr/bin/env bash
# Lints every part, failing on any finding. Runs no tests.
#   api/  Checkstyle (Google style, warnings fail)
#   ui/   ESLint with angular-eslint
set -euo pipefail
REPO_ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
# api_mvn ARGS...: the API's Maven wrapper, run in api/ through sh since the exec bit may not survive a checkout.
api_mvn() { (cd "$REPO_ROOT/api" && sh ./mvnw -B -ntp "$@"); }
# ui_deps: installs the web page's npm packages from the lockfile when ui/node_modules is missing.
ui_deps() { if [[ ! -d $REPO_ROOT/ui/node_modules ]]; then (cd "$REPO_ROOT/ui" && npm ci --no-audit --no-fund); fi; }

echo "== api: checkstyle =="
api_mvn checkstyle:check

echo "== ui: eslint =="
ui_deps
cd "$REPO_ROOT/ui"
npx eslint . --max-warnings=0
