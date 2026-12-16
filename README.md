# Salon appointment system

Online booking for a men's salon in Bangladesh. Customers book a barber from their phone without calling. The owner runs the day from one live calendar that both online bookings and walk-ins feed into.

Phase 1 serves a single salon. The data model already carries a salon ID, so more salons can be added later without a redesign.

> **Status:** early development. The project structure, docs and agent workflow are in place, but no features are built yet. See the [backlog](docs/plan/phase-1-backlog.md).

## What phase 1 does

- **Customers** pick a service, a barber (or "any available") and a free time, then book with just a name and phone number. They get an SMS confirmation and a reminder, and can cancel or reschedule from a link in the SMS.
- **The owner** is the only one who logs in. They see today's appointments per barber, record walk-ins and phone bookings, mark customers as Arrived, Completed or No-show, and manage services, barbers' hours, leave and blocked time.
- **Reports** show appointment counts, revenue from completed services, no-shows and bookings per barber.

The most important rule: **a barber can never be double-booked**, and the database enforces this. All the rules (BR1–BR11) are in the [requirements](docs/requirements/phase-1.md).

The customer pages are in Bangla first, with English as an option, and must work well on low-end Android phones over slow mobile data.

## Repository layout

```
appointment-repo/
├── appointment-api/     Backend: Spring Boot 4.2, Java 25, Gradle, Spring Modulith
├── appointment-web/     Frontend: Next.js 16, React 19, TypeScript, Tailwind CSS v4
├── docs/
│   ├── requirements/    Phase 1 scope: features C1–C6, A1–A8, N1–N2, R1 and rules BR1–BR11
│   ├── architecture/    Backend module map and the API contract between web and API
│   ├── design/          UI canvas link, screen → route map, design tokens
│   ├── adr/             Architecture decision records
│   └── plan/            Ordered backlog with status
├── GLOSSARY.md          Domain terms used in code and docs
├── CLAUDE.md            Instructions for Claude Code agents
└── .claude/             Agent definitions, workflow skills and permissions
```

## Getting started

### Prerequisites

- **JDK:** any recent JDK to run Gradle. Gradle downloads Java 25 itself through its toolchain support.
- **Docker** (Docker Desktop or similar) for the API: the local database and the tests run PostgreSQL in containers.
- **Node.js 24** and npm (the versions the frontend is developed on).

### Backend (`appointment-api`)

```bash
cd appointment-api
./gradlew bootRun     # starts the API on http://localhost:8080
./gradlew build       # compiles and runs all tests, including the module boundary check
```

The API uses PostgreSQL ([ADR 0002](docs/adr/0002-postgres-exclusion-constraint.md)). With Docker running, `./gradlew bootRun` starts a local Postgres from `appointment-api/compose.yaml`, and the tests start their own through Testcontainers. See [appointment-api/CLAUDE.md](appointment-api/CLAUDE.md) for the details.

If you run the app from VS Code or IntelliJ, run `./gradlew classes` first after changing code. The IDE launches from Gradle's build output and won't pick up changes otherwise.

### Frontend (`appointment-web`)

```bash
cd appointment-web
npm install
npm run dev           # http://localhost:3000
npm run check         # lint + typecheck + unit tests
npm run build         # production build
```

The dev server forwards `/api/*` to the backend. Set `API_BASE_URL` in `appointment-web/.env.local` if the API is not on `http://localhost:8080`.

## Architecture in brief

- **Backend:** one Spring Boot application split into modules: `salon`, `catalog`, `staff`, `scheduling`, `booking`, `notification`, `reporting` and `identity`. Spring Modulith checks the boundaries at build time. Side effects such as SMS and reporting react to booking events. See [modules.md](docs/architecture/modules.md).
- **Frontend:** server-rendered Next.js pages with as little client-side JavaScript as possible. The browser only talks to the web app's own address, which proxies to the API. See [ADR 0003](docs/adr/0003-frontend-nextjs.md).
- **Contract:** both sides build against [api.md](docs/architecture/api.md). The backend owns every business rule. The UI shows what the API returns and maps rule errors (for example `BR1`, slot already taken) to the screens in the design.

## Design

All screens are on the Phase 1 UI canvas: https://claude.ai/artifact/BuRsLdvKKSmhZ4DiXawk3A
[docs/design/README.md](docs/design/README.md) maps each screen to its route and feature, and lists the colours, type and shared components.

## How work is organised

- **Backlog:** [docs/plan/phase-1-backlog.md](docs/plan/phase-1-backlog.md). Backend items are numbered `0.x`–`3.x` and web items `W0.x`–`W4.x`, each with its dependencies.
- **Decisions:** recorded as ADRs in [docs/adr/](docs/adr/). To change a decision, write a new ADR rather than editing an old one.
- **Naming:** refer to feature and rule IDs (`C3`, `BR2`) in test names, commits and pull requests, and use the words in [GLOSSARY.md](GLOSSARY.md).

### Working with Claude Code

The repo is set up for Claude Code agents. Each part has its own `CLAUDE.md`, and `.claude/` defines:

| Kind | Name | Use it to |
|---|---|---|
| Skill | `implement-feature` | Build one backend backlog item, tests first |
| Skill | `new-module` | Add a Spring Modulith module with the agreed layout |
| Skill | `implement-screen` | Build one frontend screen from the design canvas |
| Skill | `api-contract` | Add or change an endpoint in the API contract |
| Agent | `booking-rules-reviewer` | Check backend changes against BR1–BR11 |
| Agent | `module-boundary-guardian` | Check module boundaries and dependencies |
| Agent | `design-fidelity-reviewer` | Compare a built screen with its design |
| Agent | `frontend-quality-reviewer` | Check accessibility, translations, performance and error handling |

For example, ask Claude to "implement backlog 2.4" or "build the Today screen".

## Open questions

These are waiting on the salon owner. Answers get recorded in the [requirements](docs/requirements/phase-1.md#open-questions-record-answers-here-with-a-date).

- Phone OTP in phase 1, or only if spam appears?
- What is the pricing model for the first salon?

Already decided: PostgreSQL with Flyway and Testcontainers ([ADR 0002](docs/adr/0002-postgres-exclusion-constraint.md)), the owner logs in with a session cookie ([ADR 0004](docs/adr/0004-owner-login-session-cookie.md)), SMS uses a dummy sender that only logs until a gateway is chosen, and barbers have no access in phase 1.
