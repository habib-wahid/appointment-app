# Module map

The backend is a modular monolith (see ADR 0001). Each module is a direct subpackage of `com.salon.appointment_api`, and `ModularityTests` checks the boundaries.

## Ownership

| Module | Owns | Features | Rules |
|---|---|---|---|
| `salon` | Salon profile, time zone, opening hours, holidays, rule settings | A3 | BR3, BR4, BR5, BR6, BR7, BR10, BR11 (values) |
| `catalog` | Services (name, price, duration, active) | C1, A1 | — |
| `staff` | Barbers, weekly working hours, off day, leave, time blocks | A2, A7 | — |
| `scheduling` | Slot engine: computes free slots, picks "any available" | C2, C3 | BR2, BR3, BR8 |
| `booking` | Appointments, booking code, status lifecycle, walk-ins, cancel/reschedule, phone limit | C4, C5, C6, A4, A5, A6 | BR1, BR6, BR7, BR9, BR10, BR11 |
| `notification` | SMS port (dummy logging sender for now), templates (Bangla/English), reminder scheduling | N1, N2, C5 (SMS part) | — |
| `reporting` | Read-only aggregates for the dashboard | R1 | Only Completed counts as revenue |
| `identity` | Admin user, password login, securing `/api/admin/**` | A8 | — |
| `shared` | Cross-cutting building blocks: the API error model (`ProblemDetail` with `rule` / `code`, `BusinessRuleViolationException`, `ApiException`, the global exception handler). No business logic. | — | — |

## Allowed dependencies

```
booking ──▶ scheduling ──▶ staff, catalog, salon
staff ──▶ salon   (the salon's zone, to store time blocks as wall-clock times per date; salon must therefore never depend on staff: use an event or a salon-owned port if it needs barber data)
booking ──▶ staff, catalog, salon   (staff: the UpcomingBookingsCheck port it implements, and barber names)
notification ◀── events ── booking
reporting    ◀── events ── booking   (or read-only queries on booking's public API)
identity: no business dependencies (uses shared only)
shared: depends on no module; every module may use it
```

- `shared` is an **open** module (`@ApplicationModule(type = OPEN)`): any module may use any of its types, including sub-packages such as `shared.web`. A module that declares `allowedDependencies` must still list `"shared"` there (e.g. `allowedDependencies = { "shared" }` for `identity`); an explicit list without it fails `ModularityTests`. Keep it small: only cross-cutting, rule-free code goes here.

- `scheduling` holds no state of its own. Its public API is `scheduling.Availability` (2.6): free slots, the re-check of one start (`isFree`), the BR8 assignment (`assign`) and the window's day states, built from `salon.Salons`, `staff.Barbers` and the `OccupiedIntervals` port; `scheduling.web` uses `catalog.Services` for the service duration. `allowedDependencies = { shared, salon, staff, catalog }`. It reads existing appointments through a port that `booking` provides, so the cycle is broken with an interface that `scheduling` owns and `booking` implements.
- `staff` owns the port `UpcomingBookingsCheck` (which of a barber's upcoming bookings fall on given dates or overlap a time range) and asks it before saving new leave (A2). `booking` implements it in 2.6, so `booking ──▶ staff` (the port's types only); until then `staff` uses the port's built-in `NONE`. It also asks it (`bookingsOverlapping`) before saving a time block (A7). `booking` serializes against leave and time-block saves through a row lock offered by `staff.Barbers` (2.6), never by SQL on `barber`. Its public read API for scheduling is `staff.Barbers` (`activeInOrder`, `schedule`; `BarberDaySchedule.timeBlocks` maps onto `BarberDay.timeBlocks`).
- `booking` re-runs the slot check inside the same transaction as the insert. The DB exclusion constraint is the final guard (BR1).
- `notification` and `reporting` never call into `booking` to change anything. They react to events.

## Persistence (ADR 0002)

- Each module owns its tables. Its entities and repositories live in its `internal/` package, and no other module reads or writes those tables, not even with native SQL (e.g. `reporting` reads appointments through `booking`'s public API). `ModularityTests` cannot see SQL, so reviewers check `@Query` and `JdbcTemplate` code by hand.
- No joins and no foreign keys across modules' tables. That includes `salon_id`: other modules' tables carry it without a foreign key to `salon (id)`. Refer to another module's aggregate by id only (e.g. `barber_id uuid`), and fetch its data through that module's public API.
- Every aggregate table has a `salon_id` column (the `salon` table's own `id` is the salon id).
- One Flyway migration history for the whole app (`db/migration`). Each migration's opening comment names its owning module and backlog item; name tables after the module's concepts (`appointment`, `barber`, `service`).

## Domain events (published by `booking`)

| Event | Raised when | Consumers |
|---|---|---|
| `AppointmentBooked` | A booking is created online, as a walk-in or by phone | notification (N1, schedule N2), reporting |
| `AppointmentRescheduled` | Old appointment cancelled + new one booked | notification (N1) |
| `AppointmentCancelled` | Customer or owner cancels | notification (N1), reporting |
| `AppointmentStatusChanged` | Arrived / Completed / NoShow | reporting |

Use `@ApplicationModuleListener` so listeners run after commit. JPA is in place (0.1), but the Modulith event publication registry (`spring-modulith-starter-jpa` plus its `event_publication` table migration) is not added yet: add it with the first event listener, so events survive a crash. With `ddl-auto: validate`, create `event_publication` through a Flyway migration copied from the Modulith version in use (the 2.x schema has more columns than older examples), and leave Modulith's own schema initialization off.
