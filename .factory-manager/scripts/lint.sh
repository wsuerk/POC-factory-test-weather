#!/usr/bin/env bash
# Lints every part; passes or fails on the exit code alone and runs no tests.
#   api/  Checkstyle (api/config/checkstyle.xml), main and test sources
#   ui/   angular-eslint (ui/eslint.config.js), src/ and e2e/
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

echo "== api: Checkstyle"
(cd api && ./mvnw -B checkstyle:check)

ensure_ui_deps
echo "== ui: ESLint"
(cd ui && npx ng lint)
