# API contract

The single agreement between `appointment-api` and `appointment-web`. **Status: agreed (2026-12-17).** Endpoint statuses: `draft` = proposed, `agreed` = both sides build against it, `live` = the backend has shipped it. Changing an `agreed` endpoint needs the user's OK. Use the `api-contract` skill to change this file.

Conventions:
- JSON, camelCase. Times are ISO-8601 instants (UTC); the client shows them in `Asia/Dhaka`. Money is a decimal string in BDT (`"400.00"`). Durations are whole minutes.
- Errors use RFC 9457 `ProblemDetail` (`application/problem+json`), with `rule` (e.g. `"BR10"`) for business-rule violations and `code` for others. Rule violations are 409 or 422 and may carry extra properties the screen shows (`alternatives`, `upcomingBookings`). Validation errors are 400 with `code: "VALIDATION_FAILED"` and `errors: [{field, message}]`. Other codes: `NOT_FOUND`, `BAD_REQUEST`, `METHOD_NOT_ALLOWED`, `INTERNAL_ERROR` (the code is the HTTP status name unless an endpoint documents a specific one).
- `/api/public/**` needs no auth. `/api/admin/**` needs the owner session cookie.
- Frontend types mirror this file in `appointment-web/src/lib/api/types.ts`.

## Public (customer)

| Method + path | Used by | Returns / notes | Status |
|---|---|---|---|
| `GET /api/public/salon` | all | name, phone, timezone, open hours, booking window, cutoffs | agreed |
| `GET /api/public/services` | Main | active services: id, name `{bn,en}`, price, durationMin | agreed |
| `GET /api/public/barbers` | Barber | active barbers: id, name | agreed |
| `GET /api/public/availability?serviceId&barberId?&date` | Barber | free start times for the day; `barberId` absent = any (BR8) | agreed |
| `GET /api/public/availability/days?serviceId&barberId?` | Barber | dates in the window with open/closed/off flags | agreed |
| `POST /api/public/bookings` | Details | body: serviceId, barberId?, start, name, phone, locale → 201 code, manageToken, assigned barber. Errors: 409 `BR1` with `alternatives[]`, 409 `BR10` with upcoming bookings, 422 `BR6` | agreed |
| `GET /api/public/bookings/{manageToken}` | Manage, TooLate | booking + `canChange` + `changeCutoff` | agreed |
| `POST /api/public/bookings/{manageToken}/cancel` | Manage | 422 `BR7` past cutoff | agreed |
| `POST /api/public/bookings/{manageToken}/reschedule` | Manage → Barber | body: start, barberId? → new booking. Old one is cancelled only if the new one succeeds | agreed |

## Admin (owner)

| Method + path | Used by | Returns / notes | Status |
|---|---|---|---|
| `POST /api/admin/session` / `DELETE` | Login | sets / clears session cookie | agreed |
| `GET /api/admin/today?date` | Today | counts + timeline entries (appointments, blocks, free gaps) per barber | agreed |
| `POST /api/admin/appointments/{id}/status` | Today | body: ARRIVED / COMPLETED / NO_SHOW / CANCELLED. 422 for illegal transitions or `BR11` | agreed |
| `GET /api/admin/availability/now?serviceId` | WalkIn | per barber: free now / next free | agreed |
| `POST /api/admin/appointments` | WalkIn | body: serviceId, barberId, start, source WALK_IN or PHONE, name?, phone? | agreed |
| `GET/POST/PUT /api/admin/services[/{id}]` | ServiceEdit | names bn/en, price, durationMin, active | agreed |
| `GET/PUT /api/admin/barbers/{id}` | BarberEdit | weekly hours, off day, leave; 409 when leave hits bookings (lists them) | agreed |
| `POST /api/admin/blocks` | BlockTime | barberId, start, end, reason; 409 on clash (lists bookings) | agreed |
| `GET/PUT /api/admin/settings` | Settings | opening hours, holidays, BR3–BR7, BR10, BR11 values | agreed |
| `GET /api/admin/reports?period=day|month&date` | Reports | counts, revenue (completed only), online share, no-shows, per barber, last 7 days | agreed |

## Barber

None. Barbers have no view in phase 1; only the owner sees bookings (decided 2026-12-17).
