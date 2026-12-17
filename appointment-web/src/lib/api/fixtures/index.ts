/**
 * Mock API responses for tests, shaped exactly like ./../types.ts and matching the
 * sample data on the Phase 1 UI canvas. Instants are UTC; Asia/Dhaka is UTC+6, so
 * "Mon 14 Dec, 4:30 PM" in the salon is 2026-12-14T10:30:00Z.
 *
 * Use `jsonResponse` / `problemResponse` to stub `fetch`, or mock `publicApi` /
 * `adminApi` and return these objects directly.
 */
import type {
  AdminService,
  AdminSession,
  Availability,
  AvailabilityDays,
  AvailabilityNow,
  Barber,
  BarberSchedule,
  BookingCreated,
  DayHours,
  ManagedBooking,
  ProblemDetail,
  Report,
  Salon,
  SalonSettings,
  Service,
  Today,
} from "../types";

// ---------------------------------------------------------------- catalog

export const haircut: Service = {
  id: "svc-haircut",
  name: { bn: "চুল কাটা", en: "Haircut" },
  price: "300.00",
  durationMin: 30,
};
export const beardTrim: Service = {
  id: "svc-beard-trim",
  name: { bn: "দাড়ি ছাঁটা", en: "Beard trim" },
  price: "150.00",
  durationMin: 15,
};
export const haircutAndBeard: Service = {
  id: "svc-haircut-beard",
  name: { bn: "চুল কাটা + দাড়ি", en: "Haircut + beard" },
  price: "400.00",
  durationMin: 45,
};
export const cleanShave: Service = {
  id: "svc-clean-shave",
  name: { bn: "ক্লিন শেভ", en: "Clean shave" },
  price: "200.00",
  durationMin: 20,
};
export const facial: Service = {
  id: "svc-facial",
  name: { bn: "ফেসিয়াল", en: "Facial" },
  price: "500.00",
  durationMin: 30,
};

export const services: Service[] = [haircut, beardTrim, haircutAndBeard, cleanShave, facial];

export const adminServices: AdminService[] = services.map((s) => ({ ...s, active: true }));

export const rahim: Barber = { id: "brb-rahim", name: "Rahim" };
export const karim: Barber = { id: "brb-karim", name: "Karim" };
export const sajib: Barber = { id: "brb-sajib", name: "Sajib" };

export const barbers: Barber[] = [rahim, karim, sajib];

// ---------------------------------------------------------------- salon

const DAYS = ["SATURDAY", "SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"] as const;

/** Open 10 AM to 9 PM every day. */
export const openingHours: DayHours[] = DAYS.map((day) => ({ day, open: "10:00", close: "21:00" }));

export const salon: Salon = {
  name: "[SALON NAME]",
  phone: "[SALON PHONE]",
  timezone: "Asia/Dhaka",
  openingHours,
  bookingWindowDays: 7,
  minNoticeMin: 30,
  cancelCutoffMin: 60,
};

/** Rule defaults from docs/requirements/phase-1.md. */
export const settings: SalonSettings = {
  openingHours,
  holidays: [],
  slotIntervalMin: 30,
  bufferMin: 5,
  bookingWindowDays: 7,
  minNoticeMin: 30,
  cancelCutoffMin: 60,
  maxUpcomingPerPhone: 2,
  noShowGraceMin: 15,
};

// ---------------------------------------------------------------- availability

/** Haircut + beard with Karim on Mon 14 Dec. */
export const availability: Availability = {
  date: "2026-12-14",
  slots: [
    { start: "2026-12-14T09:30:00Z" }, // 3:30 PM
    { start: "2026-12-14T10:30:00Z" }, // 4:30 PM
    { start: "2026-12-14T11:00:00Z" }, // 5:00 PM
    { start: "2026-12-14T11:30:00Z" }, // 5:30 PM
  ],
};

export const availabilityDays: AvailabilityDays = {
  days: [
    { date: "2026-12-14", state: "OPEN" },
    { date: "2026-12-15", state: "OPEN" },
    { date: "2026-12-16", state: "CLOSED" },
    { date: "2026-12-17", state: "OPEN" },
    { date: "2026-12-18", state: "OFF" },
    { date: "2026-12-19", state: "OPEN" },
    { date: "2026-12-20", state: "OPEN" },
  ],
};

// ---------------------------------------------------------------- bookings

/** BK-4821: Haircut + beard with Karim, Mon 14 Dec 4:30 PM Dhaka. */
export const bookingCreated: BookingCreated = {
  code: "BK-4821",
  manageToken: "mt_7Qp2x9LkV3",
  barber: karim,
};

export const managedBooking: ManagedBooking = {
  code: "BK-4821",
  status: "BOOKED",
  start: "2026-12-14T10:30:00Z",
  customerName: "Arif",
  service: haircutAndBeard,
  barber: karim,
  canChange: true,
  changeCutoff: "2026-12-14T09:30:00Z", // 3:30 PM, BR7 default 1 h
};

/** The same booking after its cutoff (TooLate screen). */
export const managedBookingPastCutoff: ManagedBooking = { ...managedBooking, canChange: false };

export const cancelledBooking: ManagedBooking = { ...managedBooking, status: "CANCELLED", canChange: false };

// ---------------------------------------------------------------- admin

/** Sun 13 Dec, a slice of the Today canvas. 10:30 Dhaka = 04:30Z. */
export const today: Today = {
  date: "2026-12-13",
  counts: { booked: 12, walkIns: 3, noShows: 1 },
  barbers: [
    {
      barber: rahim,
      entries: [
        {
          type: "APPOINTMENT",
          id: "apt-1101",
          code: "BK-4790",
          status: "ARRIVED",
          source: "ONLINE",
          customerName: "Tanvir Ahmed",
          service: haircutAndBeard,
          barber: rahim,
          start: "2026-12-13T05:00:00Z",
          end: "2026-12-13T05:45:00Z",
          canMarkNoShow: false,
        },
        { type: "FREE", start: "2026-12-13T05:50:00Z", end: "2026-12-13T07:00:00Z" },
        { type: "BLOCK", id: "blk-1", reason: "Lunch", start: "2026-12-13T07:00:00Z", end: "2026-12-13T07:30:00Z" },
      ],
    },
    {
      barber: karim,
      entries: [
        {
          type: "APPOINTMENT",
          id: "apt-1030",
          code: "BK-4788",
          status: "COMPLETED",
          source: "WALK_IN",
          service: beardTrim,
          barber: karim,
          start: "2026-12-13T04:30:00Z",
          end: "2026-12-13T04:45:00Z",
          canMarkNoShow: false,
        },
        {
          type: "APPOINTMENT",
          id: "apt-1130",
          code: "BK-4795",
          status: "BOOKED",
          source: "ONLINE",
          customerName: "Nayeem Islam",
          service: cleanShave,
          barber: karim,
          start: "2026-12-13T05:30:00Z",
          end: "2026-12-13T05:50:00Z",
          canMarkNoShow: true,
        },
      ],
    },
    { barber: sajib, entries: [{ type: "FREE", start: "2026-12-13T04:00:00Z", end: "2026-12-13T15:00:00Z" }] },
  ],
};

export const availabilityNow: AvailabilityNow = {
  barbers: [
    { barber: rahim, freeNow: false, nextFree: "2026-12-13T05:50:00Z" },
    { barber: karim, freeNow: false, nextFree: "2026-12-13T06:00:00Z" },
    { barber: sajib, freeNow: true, nextFree: "2026-12-13T05:20:00Z" },
  ],
};

export const karimSchedule: BarberSchedule = {
  id: karim.id,
  name: karim.name,
  active: true,
  displayOrder: 2,
  weeklyHours: DAYS.filter((d) => d !== "FRIDAY").map((day) => ({ day, start: "10:00", end: "21:00" })),
  offDay: "FRIDAY",
  leave: [{ start: "2026-12-24", end: "2026-12-24" }],
};

export const dailyReport: Report = {
  period: "day",
  date: "2026-12-13",
  counts: { total: 16, completed: 11, cancelled: 2, noShows: 1 },
  revenue: "3850.00",
  onlineShare: 0.75,
  perBarber: [
    { barber: rahim, appointments: 6, revenue: "1550.00" },
    { barber: karim, appointments: 6, revenue: "1300.00" },
    { barber: sajib, appointments: 4, revenue: "1000.00" },
  ],
  last7Days: [
    { date: "2026-12-07", appointments: 14, revenue: "3400.00" },
    { date: "2026-12-08", appointments: 12, revenue: "2900.00" },
    { date: "2026-12-09", appointments: 15, revenue: "3600.00" },
    { date: "2026-12-10", appointments: 18, revenue: "4300.00" },
    { date: "2026-12-11", appointments: 20, revenue: "4900.00" },
    { date: "2026-12-12", appointments: 17, revenue: "4100.00" },
    { date: "2026-12-13", appointments: 16, revenue: "3850.00" },
  ],
};

// ---------------------------------------------------------------- errors

/** 409 BR1 on POST /api/public/bookings: Mon 14 Dec 4:30 PM with Karim was just taken. */
export const slotTakenProblem: ProblemDetail = {
  type: "about:blank",
  title: "Slot no longer available",
  status: 409,
  detail: "The chosen time was booked by someone else.",
  instance: "/api/public/bookings",
  rule: "BR1",
  alternatives: [
    { start: "2026-12-14T10:30:00Z", barber: rahim }, // same time, other barber
    { start: "2026-12-14T11:00:00Z", barber: karim }, // 30 min later
    { start: "2026-12-14T11:30:00Z", barber: null }, // first free barber
  ],
};

/** 409 BR10 on POST /api/public/bookings: the phone already holds two upcoming bookings. */
export const phoneLimitProblem: ProblemDetail = {
  type: "about:blank",
  title: "Booking limit reached",
  status: 409,
  detail: "This phone number already has 2 upcoming bookings.",
  instance: "/api/public/bookings",
  rule: "BR10",
  upcomingBookings: [
    {
      code: "BK-4821",
      start: "2026-12-14T10:30:00Z",
      serviceName: haircutAndBeard.name,
      barberName: karim.name,
    },
    {
      code: "BK-4907",
      start: "2026-12-17T12:00:00Z", // Thu 17 Dec 6:00 PM
      serviceName: haircut.name,
      barberName: rahim.name,
    },
  ],
};

/** 422 BR6 on POST /api/public/bookings: less than the minimum notice before start. */
export const tooSoonProblem: ProblemDetail = {
  type: "about:blank",
  title: "Too close to start time",
  status: 422,
  detail: "Online bookings need at least 30 minutes' notice.",
  rule: "BR6",
};

/** 422 BR7 on POST /api/public/bookings/{manageToken}/cancel: past the cutoff. */
export const tooLateProblem: ProblemDetail = {
  type: "about:blank",
  title: "Too late to change",
  status: 422,
  detail: "Bookings can be changed until 1 hour before the start time.",
  instance: "/api/public/bookings/mt_7Qp2x9LkV3/cancel",
  rule: "BR7",
  changeCutoff: "2026-12-14T09:30:00Z",
};

/** 422 BR11 on POST /api/admin/appointments/{id}/status with NO_SHOW before the grace period. */
export const tooEarlyForNoShowProblem: ProblemDetail = {
  type: "about:blank",
  title: "Too early for no-show",
  status: 422,
  detail: "A no-show can be recorded 15 minutes after the start time.",
  rule: "BR11",
};

/** 401 on any /api/admin/** call without a valid session. */
export const unauthenticatedProblem: ProblemDetail = {
  type: "about:blank",
  title: "Unauthorized",
  status: 401,
  detail: "Log in to continue.",
  code: "UNAUTHENTICATED",
};

/** 200 on POST and GET /api/admin/session. */
export const adminSession: AdminSession = { phone: "01711111111" };

/** 401 on POST /api/admin/session: same answer for an unknown phone and a wrong password. */
export const badCredentialsProblem: ProblemDetail = {
  type: "about:blank",
  title: "Unauthorized",
  status: 401,
  detail: "The mobile number or password is wrong.",
  code: "BAD_CREDENTIALS",
};

/** 429 on POST /api/admin/session after too many failed logins. */
export const rateLimitedProblem: ProblemDetail = {
  type: "about:blank",
  title: "Too Many Requests",
  status: 429,
  detail: "Too many attempts. Try again later.",
  code: "TOO_MANY_ATTEMPTS",
  retryAfterSeconds: 300,
};

/** 400 on POST /api/public/bookings with an invalid phone number. */
export const validationProblem: ProblemDetail = {
  type: "about:blank",
  title: "Bad Request",
  status: 400,
  detail: "The request has invalid fields.",
  code: "VALIDATION_FAILED",
  errors: [{ field: "phone", message: "must be a valid Bangladeshi mobile number" }],
};

// ---------------------------------------------------------------- Response helpers

export function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

export function problemResponse(problem: ProblemDetail): Response {
  return new Response(JSON.stringify(problem), {
    status: problem.status,
    headers: { "Content-Type": "application/problem+json" },
  });
}
