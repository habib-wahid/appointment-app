# appointment-api

Spring Boot 4.2 · Java 25 (toolchain) · Gradle wrapper · Spring Modulith 2.2 · Lombok.

## Commands (run from this folder)

```bash
./gradlew build          # compile + all tests, including ModularityTests (needs Docker)
./gradlew test --tests '*SlotEngine*'   # one test class
./gradlew bootRun        # run on :8080; starts Postgres from compose.yaml (needs Docker)
./gradlew classes        # recompile before relaunching from the IDE (the IDE runs build/classes)
```

## Database (ADR 0002)

PostgreSQL 17. Docker must be running, both for local runs and for tests.

- **Local run:** `./gradlew bootRun` starts the `postgres` service in `compose.yaml` through Spring Boot's Docker Compose support (`spring-boot-docker-compose`, development only) and connects to it. Postgres stops when the app stops; the data stays in the `salon-pgdata` volume. Without Gradle (e.g. from the IDE): `docker compose up -d` first. Wipe the data with `docker compose down -v`.
- **Own database:** set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` and `SPRING_DOCKER_COMPOSE_ENABLED=false`. Defaults are dev-only (`jdbc:postgresql://localhost:5432/salon`, `salon` / `salon`). Real credentials only through the environment, never in a file.
- **Schema:** Flyway migrations in `src/main/resources/db/migration` (`V<n>__<what>.sql`). Never edit a migration that has been merged; add a new one. Hibernate runs with `ddl-auto: validate`, so entities must match the migrations. `open-in-view` is off.
- **Time:** `timestamptz` columns, mapped to `Instant`; Hibernate binds in UTC (`hibernate.jdbc.time_zone`).
- **BR1:** `V1__init.sql` installs `btree_gist`. The `appointment` table and its `EXCLUDE USING gist (barber_id WITH =, occupied WITH &&)` constraint come with backlog 2.6 (ADR 0002). For 2.6:
  - `timestamptz + interval` is not immutable, so a generated column cannot compute the end from a duration. Store `start_at` and `occupied_until` (buffer from settings already added, BR4), add `CHECK (occupied_until > start_at)`, and use `tstzrange(start_at, occupied_until, '[)')` as a generated column or directly in the constraint.
  - Store status with `@Enumerated(EnumType.STRING)` and add a `CHECK` listing the five values, so the constraint's `WHERE (status IN ('BOOKED', 'ARRIVED', 'COMPLETED'))` cannot silently miss a row.
  - `saveAndFlush` (or flush) inside the booking transaction so the violation surfaces there. Map only SQLSTATE `23P01` / constraint `no_overlap_per_barber` to a 409 with `rule: BR1`, not every data-integrity error.
- **Tests:** any test that starts a Spring context with the database adds `@Import(TestcontainersConfiguration.class)` (a `postgres:17` container with `@ServiceConnection`; Flyway migrates it). Plain unit tests and `@WebMvcTest` slices need no database. Never use H2: it has no exclusion constraints.

## Local owner login (from config until the owner account moves to the database)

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

Decided: PostgreSQL + Spring Data JPA + Flyway + Testcontainers (ADR 0002); owner login = session cookie (ADR 0004); SMS = dummy logging sender only, no real gateway yet; no barber access in phase 1.
