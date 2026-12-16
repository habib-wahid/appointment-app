# 0003: Frontend with Next.js and TypeScript

**Status:** Accepted (2026-12-15)

## Context
The customer page must load fast on low-end Android phones over slow mobile data, in Bangla first. The owner uses an admin UI on a phone or tablet. The backend is a separate Spring Boot API (ADR 0001).

## Decision
- **`appointment-web/`**: Next.js 16 App Router, React 19, TypeScript (strict), Tailwind CSS v4 with design tokens in `@theme`.
- **Rendering:** Server Components by default. Client components only for interactive leaves, to keep customer JS small.
- **i18n:** Next's built-in pattern: `app/[lang]` routes, JSON dictionaries, and locale detection in `proxy.ts`. Locales are `bn` (default) and `en`. No i18n library unless that pattern falls short.
- **API access:** the browser only calls the web app's own origin. `next.config.ts` rewrites `/api/*` to `API_BASE_URL`. This means no CORS, and the admin session cookie set by the backend stays first-party.
- **Tests:** Vitest + Testing Library for components. Playwright for the end-to-end booking flow when the first full flow exists.

## Consequences
- Two deployables (web + API). Hosting must run Node for Next (still to decide).
- Business rules stay in the backend. The UI only renders states the API reports.
- Next 16 differs from older versions; agents read `node_modules/next/dist/docs/` first (see `appointment-web/AGENTS.md`).
