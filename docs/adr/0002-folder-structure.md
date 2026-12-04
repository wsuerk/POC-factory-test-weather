# ADR 0002: Folder structure

**Status:** Accepted

**Date:** 2026-12-04

## Context

Weather has two parts with different stacks (see ADR 0001): a Spring Boot API and an Angular web page. The factory
fences each station's agent to zones of paths, so the folders need to make each part's source, tests and dependencies
easy to tell apart.

## Decision

Both parts sit at the top of the repo, each a self-contained project with its own build:

- `api/`: the Spring Boot app that fetches public weather data when asked, works out the averages and serves them
  through the API. It doesn't store weather data.
  - `api/src/main/`: application code and resources, under the `com.weather.api` package, one subpackage per feature.
  - `api/src/test/`: tests, including the ArchUnit rules in `com.weather.api.architecture`.
  - `api/pom.xml`: dependencies and build plugins. `api/mvnw`, `api/mvnw.cmd` and `api/.mvn/`: the Maven wrapper.
- `ui/`: the Angular web page where a user types in a zip code and a number of days and sees the averages.
  - `ui/src/` and `ui/public/`: application code and assets. Tests sit beside the code as `*.spec.ts` files.
  - `ui/package.json` and `ui/package-lock.json`: dependencies.
- `docs/adr/`: architecture decision records.
- `.factory-manager/` and `.claude/`: the factory that builds the product.

The factory's zones follow this layout: `api-source`, `api-tests`, `api-dependencies`, `ui-source`, `ui-tests` and
`ui-dependencies`, with the rest of each part's build set-up in `build-and-ci`.

## Consequences

- Each part builds, tests and lints on its own from its folder; the check scripts run both.
- Code shared between the parts, such as the shape of the averages, is defined twice: once in Java and once in
  TypeScript.
