# 0002. Folder structure

**Status:** Accepted

**Date:** 2026-12-10

## Context

Weather has two parts, an API and a web page, each with its own stack (see
[0001](0001-tech-stack.md)). The factory gives each station a fence made of zones, so every file must belong to
exactly one zone, and the zones follow the folders.

## Decision

Both parts sit at the top of the repo:

- `api/`: the Spring Boot app that fetches public weather data when asked, works out the averages and serves them
  through the API. It stores no weather data. Package root `dev.weather.api`.
  - `api/src/main/`: source (zone `api-source`).
  - `api/src/test/`: tests (zone `api-tests`).
  - `api/pom.xml`: dependencies (zone `api-dependencies`).
  - `api/mvnw`, `api/mvnw.cmd`, `api/.mvn/`: the Maven wrapper (zone `build-and-ci`).
- `ui/`: the Angular web page where a user types in a zip code and a number of days and sees the averages. It gets
  all its data from the API at the relative path `/averages`.
  - `ui/src/` and `ui/public/`: source, except `*.spec.ts` (zone `ui-source`).
  - `ui/src/**/*.spec.ts`: Jest tests, kept beside the code they test (zone `ui-tests`).
  - `ui/package.json`: dependencies (zone `ui-dependencies`).
  - `ui/angular.json`, `ui/package-lock.json`: build files (zone `build-and-ci`).
  - Tool configs (`tsconfig*.json`, `jest.config.cjs`, `eslint.config.js`, `.dependency-cruiser.cjs`,
    `stryker.config.json`, `stryker-run.mjs`) sit in `ui/` (zone `operations`).
- `run-local.sh`: the local run script, at the top of the repo (zone `operations`).
- `docs/adr/`: decisions (zone `decisions`); `specs/`: specs (zone `specs`); other `docs/` and `README.md`: zone
  `docs`.
- `.factory-manager/` and `.claude/`: the factory itself (zone `factory`).
- Anything else, such as scripts, tools, docker files and CI workflows, belongs to the `operations` zone.

## Consequences

- Each part builds on its own from its folder. The root `.gitignore` (and each part's own) keeps build output and
  reports out of git.
- A feature that touches both parts changes files in both `api/` and `ui/` zones.
