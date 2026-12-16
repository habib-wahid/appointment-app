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
booking ──▶ catalog, salon
notification ◀── events ── booking
reporting    ◀── events ── booking   (or read-only queries on booking's public API)
identity: no business dependencies (uses shared only)
shared: depends on no module; every module may use it
```

- `shared` is an **open** module (`@ApplicationModule(type = OPEN)`): any module may use any of its types, including sub-packages such as `shared.web`. A module that declares `allowedDependencies` must still list `"shared"` there (e.g. `allowedDependencies = { "shared" }` for `identity`); an explicit list without it fails `ModularityTests`. Keep it small: only cross-cutting, rule-free code goes here.

- `scheduling` holds no state of its own. It reads schedules, services and settings, and also reads existing appointments through a port that `booking` provides, so the cycle is broken with an interface that `scheduling` owns and `booking` implements.
- `booking` re-runs the slot check inside the same transaction as the insert. The DB exclusion constraint is the final guard (BR1).
- `notification` and `reporting` never call into `booking` to change anything. They react to events.

## Domain events (published by `booking`)

| Event | Raised when | Consumers |
|---|---|---|
| `AppointmentBooked` | A booking is created online, as a walk-in or by phone | notification (N1, schedule N2), reporting |
| `AppointmentRescheduled` | Old appointment cancelled + new one booked | notification (N1) |
| `AppointmentCancelled` | Customer or owner cancels | notification (N1), reporting |
| `AppointmentStatusChanged` | Arrived / Completed / NoShow | reporting |

Use `@ApplicationModuleListener` so listeners run after commit and are persisted through the Modulith event publication registry once JPA is added.
