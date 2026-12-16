# 0002: PostgreSQL with an exclusion constraint for BR1

**Status:** Accepted (2026-12-17). Proposed 2026-12-13; accepted when the user asked to integrate the database (backlog 0.1).

## Context
BR1 requires that "a barber's appointments may not overlap", **enforced by the database, not only by the app**. An app-level check alone races when two customers book the same slot at the same moment.

## Decision
Use PostgreSQL. Store each appointment's occupied interval and add:

```sql
CREATE EXTENSION IF NOT EXISTS btree_gist;
ALTER TABLE appointment ADD CONSTRAINT no_overlap_per_barber
  EXCLUDE USING gist (barber_id WITH =, occupied WITH &&)
  WHERE (status IN ('BOOKED', 'ARRIVED', 'COMPLETED'));
```

`occupied` is a `tstzrange` column: `[start, start + duration + buffer)`. Cancelled and no-show rows drop out of the constraint so their time frees up. Map the constraint violation (SQLSTATE `23P01`) to a 409 with `rule: BR1`.

Use Spring Data JPA for persistence, Flyway for migrations and Testcontainers for integration tests.

Backlog 0.1 installs `btree_gist` (`V1__init.sql`). Backlog 2.6 creates the `appointment` table with this constraint.

## Consequences
- Double bookings are impossible even under concurrency or a bug in the slot engine.
- This ties us to PostgreSQL. H2 cannot emulate the constraint, so tests use Testcontainers.
- Low-cost managed Postgres options exist for hosting.
- Modules own their tables and do not use foreign keys to each other's tables (see `docs/architecture/modules.md`). Ids such as `barber_id` are checked through the owning module's API; the BR1 constraint does not depend on foreign keys.
