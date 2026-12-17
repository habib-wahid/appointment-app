# Phase 1 backlog

Build order follows the delivery stages in the requirements. Each item is roughly one PR. Status values: `todo` · `doing` · `done` · `deferred` · `out of scope`.

## Stage 0: foundations

| # | Item | Covers | Status |
|---|---|---|---|
| 0.1 | Decide the database and persistence (ADR 0002), add JPA, Flyway, Testcontainers | — | done |
| 0.2 | `salon` module: Salon aggregate, settings with BR defaults, seed one salon | A3, BR3–BR7, BR10, BR11 | done |
| 0.3 | `identity` module: owner login with a session cookie (ADR 0004), secure `/api/admin/**`; owner account from config until 0.1 | A8 | done |
| 0.4 | Error model: `ProblemDetail` with rule ID | — | done |

## Stage 2: core

| # | Item | Covers | Status |
|---|---|---|---|
| 2.1 | `catalog`: service CRUD (admin) + public list | A1, C1 | done |
| 2.2 | `staff`: barbers, weekly hours, off day, leave | A2 | done |
| 2.3 | `staff`: time blocks | A7 | done |
| 2.4 | `scheduling`: slot engine (pure domain, unit-tested first) | C3, BR2, BR3, BR4, BR5, BR6 | done |
| 2.5 | `scheduling`: "any available" | C2, BR8 | done |
| 2.6 | `booking`: create appointment + DB exclusion constraint + booking code | C4, C5, BR1, BR10 | doing (part A done: scheduling adapter `Availability` + public availability endpoints, C2, C3) |
| 2.7 | `booking`: status lifecycle + no-show grace | A5, BR11 | todo |
| 2.8 | `booking`: walk-in / phone entry through the same check | A6, BR9 | todo |
| 2.9 | `booking`: cancel / reschedule via token link | C6, BR7 | todo |
| 2.10 | `booking`: Today's view query (per barber timeline) | A4 | todo |
| 2.11 | Concurrency test: two parallel bookings for one slot → exactly one wins | BR1 | todo |

## Stage 3: notifications and reports

| # | Item | Covers | Status |
|---|---|---|---|
| 3.1 | `notification`: SMS port + dummy sender that only logs (the phase 1 default) + Bangla/English templates; event wiring with 2.6 | N1 | done |
| 3.2 | `notification`: reminder scheduling 1–2 h before | N2 | todo |
| 3.3 | `notification`: real BD gateway adapter | N1, N2 | deferred |
| 3.4 | `reporting`: dashboard endpoint | R1 | todo |

## Web (appointment-web)

Each W item is one screen or foundation piece. Screens can be built against mocked API responses before the backend item lands, but the contract in `docs/architecture/api.md` must be `agreed` first.

| # | Item | Covers | Depends on | Status |
|---|---|---|---|---|
| W0.1 | Project setup: Next.js, TypeScript, Tailwind tokens, Vitest, API proxy (ADR 0003) | — | — | done |
| W0.2 | i18n routing: `app/[lang]`, `bn`/`en` dictionaries, `proxy.ts` locale redirect, LocaleToggle | constraint | — | done |
| W0.3 | UI primitives: Button, ChoiceChip, StatusBadge, Field, Notice, BottomBar, StepProgress | — | — | done |
| W0.4 | API client + types + ProblemDetail → error state mapping, mock fixtures for tests | — | api.md agreed | done |
| W1.1 | Choose a service | C1 | W0.3, W0.4, 2.1 | done |
| W1.2 | Barber and time | C2, C3 | W1.1, 2.4, 2.5 | todo |
| W1.3 | Your details + Time just taken + Limit reached states | C4, BR1, BR10 | W1.2, 2.6 | todo |
| W1.4 | Booking confirmed | C5 | W1.3 | todo |
| W1.5 | Manage booking, Cancelled, Too late | C6, BR7 | W1.4, 2.9 | todo |
| W2.1 | Admin login + session guard | A8 | 0.3 | done |
| W2.2 | Today + status buttons | A4, A5, BR11 | W2.1, 2.7, 2.10 | todo |
| W2.3 | Add walk-in | A6 | W2.2, 2.8 | todo |
| W2.4 | Settings, Edit service, Barber hours and leave, Block time | A1, A2, A3, A7 | W2.1, 2.1–2.3 | todo |
| W2.5 | Reports | R1 | W2.1, 3.4 | todo |
| W3.1 | Barber day view | — | — | out of scope (no barber access in phase 1) |
| W4.1 | Playwright: online booking end to end, walk-in end to end | — | W1.5, W2.3 | todo |
| W4.2 | Low-end phone pass: JS size, slow 3G load, 320px width | constraint | W1.5 | todo |

## Stage 4: pilot

| # | Item | Covers | Status |
|---|---|---|---|
| 4.1 | Decide hosting; deploy web + API | — | todo |
| 4.2 | Pilot alongside the current method, then go live | — | todo |
