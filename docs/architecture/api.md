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
| `GET /api/public/salon` | all | name, phone, timezone, open hours, booking window, cutoffs. Shape under "Salon and settings" | live |
| `GET /api/public/services` | Main | active services in display order: id, name `{bn,en}`, price, durationMin (see Services below) | live |
| `GET /api/public/barbers` | Barber | active barbers `[{id, name}]` in list order (display order, then id; the order "any available" uses, BR8). See [Barbers](#barbers-a2) | live |
| `GET /api/public/availability?serviceId&barberId?&date` | Barber | free start times for the day; `barberId` absent = any (BR8). See [Availability](#availability-c2-c3) | live |
| `GET /api/public/availability/days?serviceId&barberId?` | Barber | dates in the window with open/closed/off flags. See [Availability](#availability-c2-c3) | live |
| `POST /api/public/bookings` | Details | body: serviceId, barberId?, start, name, phone, locale → 201 code, manageToken, assigned barber. Errors: 409 `BR1` with `alternatives[]`, 409 `BR10` with upcoming bookings, 422 `BR6` | agreed |
| `GET /api/public/bookings/{manageToken}` | Manage, TooLate | booking + `canChange` + `changeCutoff` | agreed |
| `POST /api/public/bookings/{manageToken}/cancel` | Manage | 422 `BR7` past cutoff | agreed |
| `POST /api/public/bookings/{manageToken}/reschedule` | Manage → Barber | body: start, barberId? → new booking. Old one is cancelled only if the new one succeeds | agreed |

## Admin (owner)

| Method + path | Used by | Returns / notes | Status |
|---|---|---|---|
| `POST /api/admin/session` | Login | body: phone, password, rememberMe? → 200 `{phone}` and sets the session cookie (+ `remember-me` cookie when `rememberMe` is true). Errors: 401 `BAD_CREDENTIALS` (same for unknown phone and wrong password), 429 `TOO_MANY_ATTEMPTS` with `retryAfterSeconds` + `Retry-After` header, 400 `VALIDATION_FAILED`. No CSRF token needed | live |
| `GET /api/admin/session` | Admin guard | 200 `{phone}` of the logged-in owner; 401 `UNAUTHENTICATED` when not logged in | live |
| `DELETE /api/admin/session` | Logout | 204; ends the session and clears the session and `remember-me` cookies. Needs the CSRF header | live |
| `GET /api/admin/today?date` | Today | counts + timeline entries (appointments, blocks, free gaps) per barber | agreed |
| `POST /api/admin/appointments/{id}/status` | Today | body: ARRIVED / COMPLETED / NO_SHOW / CANCELLED. 422 for illegal transitions or `BR11` | agreed |
| `GET /api/admin/availability/now?serviceId` | WalkIn | per barber: free now / next free | agreed |
| `POST /api/admin/appointments` | WalkIn | body: serviceId, barberId, start, source WALK_IN or PHONE, name?, phone? | agreed |
| `GET/POST/PUT /api/admin/services[/{id}]` | ServiceEdit | `GET` list (inactive included, display order) · `GET /{id}` · `POST` → 201 + `Location` · `PUT /{id}` → 200. Body: name `{bn,en}`, price, durationMin, active. No delete: disable with `active: false`. Errors: 400 `VALIDATION_FAILED`, 404 `NOT_FOUND` (see Services below) | live |
| `GET /api/admin/barbers` | Settings | all barbers, inactive included, in list order: `BarberSchedule[]` (same shape as below). Added 2026-12-17 (backlog 2.2) | live |
| `GET/PUT /api/admin/barbers/{id}` | BarberEdit | `BarberSchedule`: name, active, displayOrder, weeklyHours, offDay, leave. PUT replaces all of them → 200 `BarberSchedule`. Errors: 409 `LEAVE_CLASHES_WITH_BOOKINGS` with `bookings[]` when new leave falls on bookings, 400 `VALIDATION_FAILED`, 404 `NOT_FOUND`. See [Barbers](#barbers-a2) | live |
| `POST /api/admin/blocks` | BlockTime | body: barberId, start, end, reason? → 201 `TimeBlock` + `Location`. Errors: 409 `BLOCK_CLASHES_WITH_BOOKINGS` with `bookings[]`, 409 `BLOCK_OVERLAPS_BLOCK` with `blocks[]`, 400 `VALIDATION_FAILED`, 404 `NOT_FOUND` (unknown barber). See [Time blocks](#time-blocks-a7) | live |
| `GET /api/admin/blocks?date&barberId?` | BlockTime, Settings | the salon's blocks on that salon-zone date, optionally of one barber: `TimeBlock[]` sorted by start. Added 2026-12-17 (backlog 2.3) | live |
| `DELETE /api/admin/blocks/{id}` | BlockTime | 204; the time is free again. 404 `NOT_FOUND`. Needs the CSRF header. Added 2026-12-17 (backlog 2.3) | live |
| `GET/PUT /api/admin/settings` | Settings | opening hours, holidays, BR3–BR7, BR10, BR11 values. PUT replaces all fields and returns the saved settings. Errors: 400 `VALIDATION_FAILED`, 401 `UNAUTHENTICATED`, 403 `CSRF_TOKEN_INVALID`. Shape and limits under "Salon and settings" | live |
| `GET /api/admin/reports?period=day|month&date` | Reports | counts, revenue (completed only), online share, no-shows, per barber, last 7 days | agreed |

### Availability (C2, C3)

Backlog 2.6. Both endpoints use the one slot check (`scheduling.Availability`, BR2, BR9) with the values in the salon settings (BR3–BR6) and act as the customer (minimum notice applies, BR6).

- `serviceId` is required; the service must be active. `barberId` is optional; absent = "any available" (BR8). A given barber must be active.
- **`/availability`**: `date` is a salon-zone date (`YYYY-MM-DD`). `slots` lists every free start time on the slot grid (BR3), ascending, as instants. In "any available" mode a start is listed once if at least one active barber is free; the barber is picked only when booking (BR8: first free barber in list order), so slots carry no barber. A date in the past or after the booking window gives `slots: []`, not an error.
- **`/availability/days`**: one entry per date from the salon's today to today + `bookingWindowDays`, inclusive (BR5; with the default 7 that is 8 dates). `state`: `CLOSED` = the salon is closed (closed weekday or holiday); `OFF` = the salon is open but the barber is not working (weekly off day, leave, no hours that weekday); for "any available", `OFF` only when no active barber works; `OPEN` otherwise. An `OPEN` day can still have no free start left (fully booked, or today past the last start that respects minimum notice); the slot list then is empty.
- Errors: 404 `NOT_FOUND` (unknown or inactive service, unknown or inactive barber), 400 `BAD_REQUEST` (missing or malformed `serviceId`, `barberId` or `date`).

```http
GET /api/public/availability?serviceId=00000000-0000-0000-0001-000000000003&barberId=00000000-0000-0000-0000-0000000000b2&date=2026-12-14

200 OK
{"date": "2026-12-14",
 "slots": [{"start": "2026-12-14T09:30:00Z"}, {"start": "2026-12-14T10:30:00Z"}, {"start": "2026-12-14T11:00:00Z"}]}
```

```http
GET /api/public/availability/days?serviceId=00000000-0000-0000-0001-000000000003

200 OK
{"days": [{"date": "2026-12-19", "state": "OPEN"}, {"date": "2026-12-20", "state": "OPEN"}, …,
          {"date": "2026-12-25", "state": "CLOSED"}, {"date": "2026-12-26", "state": "OPEN"}]}
```

### Barbers (A2)

Backlog 2.2. Times are wall-clock `HH:mm` and dates `YYYY-MM-DD`, both in the salon's zone.

- `weeklyHours`: one entry per working window, `{day, start, end}`, half-open `[start, end)`. A day may have several windows (split shift); a day with none is not worked. Sorted Monday first, then by start.
- `offDay`: weekly off day (`MONDAY` … `SUNDAY`) or `null`.
- `leave`: inclusive date ranges `{start, end}`; a single day has `start = end`. Sorted by start.
- `displayOrder`: integer ≥ 0, lower first; ties broken by id. Also the "any available" order (BR8, open question in `docs/requirements/phase-1.md`).
- PUT validation (400 `VALIDATION_FAILED`, `errors[].field` points at the entry): `end` after `start`; windows on the same day may touch but not overlap; no window on `offDay`; leave `end` not before `start`; leave ranges may not overlap; `name` not blank (≤ 100 chars).
- Leave clash (409 `LEAVE_CLASHES_WITH_BOOKINGS`): only leave ranges that are new in this PUT are checked; nothing is saved. Bookings exist from backlog 2.6; until then this never fires. Changing hours, the off day or `active` does not check bookings yet.

```http
GET /api/public/barbers

200 OK
[{"id": "00000000-0000-0000-0000-0000000000b1", "name": "Rahim"},
 {"id": "00000000-0000-0000-0000-0000000000b2", "name": "Karim"},
 {"id": "00000000-0000-0000-0000-0000000000b3", "name": "Sajib"}]
```

```http
PUT /api/admin/barbers/00000000-0000-0000-0000-0000000000b3
X-XSRF-TOKEN: …

{"name": "Sajib", "active": true, "displayOrder": 3, "offDay": "FRIDAY",
 "weeklyHours": [
   {"day": "MONDAY", "start": "10:00", "end": "18:00"},
   {"day": "WEDNESDAY", "start": "10:00", "end": "13:00"},
   {"day": "WEDNESDAY", "start": "14:00", "end": "21:00"}
 ],
 "leave": [{"start": "2026-12-20", "end": "2026-12-20"}]}

200 OK
{"id": "00000000-0000-0000-0000-0000000000b3", "name": "Sajib", "active": true, "displayOrder": 3,
 "offDay": "FRIDAY", "weeklyHours": [ …as sent, sorted… ],
 "leave": [{"start": "2026-12-20", "end": "2026-12-20"}]}
```

```json
{"title": "Conflict", "status": 409,
 "detail": "1 booking falls on the new leave. Move it to another barber or cancel it first.",
 "code": "LEAVE_CLASHES_WITH_BOOKINGS",
 "bookings": [{"id": "…", "code": "BK-4821", "start": "2026-12-20T05:00:00Z", "customerName": "Arif"}]}
```

### Time blocks (A7)

Backlog 2.3. A time block takes a barber out of bookings for part of one day (lunch, an errand, leaving early); customers do not see why (BR2).

- `start` and `end` are instants, half-open `[start, end)`. They must be on whole minutes, `end` after `start`, and both on the same date in the salon's zone (no block across or up to midnight: the latest end is 23:59; for whole days use leave). The block is stored as that date plus wall-clock times, so a later zone change does not move it.
- `reason` is optional free text, ≤ 100 characters; blank is stored as `null`. The design offers Lunch / Errand / Leaving early / Other; the API does not restrict the text.
- Blocking outside the barber's working hours, on a day off or for an inactive barber is allowed (harmless).
- Validation (400 `VALIDATION_FAILED`, `errors[].field` = `barberId`, `start`, `end` or `reason`).
- Blocks of one barber may touch but not overlap: 409 `BLOCK_OVERLAPS_BLOCK`, `blocks[]` = the barber's blocks in the way (empty if another session saved one at the same moment). The database enforces it too.
- Bookings in the way (409 `BLOCK_CLASHES_WITH_BOOKINGS`): `BOOKED` or `ARRIVED` appointments, past or future, whose occupied time (service + buffer, BR4) overlaps the block; nothing is saved. Bookings exist from backlog 2.6; until then this never fires.
- Changing a block: delete it and create a new one (no PUT; the design has no edit).

```http
POST /api/admin/blocks
X-XSRF-TOKEN: …

{"barberId": "00000000-0000-0000-0000-0000000000b3",
 "start": "2026-12-13T06:00:00Z", "end": "2026-12-13T06:45:00Z", "reason": "Lunch"}

201 Created
Location: /api/admin/blocks/5b0c…
{"id": "5b0c…", "barberId": "00000000-0000-0000-0000-0000000000b3",
 "start": "2026-12-13T06:00:00Z", "end": "2026-12-13T06:45:00Z", "reason": "Lunch"}
```

```json
{"title": "Conflict", "status": 409,
 "detail": "1 booking falls in this time. Move it or cancel it first.",
 "code": "BLOCK_CLASHES_WITH_BOOKINGS",
 "bookings": [{"id": "…", "code": "BK-4821", "start": "2026-12-13T06:30:00Z", "customerName": "Sakib"}]}
```

```json
{"title": "Conflict", "status": 409,
 "detail": "This barber already has time blocked then. Change the times or remove that block first.",
 "code": "BLOCK_OVERLAPS_BLOCK",
 "blocks": [{"id": "…", "barberId": "…", "start": "2026-12-13T06:00:00Z", "end": "2026-12-13T06:45:00Z", "reason": "Lunch"}]}
```

`GET /api/admin/blocks?date=2026-12-13&barberId=…` → `200 [TimeBlock, …]` (same shape as the 201 body).

### Owner session and CSRF (ADR 0004)

- **Cookies.** Session: `JSESSIONID`, HttpOnly, Secure, SameSite=Lax, no max-age (ends when the browser closes). "Keep me logged in": `remember-me`, HttpOnly, Secure, SameSite=Lax, 30 days. CSRF: `XSRF-TOKEN`, **readable by JS** (not HttpOnly), Secure, SameSite=Lax.
- **CSRF, cookie-to-header.** Every `POST`/`PUT`/`PATCH`/`DELETE` under `/api/admin/**` must send the current `XSRF-TOKEN` cookie value in the `X-XSRF-TOKEN` header; otherwise 403 `CSRF_TOKEN_INVALID` (a `ProblemDetail`; 403 is used for nothing else in normal use). Two exemptions: `/api/public/**` (no session there) and `POST /api/admin/session` (the login), so the very first login works before the browser has a token.
- **Getting the token.** Every API response sets `XSRF-TOKEN` if the browser does not have it, including 401s, and the login response sets a fresh one (it is rotated on login). So after a browser-side login the token is always there for the next write. Read the cookie right before each write, because it changes on login and logout.
- **Remember-me renewal.** When the session has expired but the `remember-me` cookie is valid, the next admin call logs the owner back in and its response sets a new `JSESSIONID`. If that call is made by the browser (through the same-origin proxy), the browser keeps the new session. If it is made server-side (Next.js server render), the new cookie does not reach the browser, so each server-side call re-authenticates from `remember-me` until a browser-side call renews the session. That works, at the cost of a short-lived server session per call.
- **Unauthenticated.** Any `/api/admin/**` call without a valid session (or remember-me cookie) → 401 `UNAUTHENTICATED`. Paths outside `/api/public/**` and `/api/admin/**` are denied.

```http
POST /api/admin/session
Content-Type: application/json

{"phone": "01711111111", "password": "…", "rememberMe": true}

200 OK
Set-Cookie: JSESSIONID=…; Path=/; Secure; HttpOnly; SameSite=Lax
Set-Cookie: remember-me=…; Max-Age=2592000; Path=/; Secure; HttpOnly; SameSite=Lax
Set-Cookie: XSRF-TOKEN=…; Path=/; Secure; SameSite=Lax
{"phone": "01711111111"}
```

```json
{"title": "Unauthorized", "status": 401,
 "detail": "The mobile number or password is wrong.", "code": "BAD_CREDENTIALS"}
```

### Services (backlog 2.1, A1, C1)

- `id` is a UUID string. `price` is a decimal string with two decimals; the request accepts a string (`"400"`, `"400.5"`, `"400.00"`) and must be ≥ 0 with at most 2 decimals. `durationMin` is a whole number > 0 (the service alone; the buffer, BR4, is added by the slot engine). Both names are required, non-blank, ≤ 100 characters. `active` is required.
- New services go to the end of the display order. The order is not editable yet (no design for it).
- Validation errors name the field: `name`, `name.bn`, `name.en`, `price`, `durationMin`, `active`.

```http
GET /api/public/services

200 OK
[{"id": "00000000-0000-0000-0001-000000000001", "name": {"bn": "চুল কাটা", "en": "Haircut"},
  "price": "300.00", "durationMin": 30}, …]
```

```http
POST /api/admin/services          (PUT /api/admin/services/{id} takes the same body)
X-XSRF-TOKEN: …

{"name": {"bn": "চুল কাটা + দাড়ি", "en": "Haircut + beard"}, "price": "400.00", "durationMin": 45, "active": true}

201 Created
Location: /api/admin/services/00000000-0000-0000-0001-000000000003
{"id": "00000000-0000-0000-0001-000000000003", "name": {"bn": "চুল কাটা + দাড়ি", "en": "Haircut + beard"},
 "price": "400.00", "durationMin": 45, "active": true}
```

### Salon and settings (A3, backlog 0.2)

Shared shape: `DayHours` = `{"day": "SATURDAY", "open": "10:00", "close": "21:00"}`. Times are `"HH:mm"` wall-clock times in the salon's zone. `open` and `close` are both `null` on a closed weekday. Responses always list all seven days, Saturday first (the Bangladesh week). Rule values are whole minutes, except `bookingWindowDays` and `maxUpcomingPerPhone`.

`GET /api/public/salon` (no login). The customer pages get only what they show. Holidays come through `availability/days`, and the owner-only values (buffer, BR10, BR11) are left out.

```json
{"name": "[SALON NAME]", "phone": "[SALON PHONE]", "timezone": "Asia/Dhaka",
 "openingHours": [{"day": "SATURDAY", "open": "10:00", "close": "21:00"}, …,
                  {"day": "FRIDAY", "open": null, "close": null}],
 "bookingWindowDays": 7, "minNoticeMin": 30, "cancelCutoffMin": 60}
```

`GET /api/admin/settings` returns this shape, and `PUT /api/admin/settings` takes and returns it. The values shown are the seeded defaults: the requirement defaults, plus the design's hours of 10 AM to 9 PM with Friday closed. `holidays` are salon-zone dates, returned in ascending order.

```json
{"openingHours": [{"day": "SATURDAY", "open": "10:00", "close": "21:00"}, …,
                  {"day": "FRIDAY", "open": null, "close": null}],
 "holidays": ["2027-03-20"],
 "slotIntervalMin": 30, "bufferMin": 5, "bookingWindowDays": 7, "minNoticeMin": 30,
 "cancelCutoffMin": 60, "maxUpcomingPerPhone": 2, "noShowGraceMin": 15}
```

PUT validation: every field is required. A failure returns 400 `VALIDATION_FAILED` with `errors[].field` set to the JSON path, for example `slotIntervalMin` or `openingHours[6].close`. The limits are input limits for the owner's form, not rule values.

| Field | Rule | Allowed |
|---|---|---|
| `slotIntervalMin` | BR3 | 15 or 30 |
| `bufferMin` | BR4 | 0–60 |
| `bookingWindowDays` | BR5 | 1–60 |
| `minNoticeMin` | BR6 | 0–1440 |
| `cancelCutoffMin` | BR7 | 0–2880 |
| `maxUpcomingPerPhone` | BR10 | 1–10 |
| `noShowGraceMin` | BR11 | 0–120 |
| `openingHours` | A3 | exactly 7 entries, one per weekday. `open`/`close` must be `HH:mm`, both set or both null, and `close` after `open` on the same day (no overnight hours) |
| `holidays` | A3 | ISO dates, no duplicates, at most 366 |

Concurrent PUTs: last write wins (no version field in phase 1). Existing bookings are kept when settings change; see "Open questions" in docs/requirements/phase-1.md.

If the body cannot be parsed (an unknown `day`, a bad date, a field of the wrong type), the response is 400 `BAD_REQUEST`.

## Barber

None. Barbers have no view in phase 1; only the owner sees bookings (decided 2026-12-17).
