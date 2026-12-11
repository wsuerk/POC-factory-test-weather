# 0001. Tech stack

**Status:** Accepted

**Date:** 2026-12-10

## Context

Weather is an API with a simple web page. It fetches public weather readings from Open-Meteo when asked and returns
running averages (temperature, rainfall, wind, humidity) for a US zip code over the last 1 to 30 days. It stores no
weather data. The factory needs a stack for each part that it can build, test, lint, architecture-check and
mutation-test from a script.

## Decision

- **API (`api/`):** Java 21 with Spring Boot (4.x), built with Maven through the committed Maven wrapper
  (`api/mvnw`, `api/.mvn/wrapper/`).
  - Tests: JUnit 5 with AssertJ (`spring-boot-starter-test`). Surefire writes JUnit XML to
    `api/target/surefire-reports/`.
  - Lint: Checkstyle with the Google checks; any warning fails.
  - Architecture: ArchUnit rules in `dev.weather.api.ArchitectureTest`.
  - Mutation testing: PIT (`pitest-maven` with the JUnit 5 plugin).
- **Web page (`ui/`):** Angular (22) with TypeScript, built with npm. `ui/package-lock.json` is committed.
  - Tests: Jest through `jest-preset-angular`, in place of the Angular CLI's default test runner, so that Stryker can
    run them. `jest-junit` writes JUnit XML to `ui/reports/junit/`.
  - Lint: ESLint with angular-eslint and typescript-eslint.
  - Architecture: dependency-cruiser rules in `ui/.dependency-cruiser.cjs`.
  - Mutation testing: Stryker with its Jest runner, started through `ui/stryker-run.mjs`, which takes the break
    threshold on the command line (`--thresholds.break`).
- **Data source:** Open-Meteo, called by the API on each request. It needs no API key and requires CC BY 4.0 credit.
- The factory's check scripts in `.factory-manager/scripts/` run every part. The mutation minimum comes from the
  factory (`FM_MUTATION_MIN`); build files hold no mutation thresholds.

## Consequences

- Building the API needs only a JDK 21; the wrapper fetches Maven. Building the web page needs Node.js and npm.
- `ng test` is not used; `npm test` runs Jest.
- Each part has its own build, so the check scripts run them one after the other.
