@AGENTS.md

# appointment-web

The frontend: Next.js 16 (App Router), React 19, TypeScript, Tailwind CSS v4, Vitest + Testing Library. It holds the customer booking pages, the owner admin and the barber's day view, all built from the Phase 1 UI canvas.

**This Next.js version differs from your training data.** Before using a Next API you have not used in this repo, read its page in `node_modules/next/dist/docs/`. Known differences already in use: `proxy.ts` replaces `middleware.ts`; `PageProps<'/route'>` and `LayoutProps<'/route'>` are global generated types; `cacheComponents` is on.

## Commands (run from this folder)

```bash
npm run dev        # http://localhost:3000, with /api/* proxied to the backend
npm run check      # lint + typecheck + unit tests: run before calling work done
npm run build      # production build: run before finishing a screen
npm run test:watch
```

Environment: `API_BASE_URL` (default `http://localhost:8080`) sets where `/api/*` is forwarded. Put it in `.env.local`, never commit it.

## Where the design lives

- Canvas: https://claude.ai/artifact/BuRsLdvKKSmhZ4DiXawk3A (slug `584d6356-0a36-4b26-96f6-a3a5e4fa2309`). Each screen is `project/<Name>.dc.html`; read it with the claude-artifacts `read_file` tool.
- `docs/design/README.md` (repo root): screen → route → feature map, tokens and status colours. **Start here.**
- Design tokens are in `src/app/globals.css` under `@theme`. Use the Tailwind classes they create (`bg-canvas`, `text-muted`, `border-line`, `rounded-field`, `font-display`). Never put raw hex values in components.

## Structure (create folders as features need them)

```
src/
├── app/
│   └── [lang]/                     # bn (default) | en: every page lives under here
│       ├── (customer)/             # public booking: /, /book/time, /book/details, /book/done/[code], /b/[token]
│       ├── admin/                  # owner: login, today, walk-in, reports, settings/...
│       └── barber/                 # read-only day view
├── components/ui/                  # shared primitives: Button, Chip, StatusBadge, Field, Card, BottomBar
├── features/<feature>/             # booking, today, walk-in, settings, reports: components, hooks, tests
├── lib/api/                        # typed fetch client + DTO types (mirror docs/architecture/api.md)
├── i18n/                           # dictionaries/bn.json, en.json, getDictionary, locale helpers
└── proxy.ts                        # locale redirect + admin session check (optimistic only)
```

## Rules

- **Mobile first, low-end Android.** Design width is 390px, and every screen must also work at 320px. Prefer Server Components. Add `"use client"` only to the interactive leaf (pickers, forms). No UI kit, date or state libraries without an ADR. Keep customer-route JS small.
- **Bangla first.** Every user-facing string goes in **both** `bn.json` and `en.json`; no literal copy in components. Show numbers, prices (৳) and times in the active locale with `Intl`.
- **The backend owns the rules.** Never compute slot availability, cutoffs or limits in the UI. Show what the API returns, and map API errors (`ProblemDetail` with `rule`, e.g. `BR1`, `BR10`, `BR7`) to the matching screen state from the design.
- **Accessible as designed.** Use real `<button>`, `<a>` and `<label>`+`<input>`; touch targets ≥ 44px; selected toggles use `aria-pressed`; icon-only buttons have `aria-label`; text contrast ≥ 4.5:1.
- **Times** come from the API as ISO instants. Show them in `Asia/Dhaka`.
- **Admin auth:** the session cookie is set by the backend. `proxy.ts` only redirects users who obviously have no session, and the backend is the real gate.
- Tests: behaviour tests with Testing Library (`getByRole`, not class names). Each error state from the design gets a test.
- Use the `implement-screen` skill to build a screen and `api-contract` before consuming or adding an endpoint.
