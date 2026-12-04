#!/usr/bin/env bash
# Lints every part: Checkstyle for api/, ESLint (angular-eslint) for ui/. Passes or fails on the exit code alone.
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

section "api: lint (Checkstyle)"
mvnw checkstyle:check

section "ui: lint (ESLint)"
ui_deps
cd "$ROOT/ui"
npx ng lint
