#!/usr/bin/env bash
# Shared by the check scripts: moves to the repo root and installs the web page's npm packages when needed.
# Sourced, not run on its own.

cd "$(dirname "${BASH_SOURCE[0]}")/../.."

# ensure_ui_deps: run `npm ci` in ui/ when node_modules is missing or older than package-lock.json.
ensure_ui_deps() {
  if [[ ! -f ui/node_modules/.package-lock.json || ui/package-lock.json -nt ui/node_modules/.package-lock.json ]]; then
    echo "== ui: npm ci"
    (cd ui && npm ci --no-audit --no-fund)
  fi
}
