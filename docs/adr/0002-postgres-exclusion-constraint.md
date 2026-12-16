# 0002: PostgreSQL with an exclusion constraint for BR1

**Status:** Proposed (2026-12-13). Confirm before stage 0.1.

## Context
BR1 requires that "a barber's appointments may not overlap", **enforced by the database, not only by the app**. An app-level check alone races when two customers book the same slot at the same moment.

## Decision
Use PostgreSQL. Store each appointment's occupied interval and add:

```sql
CREATE EXTENSION IF NOT EXISTS btree_gist;
ALTER TABLE appointment ADD CONSTRAINT no_overlap_per_barber
  EXCLUDE USING gist (barber_id WITH =, occupied tstzrange WITH &&)
  WHERE (status IN ('BOOKED', 'ARRIVED', 'COMPLETED'));
```

`occupied = [start, start + duration + buffer)`. Cancelled and no-show rows drop out of the constraint so their time frees up. Map the constraint violation (SQLSTATE `23P01`) to a 409 with `rule: BR1`.

Use Flyway for migrations and Testcontainers for integration tests.

## Consequences
- Double bookings are impossible even under concurrency or a bug in the slot engine.
- This ties us to PostgreSQL. H2 cannot emulate the constraint, so tests use Testcontainers.
- Low-cost managed Postgres options exist for hosting.
