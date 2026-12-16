# 0001: Modular monolith with Spring Modulith

**Status:** Accepted (2026-12-13)

## Context
Phase 1 is a single small salon with low traffic and a tight hosting budget. The domain still has clear seams: catalog, staff schedules, slot engine, appointments, notifications and reports. Phase 2 may add payments, customer accounts and more salons.

## Decision
Build one Spring Boot application, split into application modules (one subpackage each) and verified by Spring Modulith. Side effects such as SMS and reporting go through domain events. See `docs/architecture/modules.md`.

## Consequences
- One deployable and one database keep hosting cheap and simple.
- Boundary violations fail the build (`ModularityTests`).
- A module can be extracted into a service later if needed, because the events are already the integration contract.
