#!/usr/bin/env bash
# Mutation-tests every part: PIT for api/, Stryker for ui/. Fails when a part's mutation score is under the
# factory's mutation minimum, FM_MUTATION_MIN, which the app sets. The build files hold no threshold of their own.
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

FM_MUTATION_MIN="${FM_MUTATION_MIN:-80}"

section "api: mutation (PIT, minimum $FM_MUTATION_MIN)"
mvnw test-compile org.pitest:pitest-maven:mutationCoverage -DmutationThreshold="$FM_MUTATION_MIN"

section "ui: mutation (Stryker, minimum $FM_MUTATION_MIN)"
ui_deps
cd "$ROOT/ui"
node stryker-run.mjs --thresholds.break "$FM_MUTATION_MIN"
