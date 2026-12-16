# Salon appointment system

A booking system for one men's salon in Bangladesh. Customers book a barber online from a phone, and the owner runs the day from a single live calendar. Phase 1 serves one salon, but every aggregate carries a `salonId` so more salons can be added later without a redesign.

## Where things are

| Path | What it is |
|---|---|
| `appointment-api/` | Backend: Spring Boot 4.2, Java 25, Gradle, Spring Modulith. See `appointment-api/CLAUDE.md`. |
| `appointment-web/` | Frontend: Next.js 16, TypeScript, Tailwind v4. See `appointment-web/CLAUDE.md`. |
| `docs/design/README.md` | UI canvas link, screen → route map, design tokens. |
| `docs/architecture/api.md` | **API contract** between web and API. Both sides build against it. |
| `docs/requirements/phase-1.md` | **Source of truth for scope.** Features C1–C6, A1–A8, N1–N2, R1 and business rules BR1–BR11. |
| `docs/architecture/modules.md` | Module map: which module owns which feature and rule, and how modules talk to each other. |
| `docs/plan/phase-1-backlog.md` | Ordered build plan with status. Update it when a feature lands. |
| `docs/adr/` | Architecture decisions. Read these before changing a decision; write a new ADR to change one. |
| `GLOSSARY.md` | Domain terms. Use these words in code, APIs and messages. |
| `appointment-api/docs/requirement/*.pdf` | The original requirements PDF. The Markdown digest above is easier to grep. |


## Rules that must not be broken

1. **BR1, no double booking.** A barber's appointments may never overlap. The **database** enforces this with an exclusion constraint; an app-level check alone is not enough. Never drop or weaken that constraint.
2. **One slot check.** Online bookings, walk-ins and reschedules all go through the same availability check (BR2, BR9). Do not add a second path.
3. **Status moves one way:** Booked → Arrived → Completed. From Booked an appointment can also become Cancelled or NoShow. Completed, Cancelled and NoShow are final.
4. **Owner-configurable values (BR3–BR7, BR10, BR11) are salon settings.** Never hard-code them; the defaults go in the settings seed.
5. **Only Completed appointments count toward revenue.**
6. Times are stored as `Instant` (UTC) and shown in the salon's zone (`Asia/Dhaka`). Slot math works in the salon's local time.

## How to work here

- Reference feature and rule IDs (`C3`, `BR2`) in test names, commit messages and PR titles.
- Backend feature: `implement-feature` skill (new module: `new-module`). Frontend screen: `implement-screen`. Any endpoint added, changed or consumed: `api-contract` first.
- The UI never decides business rules. It shows what the API returns and maps rule errors (`BR1`, `BR7`, `BR10`…) to the screens in the design.
- Write tests first for the slot engine and status transitions. These carry the business risk.
- Before you call work done, run `./gradlew build` in `appointment-api/` (includes the Modulith boundary check) and/or `npm run check && npm run build` in `appointment-web/`.
- Use the `booking-rules-reviewer` agent on any change that touches scheduling, booking or settings. Use `module-boundary-guardian` when a change adds a module, an event or a cross-module call. For a finished screen, use `design-fidelity-reviewer` and `frontend-quality-reviewer`.
- If a requirement is unclear, check "Open questions" in `docs/requirements/phase-1.md`. Ask instead of guessing, and record the answer there.

## Git: branches, commits and pull requests

Every change gets one tag, chosen by what the change is:

| Tag | Use for |
|---|---|
| `feature` | New behaviour a user or the owner can see or use (a screen, an endpoint, a rule) |
| `bug` | Fixing something that behaves wrongly |
| `improvement` | Making existing behaviour better without new features: refactor, performance, UX polish, tests, docs |
| `setup` | Project setup: tooling, build, dependencies, config, CI, agent workflow |

**Branch:** never work on `main`. Before the first commit, create a branch named `<tag>/<short-meaningful-name>` in lowercase kebab-case. Add the backlog number when there is one.
- `feature/2.4-slot-engine`, `feature/w1.1-service-list`, `bug/walk-in-buffer-overlap`, `improvement/today-view-load-time`, `setup/postgres-flyway`

**Commit message:** simple and a little descriptive. The subject is `<tag>: <what changed>`, in the imperative, ≤ 72 characters, with feature or rule IDs when they apply. Add a short body (1–3 lines) only when the reason isn't obvious from the subject.
- `feature: add slot engine for free start times (C3, BR2)`
- `bug: include buffer when checking walk-in overlap (BR4)`
- `improvement: split Today view query per barber`
- `setup: add Next.js frontend with Tailwind tokens and Vitest`

**Pull request:** after pushing the branch, open a PR into `main` with `gh pr create`.
- Title: the same format as the commit subject (`<tag>: <summary>`).
- Body: **What** (2–4 bullets), **Why** (the backlog item, feature or rule IDs), **How it was checked** (the commands run and their results, plus the reviewer agents used), and anything left open.
- One backlog item per branch and PR. Keep unrelated changes out.

Commit, push and open PRs only when the user asks.
