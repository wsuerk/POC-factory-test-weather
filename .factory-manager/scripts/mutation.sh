#!/usr/bin/env bash
# Mutation testing on unit tests only; passes or fails on the exit code alone.
#   api/  PIT: mutates dev.weather classes against the *Test classes (never *IT or the architecture rules)
#   ui/   Stryker: mutates src/ against the unit *.spec.ts files (never e2e/)
# FM_MUTATION_MIN (required): the minimum mutation score, in percent.
# FM_MUTATION_SINCE (optional): a commit; only the source files changed since it are mutated, and the check passes
# when none changed. Without it, every part is mutated in full.
set -euo pipefail
: "${FM_MUTATION_MIN:?FM_MUTATION_MIN is required: the minimum mutation score, in percent}"
export FM_MUTATION_MIN
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

run_api=1; run_ui=1; api_classes=(); ui_files=()
if [[ -n ${FM_MUTATION_SINCE:-} ]]; then
  if ! git rev-parse --verify --quiet "$FM_MUTATION_SINCE^{commit}" >/dev/null; then
    echo "FM_MUTATION_SINCE is not a commit: $FM_MUTATION_SINCE" >&2
    exit 1
  fi
  # Changed since the commit (committed or not, and new files) and still present.
  mapfile -t changed < <(
    { git diff --name-only --diff-filter=d "$FM_MUTATION_SINCE" -- api/src/main/java ui/src
      git ls-files --others --exclude-standard -- api/src/main/java ui/src; } | sort -u)
  for f in "${changed[@]}"; do
    case $f in
      api/src/main/java/*.java) c=${f#api/src/main/java/}; c=${c%.java}; api_classes+=("${c//\//.}*") ;;
      ui/src/main.ts | ui/src/app/app.config.ts | ui/src/*.spec.ts) ;;
      ui/src/*.ts) ui_files+=("${f#ui/}") ;;
    esac
  done
  ((${#api_classes[@]})) || run_api=0
  ((${#ui_files[@]})) || run_ui=0
  if ((!run_api && !run_ui)); then
    echo "No source files changed since $FM_MUTATION_SINCE: nothing to mutate."
    exit 0
  fi
fi

if ((run_api)); then
  echo "== api: PIT (minimum ${FM_MUTATION_MIN}%)"
  pit_args=("-DmutationThreshold=$FM_MUTATION_MIN")
  if ((${#api_classes[@]})); then
    pit_args+=("-DtargetClasses=$(IFS=,; echo "${api_classes[*]}")" -DfailWhenNoMutations=false)
  fi
  (cd api && ./mvnw -B test-compile org.pitest:pitest-maven:mutationCoverage "${pit_args[@]}")
fi

if ((run_ui)); then
  ensure_ui_deps
  echo "== ui: Stryker (minimum ${FM_MUTATION_MIN}%)"
  # Stryker's CLI has no break-threshold flag: ui/stryker.config.mjs reads FM_MUTATION_MIN, exported above.
  stryker_args=()
  if ((${#ui_files[@]})); then
    stryker_args+=(--mutate "$(IFS=,; echo "${ui_files[*]}")")
  fi
  (cd ui && npx stryker run "${stryker_args[@]}")
fi
