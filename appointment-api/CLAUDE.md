# appointment-api

Spring Boot 4.2 · Java 25 (toolchain) · Gradle wrapper · Spring Modulith 2.2 · Lombok.

## Commands (run from this folder)

```bash
./gradlew build          # compile + all tests, including ModularityTests
./gradlew test --tests '*SlotEngine*'   # one test class
./gradlew bootRun        # run on :8080
./gradlew classes        # recompile before relaunching from the IDE (the IDE runs build/classes)
```

## Package layout

Base package `com.salon.appointment_api`. Each direct subpackage is a Spring Modulith **application module**:

```
com.salon.appointment_api
├── catalog        # services: name, price, duration (C1, A1)
├── staff          # barbers, working hours, off days, leave, time blocks (A2, A7)
├── salon          # salon profile, opening hours, holidays, rule settings (A3, BR3–BR7, BR10, BR11)
├── scheduling     # slot engine: free slots, "any available" (C2, C3, BR2, BR3, BR8)
├── booking        # appointments, statuses, walk-ins, cancel/reschedule (C4–C6, A4–A6, BR1, BR6, BR7, BR9–BR11)
├── notification   # SMS confirmation and reminders (N1, N2)
├── reporting      # dashboard numbers (R1)
└── identity       # admin login (A8)
```

`docs/architecture/modules.md` at the repo root has the dependency rules.

Inside a module:

- Top-level package = the public API: application services, DTOs (records), and the events other modules may use.
- `internal/` = entities, repositories, mappers and helpers. Other modules must not import from it. `ModularityTests` fails the build if they do.
- `web/` = REST controllers for this module.
- Modules talk through public services for synchronous queries, and through **domain events** (`@ApplicationModuleListener`) for side effects such as SMS and reporting.

## Conventions

- DTOs and events are Java `record`s. Entities use Lombok `@Getter` plus explicit factory methods, not `@Data`.
- Money: `BigDecimal` in BDT, scale 2. Durations: `java.time.Duration`. Instants are stored in UTC, and slot math uses `ZoneId.of("Asia/Dhaka")` via the salon settings.
- Every aggregate root has a `salonId` (multi-salon readiness).
- REST: `/api/public/**` for the customer booking page, no auth. `/api/admin/**` for the owner, auth required.
- Errors: RFC 9457 `ProblemDetail`. Business-rule violations return 409 or 422 and include the rule ID, e.g. `"rule": "BR10"`.
- Tests: name them by behaviour and requirement, e.g. `rejectsBookingWithinMinimumNotice_BR6`. Unit-test the slot engine with no Spring context. Use `@ApplicationModuleTest` for module integration tests.

## Not decided yet (do not assume; see docs/adr/README.md)

Database (proposed: PostgreSQL, ADR 0002 pending), persistence approach, migrations tool. Decided: owner login = session cookie (ADR 0004); SMS = dummy logging sender only, no real gateway yet; no barber access in phase 1.
