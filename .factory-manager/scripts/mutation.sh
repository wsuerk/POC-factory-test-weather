#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"

# The factory's mutation minimum (percent); the app sets FM_MUTATION_MIN.
FM_MUTATION_MIN="${FM_MUTATION_MIN:-80}"

ensure_ui_deps() {
  if [ ! -d "$ROOT/ui/node_modules" ]; then
    (cd "$ROOT/ui" && npm ci --no-audit --no-fund)
  fi
}

echo "== api: PIT mutation testing =="
(cd "$ROOT/api" && sh ./mvnw -B test-compile org.pitest:pitest-maven:mutationCoverage \
  "-DmutationThreshold=$FM_MUTATION_MIN")

echo "== ui: Stryker mutation testing =="
ensure_ui_deps
# Stryker's own CLI has no threshold option, so ui/stryker-run.mjs takes --thresholds.break and passes it to Stryker.
(cd "$ROOT/ui" && node stryker-run.mjs --thresholds.break "$FM_MUTATION_MIN")
