# 3. Code structure and test conventions

**Status:** Accepted

**Date:** 2026-12-12

## Context

Agents write the code, a station at a time, inside fences. They need a structure they can follow without asking, and
checks that hold them to it. The scenario tests and unit tests belong to different stations, so the factory has to be
able to tell them apart by name and place alone.

## Decision

### Coding-standards baseline

- **Single responsibility:** each class or component does one thing.
- **The Law of Demeter:** talk to collaborators, not to their collaborators.
- **Feature slicing:** organise by feature. Features don't reach into each other's internals.
- **Hexagonal architecture (ports and adapters)** in back-end code.
- **Don't reinvent the wheel:** use what the framework or a very common library provides.

### API (`api/`, Spring Boot)

Package by feature under `dev.weather.<feature>`. Inside each feature:

- `domain`: the pure model and rules. It imports nothing outside the JDK and the domain: no Spring, no adapters.
- `application`: the use cases and the ports (interfaces) they need.
- `adapters/in`: thin web controllers that do HTTP mapping only, plus the feature's `@RestControllerAdvice`, which
  maps its errors to HTTP responses.
- `adapters/out`: outbound clients and persistence, implementing the application's ports.

The example slice is `dev.weather.greeting`. `GET /greeting?name=Ada` returns `{"message":"Hello, Ada!"}`, and a blank
name returns a 400 problem response.

ArchUnit rules in the `dev.weather.architecture` test package (`*Rules` classes) enforce this:

- The domain depends on nothing outside the domain: no Spring, no adapters.
- The application doesn't depend on adapters.
- Controllers (`adapters/in`) don't call outbound adapters (`adapters/out`).
- Features don't depend on other features' internals. A feature may use another feature's `application` layer (its
  use cases and ports) and the `domain` types those return, never its adapters.
- Classes that start a Spring context are named `*IT`, and `*Test` classes start none.

### Web page (`ui/`, Angular)

- Organise by feature. `src/app/features/<feature>/` holds:
  - its components (the page is `<name>-page.ts`);
  - a data-access service that makes its HTTP calls with `HttpClient`;
  - its model types;
  - its unit specs.
- `app.ts` is the shell only: layout and the router outlet. `app.routes.ts` lazy-loads each feature's page, and
  `app.config.ts` holds the providers.
- The example slice is `features/greeting`.

dependency-cruiser rules in `ui/.dependency-cruiser.cjs` enforce this:

- Features don't import each other.
- The shell makes no HTTP calls: `app.ts` and `app.routes.ts` don't import `@angular/common/http`. `app.config.ts`
  may import it, only to register `provideHttpClient`.
- The shell holds no feature code, and the routes load only feature pages.
- `src/app/` holds no other code.
- There are no circular imports.

### Tests

- **Scenario tests are the test-writer's and unit tests are the implementer's.** The names are the fence.
- **API:**
  - Scenario tests end in `IT` (or sit in an `it` package) and run with Failsafe.
  - Unit tests end in `Test`, start no Spring context and run with Surefire.
  - Any test that starts a Spring context (`@SpringBootTest`, `@WebMvcTest`, `@DataJpaTest` and the like) is a `*IT`.
- **Web page:**
  - Scenario tests are Playwright tests in `ui/e2e/`. They mock the API with `page.route` and never touch the network.
  - Unit tests are Jest `*.spec.ts` files next to the code.
- **Zones:** each part's tests are split into zones that don't overlap: `scenario-tests`, `unit-tests` and
  `architecture-rules`.
  - The test-writer writes only `scenario-tests`.
  - The implementer writes `source` and `unit-tests`.
  - No agent writes `architecture-rules`.
- **Reports:** `build-and-test.sh` runs `./mvnw verify` (Surefire and Failsafe), Jest and Playwright. It is the only
  script that writes the JUnit reports `test-reports` names:
  - `api/target/surefire-reports/`
  - `api/target/failsafe-reports/`
  - `ui/reports/junit/`
- **Mutation testing runs on unit tests only.**
  - PIT targets `*Test` classes and excludes `*IT` and the architecture rules.
  - Stryker runs the unit `*.spec.ts` files, never `e2e/`.
  - Code that only scenario tests cover counts as not covered.
  - Bootstrap wiring with no logic (`WeatherApplication`, `main.ts`, `app.config.ts`) is left out of mutation.
  - The minimum comes from `FM_MUTATION_MIN`.
  - With `FM_MUTATION_SINCE` set, only the source files changed since that commit are mutated.

## Consequences

- An agent can tell from a file's name and place which station owns it, and the guard holds it to that.
- New features copy the greeting slice's shape. The architecture check fails a change that breaks it.
