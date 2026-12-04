# ADR 0001: Tech stack

**Status:** Accepted

**Date:** 2026-12-04

## Context

Weather is an API, with a simple web page, that fetches public weather readings from Open-Meteo when asked and
returns running averages of temperature, rainfall, wind and humidity for a US zip code over the last few days. The
factory builds it with agent stations that build, test, lint and check architecture and mutation scores, so each part
needs a well-known toolchain with a test runner that writes JUnit XML reports, a linter, an architecture-rule tool and
a mutation-testing tool.

## Decision

- **API (`api/`):** Java 21 with Spring Boot (4.2), built with Maven through the committed Maven wrapper (`./mvnw`,
  `.mvn/wrapper/`).
  - Tests: JUnit 5 with Spring Boot's test support (MockMvc). Surefire writes JUnit XML to
    `api/target/surefire-reports/`.
  - Lint: Checkstyle, with the rules in `api/checkstyle.xml`.
  - Architecture: ArchUnit, with the rules in `api/src/test/java/com/weather/api/architecture/ArchitectureTest.java`,
    run alone through the `architecture` Maven profile.
  - Mutation: PIT (`pitest-maven` with the JUnit 5 plugin). The threshold comes from the factory's mutation minimum on
    the command line, not from `pom.xml`.
- **Web page (`ui/`):** Angular (22) with TypeScript, built with npm. `package-lock.json` is committed.
  - Tests: Angular's unit-test builder with Vitest and jsdom. The test run writes JUnit XML to
    `ui/test-results/junit.xml`.
  - Lint: ESLint with angular-eslint (`ui/eslint.config.js`).
  - Architecture: dependency-cruiser, with the rules in `ui/.dependency-cruiser.cjs`.
  - Mutation: Stryker, running `ng test` through its command runner (`ui/stryker.config.json`). The CLI has no flag
    for the breaking threshold, so `ui/stryker-run.mjs` takes `--thresholds.break` and calls Stryker's API.

The factory's check scripts in `.factory-manager/scripts/` run each of these for both parts.

## Consequences

- Building needs a JDK 21 and Node.js with npm. Maven itself comes from the wrapper.
- The API and the web page are built, tested and deployed separately; the web page calls the API over HTTP.
- Stryker's command runner runs the whole `ng test` suite for each mutant. That is fast enough for a small page; if
  the page grows, a Vitest-native Stryker runner may be worth a later ADR.
