#!/usr/bin/env bash
# Shared by the check scripts: the repo root, and helpers that run each part's own tool from a fresh checkout.
# The parts: api/ (Java, Spring Boot, Maven wrapper) and ui/ (Angular, TypeScript, npm).

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
export ROOT

# mvnw ARGS...: runs the api's Maven wrapper in api/ (through sh, so a missing exec bit doesn't matter).
mvnw() {
  (cd "$ROOT/api" && sh ./mvnw -B -ntp "$@")
}

# ui_deps: installs the ui's npm packages from package-lock.json when they are missing or out of date.
ui_deps() {
  if [[ ! -f "$ROOT/ui/node_modules/.package-lock.json" ||
    "$ROOT/ui/package-lock.json" -nt "$ROOT/ui/node_modules/.package-lock.json" ]]; then
    (cd "$ROOT/ui" && npm ci --no-audit --no-fund)
  fi
}

# section TITLE: prints a heading for the next part of the output.
section() {
  printf '\n== %s ==\n' "$1"
}
