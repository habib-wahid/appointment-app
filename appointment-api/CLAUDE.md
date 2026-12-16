# appointment-api

Spring Boot 4.2 · Java 25 (toolchain) · Gradle wrapper · Spring Modulith 2.2 · Lombok.

## Commands (run from this folder)

```bash
./gradlew build          # compile + all tests, including ModularityTests
./gradlew test --tests '*SlotEngine*'   # one test class
./gradlew bootRun        # run on :8080
./gradlew classes        # recompile before relaunching from the IDE (the IDE runs build/classes)
```

## Local owner login (until the database exists)

The single owner account comes from environment variables (ADR 0004). Never commit a real phone number, password or hash.

```bash
# BCrypt hash of your chosen dev password ($2y$ and $2a$ both work)
htpasswd -bnBC 10 "" 'your-dev-password' | tr -d ':\n'; echo

export SALON_OWNER_PHONE=01XXXXXXXXX
export SALON_OWNER_PASSWORD_HASH='$2y$10$...'               # single quotes: the hash contains $
export SALON_SECURITY_REMEMBER_ME_KEY="$(openssl rand -hex 32)"   # optional; random per start if unset
./gradlew bootRun
```

Without `SALON_OWNER_PHONE` / `SALON_OWNER_PASSWORD_HASH` the app starts, but every login fails (a warning is logged). Cookies are `Secure`; browsers accept them on `http://localhost`. Tests use a test-only hash set in the test class, not these variables.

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
├── identity       # admin login (A8)
└── shared         # OPEN module: error model (ProblemDetail, rule IDs); every module may use it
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
- Errors: RFC 9457 `ProblemDetail`. Business-rule violations: throw `shared.BusinessRuleViolationException.conflict("BR10", detail)` (409) or `.unprocessable(...)` (422), adding screen data with `.with("upcomingBookings", list)`. Other errors: `shared.ApiException` with a `code`. `shared.web.ApiExceptionHandler` renders them; do not write per-module handlers.
- Tests: name them by behaviour and requirement, e.g. `rejectsBookingWithinMinimumNotice_BR6`. Unit-test the slot engine with no Spring context. Use `@ApplicationModuleTest` for module integration tests.

## Not decided yet (do not assume; see docs/adr/README.md)

Database (proposed: PostgreSQL, ADR 0002 pending), persistence approach, migrations tool. Decided: owner login = session cookie (ADR 0004); SMS = dummy logging sender only, no real gateway yet; no barber access in phase 1.
