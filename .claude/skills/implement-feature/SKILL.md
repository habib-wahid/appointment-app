---
name: implement-feature
description: End-to-end workflow for building one phase-1 feature or backlog item (C1–C6, A1–A8, N1–N2, R1, or a backlog number like 2.4) in the salon appointment backend. Use when the user asks to implement, build or start a feature or backlog item.
---

# Implement a feature

Work on one backlog item at a time.

## 1. Pin down scope
- Find the item in `docs/plan/phase-1-backlog.md` and its features and rules in `docs/requirements/phase-1.md`.
- Find the owning module in `docs/architecture/modules.md`. If the module does not exist yet, use the `new-module` skill first.
- If the item depends on an unchecked open question or a "Proposed" ADR, stop and ask the user. Do not guess.
- Set the backlog status to `doing`.

## 2. Write acceptance tests first
- Turn each feature and rule into test cases named after behaviour + ID, e.g. `slotIsNotFreeDuringTimeBlock_BR2`.
- Include the edges: exactly at closing time, buffer touching the next appointment, booking window boundary, minimum-notice boundary, cutoff boundary, inactive service, barber on leave.
- Domain logic (slot engine, status transitions): plain JUnit with a fixed `Clock`, no Spring.
- Persistence or the DB constraint: Testcontainers Postgres.
- Module wiring and events: `@ApplicationModuleTest` with `Scenario`.
- Run the tests and confirm they fail for the right reason.

## 3. Implement
- Follow the conventions in `appointment-api/CLAUDE.md`: public API at the top of the module, internals in `internal/`, controllers in `web/`.
- Use `GLOSSARY.md` terms for classes, fields and endpoints.
- Read rule values from salon settings; never hard-code them.
- Publish domain events for cross-module side effects.

## 4. Verify
- `cd appointment-api && ./gradlew build` must pass.
- If the change touches scheduling, booking, staff or salon settings, run the `booking-rules-reviewer` agent.
- If it adds a module, an event or a cross-module call, run the `module-boundary-guardian` agent.
- Fix what they find, then re-run the build.

## 5. Close out
- Set the backlog status to `done`.
- If a decision was made, add an ADR. If an open question was answered, record it in the requirements digest with the date.
- Summarize for the user: what was built, the feature/rule IDs covered, the tests added, and anything deferred.
