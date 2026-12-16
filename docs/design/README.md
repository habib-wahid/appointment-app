# Phase 1 UI design

**Canvas:** https://claude.ai/artifact/BuRsLdvKKSmhZ4DiXawk3A
Each screen is a file `project/<Name>.dc.html` on the canvas (slug `584d6356-0a36-4b26-96f6-a3a5e4fa2309`). Agents read it with the claude-artifacts `read_file` tool. The canvas is the source of truth for layout and copy; this file maps it to code.

Placeholders still to fill: `[SALON NAME]`, `[SALON PHONE]`, `[SUPPORT CONTACT]`.

## Screens → routes

Routes live under `/[lang]` (`bn` default, `en`). The status column tracks the frontend build.

### Customer
| Canvas file | Screen | Route | Features / rules | Status |
|---|---|---|---|---|
| `Main.dc.html`, `MainBn.dc.html` | Choose a service | `/` | C1 | todo |
| `Barber.dc.html` | Barber and time | `/book/time` | C2, C3, BR3, BR5, BR6, BR8 | todo |
| `Details.dc.html` | Your details | `/book/details` | C4 | todo |
| `Confirmed.dc.html` | Booking confirmed | `/book/done/[code]` | C5 | todo |
| `SlotTaken.dc.html` | Time just taken | state of `/book/details` on 409 `BR1` | BR1 | todo |
| `PhoneLimit.dc.html` | Booking limit reached | state of `/book/details` on 409 `BR10` | BR10 | todo |
| `ManageBooking.dc.html` | Manage booking (SMS link) | `/b/[token]` | C6 | todo |
| `Cancelled.dc.html` | Booking cancelled | state of `/b/[token]` after cancel | C6, N1 | todo |
| `TooLate.dc.html` | Too late to change | state of `/b/[token]` past cutoff | BR7 | todo |

### Owner (admin, login required)
| Canvas file | Screen | Route | Features / rules | Status |
|---|---|---|---|---|
| `Login.dc.html` | Log in | `/admin/login` | A8 | todo |
| `Today.dc.html` | Today | `/admin` | A4, A5, BR11 | todo |
| `WalkIn.dc.html` | Add walk-in | `/admin/walk-in` | A6, BR9 | todo |
| `Reports.dc.html` | Reports | `/admin/reports` | R1 | todo |
| `Settings.dc.html` | Barbers and settings | `/admin/settings` | A2, A3 | todo |
| `ServiceEdit.dc.html` | Edit service | `/admin/settings/services/[id]` | A1 | todo |
| `BarberEdit.dc.html` | Barber hours and leave | `/admin/settings/barbers/[id]` | A2 | todo |
| `BlockTime.dc.html` | Block time | `/admin/block-time` | A7 | todo |

### Barber
| Canvas file | Screen | Route | Features | Status |
|---|---|---|---|---|
| `BarberDay.dc.html` | My day (view only) | `/barber` | — (open question: phase 1 or not) | blocked |

## Shared components seen across screens

| Component | Where | Notes |
|---|---|---|
| `StepProgress` | Main, Barber, Details | 3 bars + "Step n of 3" |
| `ServiceOption` | Main, MainBn | name, duration, price, selected check, optional "Popular" tag |
| `ChoiceChip` | barber, date, slot, duration, reason pickers | selected = ink fill + `aria-pressed`; unavailable = dashed + disabled |
| `BottomBar` | most screens | white bar with summary + primary action |
| `StatusBadge` | Confirmed, Today, Manage | see colours below |
| `Notice` | many | `soft` (info), `success`, `warning` (gold-soft), `danger` |
| `AdminNav` | Today, Reports, Settings | 3 tabs, `aria-current="page"` |
| `LocaleToggle` | Main | EN / বাংলা |

## Status colours

| Status | Background | Text |
|---|---|---|
| Booked | `info-soft` | `info-ink` |
| Arrived | `gold-soft` | `gold-ink` |
| Completed | `success-soft` | `success-ink` |
| No-show | `danger-soft` | `danger-ink` |
| Cancelled | `neutral-chip` | `body` |

## Type and spacing

- Display (headings, prices, codes): Space Grotesk 700. Page title 28px / 1.15. Body: Inter. Bangla: Hind Siliguri.
- Screen padding 20px; controls 44–56px tall; field radius 14px, control radius 12px, card radius 16–20px, pills fully round.
