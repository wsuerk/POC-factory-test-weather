# 1. Tech stack

**Status:** Accepted

**Date:** 2026-12-12

## Context

Weather is an API that fetches public weather data (Open-Meteo) when asked and returns running averages for a US zip
code, plus a simple web page where a user types in a zip code and a number of days. The architecture doc names the
stack for each part. The factory needs every part to build, test, lint and pass architecture and mutation checks from
one script each.

## Decision

- **API (`api/`):** Java 21 with Spring Boot 4 (Spring MVC), built with Maven through the committed Maven wrapper
  (`api/mvnw`, `api/.mvn/wrapper/`).
  - Unit tests: JUnit Jupiter (version 6, as Spring Boot manages it) with AssertJ, run by Surefire.
  - Scenario tests: Spring Boot tests, run by Failsafe.
  - Lint: Checkstyle (`api/config/checkstyle.xml`).
  - Architecture rules: ArchUnit.
  - Mutation testing: PIT with its JUnit 5 plugin, which also runs JUnit Jupiter 6.
- **Web page (`ui/`):** Angular 22 with TypeScript, built with npm; `ui/package-lock.json` is committed.
  - Unit tests: Jest with `jest-preset-angular` (zoneless), replacing the Vitest runner `ng new` sets up.
  - Scenario tests: Playwright (Chromium), against `ng serve` with the API mocked through `page.route`.
  - Lint: angular-eslint (`ng lint`).
  - Architecture rules: dependency-cruiser.
  - Mutation testing: Stryker with its Jest runner.
- **Toolchain versions:** Java 21 and Node 24 (npm 11).
- **Mutation minimum:** no build file holds one. The factory passes it in as `FM_MUTATION_MIN`: PIT takes it as
  `-DmutationThreshold`. Stryker 10's CLI rejects `--thresholds.break` as an unknown option, so `ui/stryker.config.mjs`
  reads the minimum from the environment and refuses to run without it.

## Consequences

- One JDK and one Node install cover the whole repo. The Maven wrapper pins Maven itself.
- Jest and Stryker's Jest runner are a well-trodden pair. Staying on Jest instead of Angular's Vitest builder keeps
  mutation testing simple.
- Playwright downloads a Chromium build the first time the tests run (`npx playwright install chromium`).
