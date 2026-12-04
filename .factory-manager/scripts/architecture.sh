#!/usr/bin/env bash
# Checks every part's architecture rules: ArchUnit for api/, dependency-cruiser for ui/.
# Runs only the ArchUnit rules (the `architecture` Maven profile), with their reports kept apart in
# api/target/architecture-reports, so it never runs the test suite or writes the test reports.
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

section "api: architecture (ArchUnit)"
mvnw -P architecture test

section "ui: architecture (dependency-cruiser)"
ui_deps
cd "$ROOT/ui"
npx depcruise src --config .dependency-cruiser.cjs
