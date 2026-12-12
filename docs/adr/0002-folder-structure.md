# 2. Folder structure

**Status:** Accepted

**Date:** 2026-12-12

## Context

The repo holds two parts with different stacks (ADR 0001), plus the factory's own files. The factory gives each kind
of file to one zone so each station can write only what it owns.

## Decision

Both parts sit at the top of the repo, each a self-contained project with its own build:

| Path | What it holds |
|---|---|
| `api/` | The Spring Boot API: `pom.xml`, the Maven wrapper, `src/main/` and `src/test/`, `config/checkstyle.xml` |
| `ui/` | The Angular web page: `package.json`, `angular.json`, `src/`, `public/`, `e2e/` and the tool configs |
| `run-local.sh` | The one-command local run of both parts (written by the operations line) |
| `specs/` | The specs features are built from |
| `docs/adr/` | Architecture decision records |
| `.factory-manager/`, `.claude/` | The factory: its definition, roles, guardrails and check scripts |

The zones in `.factory-manager/factory.yaml` follow this layout, split per part:

- **`api-source`:** `api/src/main/**`.
- **`api-unit-tests`:** every other test under `api/src/test/**`.
- **`api-scenario-tests`:** `*IT.java` classes and the `it` package.
- **`api-architecture-rules`:** the `architecture` test package.
- **`api-dependencies`:** `api/pom.xml`.
- **`ui-source`:** `ui/src/**` and `ui/public/**`, except specs.
- **`ui-unit-tests`:** `ui/src/**/*.spec.ts`.
- **`ui-scenario-tests`:** `ui/e2e/**`.
- **`ui-architecture-rules`:** `ui/.dependency-cruiser.cjs`.
- **`ui-dependencies`:** `ui/package.json`.
- **`build-and-ci`:** the Maven wrapper, `ui/angular.json` and `ui/package-lock.json`.
- **`operations`:** everything else (tool configs, root scripts, pipelines, `.gitignore`).

Build output stays inside each part and is ignored: `api/target/` holds the Maven build and its test, architecture and
PIT reports. Under `ui/`, the ignored output is `node_modules/`, `dist/`, `.angular/`, `reports/` (the JUnit reports
and the Stryker report), `.stryker-tmp/` and `test-results/`.

## Consequences

- Each part builds on its own with its own tool (`cd api && ./mvnw verify`, `cd ui && npm test`). The check scripts
  under `.factory-manager/scripts/` run every part.
- Adding a part means adding its folder, its zones and a section in each check script.
