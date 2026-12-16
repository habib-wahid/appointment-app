# appointment-web

The frontend of the salon appointment system: the customer booking pages, the owner admin and the barber's day view.

Built with Next.js 16 (App Router), React 19, TypeScript and Tailwind CSS v4. For what the project is and how the pieces fit together, see the [root README](../README.md).

## Run it

Requires Node.js 24 and npm.

```bash
npm install
npm run dev          # http://localhost:3000
```

The dev server forwards `/api/*` to the backend (`appointment-api`), which is expected on `http://localhost:8080`. If it runs elsewhere, set `API_BASE_URL` in `.env.local`. Start the backend with `./gradlew bootRun` in `../appointment-api`.

## Scripts

| Command | What it does |
|---|---|
| `npm run dev` | Development server with hot reload |
| `npm run check` | Lint, typecheck and unit tests. Run this before you push |
| `npm run build` | Production build |
| `npm run test:watch` | Unit tests in watch mode |

`typecheck` runs `next typegen` first, because Next generates the `PageProps` and `LayoutProps` types it uses.

## Where to look

- **Design:** screens are on the [Phase 1 UI canvas](https://claude.ai/artifact/BuRsLdvKKSmhZ4DiXawk3A). [docs/design/README.md](../docs/design/README.md) maps each screen to its route.
- **API:** [docs/architecture/api.md](../docs/architecture/api.md) is the contract with the backend.
- **Work to do:** the `W` items in the [backlog](../docs/plan/phase-1-backlog.md).
- **Conventions:** [CLAUDE.md](CLAUDE.md) has the folder structure and rules: Bangla first, mobile first, design tokens instead of raw colours, and the backend owning all business rules.
- **Design tokens:** `src/app/globals.css`, used as Tailwind classes such as `bg-canvas`, `text-muted` and `rounded-field`.

This Next.js version differs from older ones. For example, `proxy.ts` replaces middleware. When in doubt, check the docs bundled in `node_modules/next/dist/docs/`.
