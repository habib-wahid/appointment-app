# Phase 1 requirements (digest)

Digest of `appointment-api/docs/requirement/Men's_Salon_Business_Requirement.pdf` (Dec 13, 2026). If this file and the PDF disagree, the PDF wins; fix this file.

**Goal:** a mobile-friendly web booking system. Customers book a barber online without calling, and the salon gets one live view of its day. It serves one salon with a small team of barbers and must extend to more salons without a redesign.

## Users

| User | Needs | Uses |
|---|---|---|
| Customer | Book a preferred barber at a known time without calling | Public booking page on a phone, opened from Facebook/WhatsApp. No account. |
| Owner / admin | See the whole day, prevent clashes, record walk-ins, cut no-shows | Admin dashboard on a phone or counter tablet, with login |
| Barber | Know who is next | **No access in phase 1** (decided 2026-12-17). The owner sees all bookings and updates statuses. |

## Features

### Customer booking
| ID | Feature | Description |
|---|---|---|
| C1 | Service list | Each service (haircut, beard trim, shave, facial…) with price and duration |
| C2 | Barber choice | Pick a barber or "any available" |
| C3 | Date and slot picker | Only slots free for the chosen barber and service duration |
| C4 | Quick booking | Name + phone only; no account; optional phone OTP |
| C5 | Booking confirmation | On-screen booking code + SMS confirmation |
| C6 | Cancel or reschedule | Via link in the SMS, up to the cancellation cutoff |

### Salon administration
| ID | Feature | Description |
|---|---|---|
| A1 | Service management | Add, edit or disable services; set price and duration |
| A2 | Barber management | Working hours, weekly off day, leave days per barber |
| A3 | Salon settings | Opening hours, holidays, slot interval (15 or 30 min), buffer |
| A4 | Today's view | Timeline of today's appointments per barber; the main daily screen |
| A5 | Status updates | Booked, Arrived, Completed, No-show, Cancelled |
| A6 | Walk-in entry | Owner adds a walk-in into an open slot (target: 2 taps from Today's view) |
| A7 | Block time | Block a barber's time (lunch, errand, leaving early) |
| A8 | Admin login | Password-protected access for the owner |

### Notifications
| ID | Feature | Description |
|---|---|---|
| N1 | Confirmation SMS | On booking made, rescheduled or cancelled |
| N2 | Reminder SMS | 1–2 hours before the appointment |

### Reports
| ID | Feature | Description |
|---|---|---|
| R1 | Basic dashboard | Daily and monthly appointment counts, revenue from Completed, no-show count, bookings per barber |

## Business rules

| ID | Rule | Default (owner can change) |
|---|---|---|
| BR1 | A barber's appointments may not overlap. **Enforced by the database**, not only the app | Always on |
| BR2 | A slot is free only if the barber is working, the salon is open, the time is not blocked, and the full service duration + buffer fits | Always on |
| BR3 | Slot interval for start times | 30 min (15 or 30) |
| BR4 | Buffer between customers | 5 min |
| BR5 | Booking window: how far ahead customers can book | 7 days |
| BR6 | Minimum notice for an online booking | 30 min before start |
| BR7 | Customer cancel/reschedule cutoff | 1 h before start |
| BR8 | "Any available" assigns the first free barber for the slot | Always on |
| BR9 | Walk-ins follow the same slot rules as online bookings | Always on |
| BR10 | Max upcoming bookings per phone number | 2 |
| BR11 | A booking not marked Arrived within a grace period after start can be marked No-show | 15 min |

**Status lifecycle:** Booked → Arrived → Completed. From Booked, an appointment can also go to Cancelled or NoShow. Completed, Cancelled and NoShow are final.
**Revenue:** only Completed appointments count.
**Reschedule** = cancel + new booking through the same slot check.

## Success metrics (baseline set in the first 2 weeks live)

The system must record enough data to compute these metrics:
- Online share = online bookings / all appointments (needs `source`: ONLINE | WALK_IN | PHONE)
- No-show rate = NoShow / all booked
- Booked hours per barber per day = sum of service durations of Completed appointments
- Double bookings = 0
- Owner adoption = days with at least one status update (needs status-change timestamps)

## Constraints

- The customer page must work on low-end Android phones over slow mobile data.
- Bangla labels, with English as an option.
- SMS goes through a local Bangladeshi gateway. Keep cost low.
- Hosting + SMS must be affordable monthly for a small salon.

## Out of scope (phase 2 candidates)

Online payment/deposit (bKash, Nagad); customer accounts and history; loyalty; reviews; barber self-service login; multi-branch UI; inventory/payroll; native app; WhatsApp notifications.

## Delivery stages

1. Confirm scope with the owner (services, prices, durations, barber schedules, rule defaults)
2. Build the core: slot engine, booking page, Today's view, walk-in entry, status updates
3. Notifications and reports
4. Pilot about 1 week alongside the current method, then go live

## Open questions (record answers here with a date)

- [ ] Phone OTP in phase 1, or only once spam appears?
- [x] Should barbers see their own schedule on their phones in phase 1? **No (2026-12-17).** Barbers see nothing; only the owner sees bookings.
- [ ] BR8 "first free barber": first in which order? **Interim (2026-12-17, backlog 2.5):** the order the caller lists the candidate barbers in; the caller must keep it stable. Still open: where that order comes from (for example an owner-set barber display order, tie-broken by id) — decide before 2.6 wires the adapter. **Update (2026-12-17, backlog 2.2):** `staff` stores an owner-editable `displayOrder` per barber and `Barbers.activeInOrder` returns barbers by display order, then id; the public barber list uses the same order. Still to confirm with the owner: that this is the right BR8 order (vs. e.g. least busy). **Interim (2026-12-17, backlog 2.6):** the scheduling adapter uses `Barbers.activeInOrder` (display order, then id) as the BR8 order, for both the availability endpoints and booking. Still to confirm with the owner.
- [ ] A2 (raised 2026-12-17, backlog 2.2): when the owner changes a barber's weekly hours or off day, or deactivates the barber, and existing bookings fall outside the new schedule, should the save be refused with a 409 (like leave) or only warn? Today only new leave is checked. Decide before 2.6.
- [ ] BR5 vs walk-ins/phone (raised 2026-12-17, backlog 2.6): the slot engine applies the booking window to the owner too (2.4 decision), so a phone booking further ahead than `bookingWindowDays` is refused. BR5 speaks of customers. Decide before 2.8.
- [ ] Pricing model for the first salon: monthly, one-time, or free pilot?
- [ ] When the owner changes opening hours, adds a holiday or changes the buffer, what happens to bookings already made that no longer fit? **Interim (2026-12-17, backlog 0.2):** `PUT /api/admin/settings` saves and existing bookings are kept unchanged; new bookings follow the new values. Decide before 2.6 whether the PUT should instead return 409 listing the clashing bookings (like barber leave and blocks).
- [ ] Which SMS gateway, and its cost per SMS? **Deferred (2026-12-17):** use a dummy sender that only logs messages until a gateway is chosen.

## Decisions (2026-12-17)

- API contract in `docs/architecture/api.md` agreed.
- Owner login uses a session cookie (ADR 0004).
- SMS: dummy (logging) sender only; no real gateway for now.
- No barber view in phase 1.
- ADR 0002 accepted: PostgreSQL with a btree_gist exclusion constraint for BR1, Spring Data JPA, Flyway and Testcontainers (the user asked to integrate the database; backlog 0.1).
- [ ] Full service list with prices and durations; each barber's hours and off day
