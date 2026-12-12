#!/usr/bin/env bash
# Checks every part's architecture rules (ADR 0003); passes or fails on the exit code alone.
#   api/  ArchUnit rules in the `architecture` test package, run through the `architecture` Maven profile, which runs
#         only those classes and keeps their reports in api/target/architecture-reports (not the test reports).
#   ui/   dependency-cruiser rules in ui/.dependency-cruiser.cjs
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

echo "== api: ArchUnit"
(cd api && ./mvnw -B -Parchitecture test)

ensure_ui_deps
echo "== ui: dependency-cruiser"
(cd ui && npx depcruise src --config .dependency-cruiser.cjs)
