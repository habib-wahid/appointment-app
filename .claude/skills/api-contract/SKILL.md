---
name: api-contract
description: Agree, add or change an endpoint in docs/architecture/api.md so appointment-api and appointment-web stay in sync, and update the TypeScript types that mirror it. Use before building or consuming any endpoint, or when a request/response shape changes.
---

# Change the API contract

`docs/architecture/api.md` is the only agreement between backend and frontend. Code follows the contract, never the other way round.

1. Read `docs/architecture/api.md`, `docs/architecture/modules.md` and the screens that will use the endpoint (`docs/design/README.md`).
2. Draft or change the row: method, path, request, response, and **every error** the designed screens handle (`ProblemDetail` with `rule` such as `BR1`, `BR7`, `BR10`). Error bodies that drive a screen must carry the data that screen shows (e.g. `BR1` → `alternatives[]`, `BR10` → upcoming bookings).
3. Check it against the conventions at the top of the file (instants, money as a string, minutes, `/api/public` vs `/api/admin`) and the business rules in `docs/requirements/phase-1.md`. The backend owns rules; the response should give the UI what it needs to *show*, not inputs to *compute* rules.
4. Breaking change to an `agreed` or `live` endpoint? Stop and ask the user.
5. Write a request/response example under the table if the shape is non-obvious.
6. Set its status: `draft` → `agreed` when the user or the implementing task accepts it.
7. Mirror it in `appointment-web/src/lib/api/types.ts` (create the file if missing). In the backend, the DTO records in the owning module must match field for field.
8. Run `npm run typecheck` in `appointment-web/` and `./gradlew compileJava` in `appointment-api/` if either side changed.
