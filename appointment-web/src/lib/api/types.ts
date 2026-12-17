/**
 * DTO types that mirror docs/architecture/api.md (status: agreed 2026-12-17).
 *
 * Conventions from the contract:
 * - Times are ISO-8601 instants in UTC (`Instant`); screens show them in Asia/Dhaka.
 * - Money is a decimal string in BDT (`Money`, e.g. "400.00"), never a number.
 * - Durations are whole minutes (fields ending in `Min`).
 * - Service names are bilingual (`LocalizedName`).
 *
 * The contract names the fields of each endpoint but not every field's exact
 * name or type. Where this file had to choose, the choice is listed under
 * "Left open" in the W0.4 pull request and must be confirmed with the backend
 * (api-contract skill) before the endpoint goes `live`.
 */

// ---------------------------------------------------------------- primitives

/** ISO-8601 instant in UTC, e.g. "2026-12-14T10:30:00Z". */
export type Instant = string;
/** Calendar date in the salon's zone, ISO format "YYYY-MM-DD". */
export type LocalDate = string;
/** Wall-clock time in the salon's zone, "HH:mm". */
export type LocalTime = string;
/** Decimal string in BDT, e.g. "400.00". */
export type Money = string;
/** Server-assigned identifier. */
export type Id = string;

export type Locale = "bn" | "en";

export interface LocalizedName {
  bn: string;
  en: string;
}

export type DayOfWeek =
  | "MONDAY"
  | "TUESDAY"
  | "WEDNESDAY"
  | "THURSDAY"
  | "FRIDAY"
  | "SATURDAY"
  | "SUNDAY";

/** GLOSSARY: Status. Booked → Arrived → Completed; Booked → Cancelled | NoShow. */
export type AppointmentStatus = "BOOKED" | "ARRIVED" | "COMPLETED" | "CANCELLED" | "NO_SHOW";

/** GLOSSARY: Source. */
export type AppointmentSource = "ONLINE" | "WALK_IN" | "PHONE";

/**
 * Opening hours for one weekday. `open`/`close` are null when the salon is closed that day.
 * Responses list all seven days, Saturday first.
 */
export interface DayHours {
  day: DayOfWeek;
  open: LocalTime | null;
  close: LocalTime | null;
}

// ---------------------------------------------------------------- public

/** GET /api/public/salon */
export interface Salon {
  name: string;
  phone: string;
  /** IANA zone, "Asia/Dhaka" in phase 1. */
  timezone: string;
  openingHours: DayHours[];
  /** BR5 */
  bookingWindowDays: number;
  /** BR6 */
  minNoticeMin: number;
  /** BR7 */
  cancelCutoffMin: number;
}

/** One entry of GET /api/public/services (active services only). */
export interface Service {
  id: Id;
  name: LocalizedName;
  price: Money;
  durationMin: number;
}

/** One entry of GET /api/public/barbers (active barbers only). */
export interface Barber {
  id: Id;
  name: string;
}

/** Query of GET /api/public/availability. `barberId` absent = any available (BR8). */
export interface AvailabilityQuery {
  serviceId: Id;
  barberId?: Id;
  date: LocalDate;
}

export interface AvailableSlot {
  start: Instant;
}

/** GET /api/public/availability: free start times for one day. */
export interface Availability {
  date: LocalDate;
  slots: AvailableSlot[];
}

/** Query of GET /api/public/availability/days. */
export interface AvailabilityDaysQuery {
  serviceId: Id;
  barberId?: Id;
}

/** OPEN = bookable, CLOSED = salon closed (opening hours / holiday), OFF = barber off day or leave. */
export type DayState = "OPEN" | "CLOSED" | "OFF";

export interface AvailabilityDay {
  date: LocalDate;
  state: DayState;
}

/** GET /api/public/availability/days: dates in the booking window (BR5). */
export interface AvailabilityDays {
  days: AvailabilityDay[];
}

/** Body of POST /api/public/bookings. */
export interface CreateBookingRequest {
  serviceId: Id;
  /** Omit or null for "any available" (BR8). */
  barberId?: Id | null;
  start: Instant;
  name: string;
  phone: string;
  locale: Locale;
}

/** 201 of POST /api/public/bookings, and of POST …/reschedule (the new booking). */
export interface BookingCreated {
  code: string;
  manageToken: string;
  /** The barber assigned to the booking (the chosen one, or the first free one for BR8). */
  barber: Barber;
}

/** GET /api/public/bookings/{manageToken} */
export interface ManagedBooking {
  code: string;
  status: AppointmentStatus;
  start: Instant;
  customerName: string;
  service: Service;
  barber: Barber;
  /** False once `changeCutoff` has passed (BR7) or the booking is no longer BOOKED. */
  canChange: boolean;
  /** Last moment the customer may cancel or reschedule (BR7). */
  changeCutoff: Instant;
}

/** Body of POST /api/public/bookings/{manageToken}/reschedule. */
export interface RescheduleRequest {
  start: Instant;
  barberId?: Id | null;
}

// ---------------------------------------------------------------- admin

/** Body of POST /api/admin/session (ADR 0004). */
export interface LoginRequest {
  phone: string;
  password: string;
  /** "Keep me logged in" on the Login screen. */
  rememberMe: boolean;
}

/** 200 body of POST and GET /api/admin/session: the logged-in owner. */
export interface AdminSession {
  phone: string;
}

export interface TodayCounts {
  booked: number;
  walkIns: number;
  noShows: number;
}

interface TimelineEntryBase {
  start: Instant;
  end: Instant;
}

export interface AppointmentEntry extends TimelineEntryBase {
  type: "APPOINTMENT";
  id: Id;
  code: string;
  status: AppointmentStatus;
  source: AppointmentSource;
  /** Absent for anonymous walk-ins. */
  customerName?: string;
  customerPhone?: string;
  service: Service;
  barber: Barber;
  /**
   * Whether the owner may mark this appointment No-show now (BR11). The backend
   * decides; the UI never computes the grace period itself.
   */
  canMarkNoShow?: boolean;
}

export interface BlockEntry extends TimelineEntryBase {
  type: "BLOCK";
  id: Id;
  reason: string;
}

export interface FreeEntry extends TimelineEntryBase {
  type: "FREE";
}

export type TimelineEntry = AppointmentEntry | BlockEntry | FreeEntry;

export interface BarberTimeline {
  barber: Barber;
  entries: TimelineEntry[];
}

/** GET /api/admin/today?date */
export interface Today {
  date: LocalDate;
  counts: TodayCounts;
  barbers: BarberTimeline[];
}

/** Statuses the owner can move an appointment to. */
export type StatusChange = Exclude<AppointmentStatus, "BOOKED">;

/** Body of POST /api/admin/appointments/{id}/status. */
export interface StatusChangeRequest {
  status: StatusChange;
}

export interface BarberNow {
  barber: Barber;
  freeNow: boolean;
  /** Next free start for the service, or null if none today. */
  nextFree: Instant | null;
}

/** GET /api/admin/availability/now?serviceId */
export interface AvailabilityNow {
  barbers: BarberNow[];
}

/** Body of POST /api/admin/appointments (walk-in or phone booking, BR9). */
export interface CreateAppointmentRequest {
  serviceId: Id;
  barberId: Id;
  start: Instant;
  source: Exclude<AppointmentSource, "ONLINE">;
  name?: string;
  phone?: string;
}

/** Admin view of a service, including inactive ones (A1). */
export interface AdminService extends Service {
  active: boolean;
}

/** Body of POST /api/admin/services and PUT /api/admin/services/{id}. */
export type ServiceInput = Omit<AdminService, "id">;

/** One working window, half-open [start, end). A day may have several (split shift). */
export interface WorkingHours {
  day: DayOfWeek;
  start: LocalTime;
  end: LocalTime;
}

/** Leave from `start` to `end`, both inclusive. A single day has `start === end`. */
export interface LeaveRange {
  start: LocalDate;
  end: LocalDate;
}

/** GET /api/admin/barbers/{id} and each entry of GET /api/admin/barbers (A2). */
export interface BarberSchedule {
  id: Id;
  name: string;
  /** Inactive barbers are hidden from customers. */
  active: boolean;
  /** List order, lower first (ties by id). Also the "any available" order (BR8). */
  displayOrder: number;
  /** Sorted Monday first, then by start. */
  weeklyHours: WorkingHours[];
  offDay: DayOfWeek | null;
  /** Sorted by start. */
  leave: LeaveRange[];
}

/** Body of PUT /api/admin/barbers/{id}. */
export type BarberScheduleInput = Omit<BarberSchedule, "id">;

/**
 * Body of POST /api/admin/blocks (A7). `start`/`end`: whole minutes, half-open, on one date in the
 * salon's zone. `reason`: optional, ≤ 100 characters.
 */
export interface CreateBlockRequest {
  barberId: Id;
  start: Instant;
  end: Instant;
  reason?: string | null;
}

/** POST /api/admin/blocks (201) and each entry of GET /api/admin/blocks. */
export interface TimeBlock {
  id: Id;
  barberId: Id;
  start: Instant;
  end: Instant;
  /** Null when the owner gave none. */
  reason: string | null;
}

/**
 * GET/PUT /api/admin/settings (A3). Every rule value is owner-configurable. PUT replaces every
 * field; the input limits are listed in docs/architecture/api.md ("Salon and settings").
 */
export interface SalonSettings {
  openingHours: DayHours[];
  holidays: LocalDate[];
  /** BR3: 15 or 30. */
  slotIntervalMin: 15 | 30;
  /** BR4 */
  bufferMin: number;
  /** BR5 */
  bookingWindowDays: number;
  /** BR6 */
  minNoticeMin: number;
  /** BR7 */
  cancelCutoffMin: number;
  /** BR10 */
  maxUpcomingPerPhone: number;
  /** BR11 */
  noShowGraceMin: number;
}

export type ReportPeriod = "day" | "month";

export interface ReportQuery {
  period: ReportPeriod;
  date: LocalDate;
}

export interface ReportCounts {
  total: number;
  completed: number;
  cancelled: number;
  noShows: number;
}

export interface BarberReport {
  barber: Barber;
  appointments: number;
  /** Completed only. */
  revenue: Money;
}

export interface DailyReportPoint {
  date: LocalDate;
  appointments: number;
  /** Completed only. */
  revenue: Money;
}

/** GET /api/admin/reports?period&date (R1). */
export interface Report {
  period: ReportPeriod;
  date: LocalDate;
  counts: ReportCounts;
  /** Only Completed appointments count toward revenue. */
  revenue: Money;
  /** Online bookings / all appointments, 0..1. */
  onlineShare: number;
  perBarber: BarberReport[];
  last7Days: DailyReportPoint[];
}

// ---------------------------------------------------------------- errors

/** Business rules the API reports in `ProblemDetail.rule`. */
export type RuleId =
  | "BR1"
  | "BR2"
  | "BR3"
  | "BR4"
  | "BR5"
  | "BR6"
  | "BR7"
  | "BR8"
  | "BR9"
  | "BR10"
  | "BR11";

/** BR1 (409): a free time close to the one that was just taken. `barber` null = first free barber. */
export interface SlotAlternative {
  start: Instant;
  barber: Barber | null;
}

/** BR10 (409): one of the phone number's upcoming bookings. */
export interface UpcomingBooking {
  code: string;
  start: Instant;
  serviceName: LocalizedName;
  barberName: string;
}

/** 409 on leave (PUT /api/admin/barbers/{id}) or block (POST /api/admin/blocks): a booking in the way. */
export interface ConflictingBooking {
  id: Id;
  code: string;
  start: Instant;
  /** Null or absent for anonymous walk-ins. */
  customerName?: string | null;
}

/** One invalid field on a 400 `VALIDATION_FAILED` problem. */
export interface FieldError {
  field: string;
  message: string;
}

/** `ProblemDetail.code` values named in the contract's conventions. */
export type ErrorCode =
  | "VALIDATION_FAILED"
  /** 409 on PUT /api/admin/barbers/{id}: new leave falls on bookings (`bookings`). */
  | "LEAVE_CLASHES_WITH_BOOKINGS"
  /** 409 on POST /api/admin/blocks: bookings fall in the new block (`bookings`). */
  | "BLOCK_CLASHES_WITH_BOOKINGS"
  /** 409 on POST /api/admin/blocks: the barber already has a block then (`blocks`). */
  | "BLOCK_OVERLAPS_BLOCK"
  | "NOT_FOUND"
  | "BAD_REQUEST"
  | "METHOD_NOT_ALLOWED"
  | "INTERNAL_ERROR"
  | "UNAUTHENTICATED"
  | "BAD_CREDENTIALS"
  | "TOO_MANY_ATTEMPTS"
  | "CSRF_TOKEN_INVALID";

/** Extra properties error screens need, carried next to the RFC 9457 fields. */
export interface ProblemExtras {
  /** 400 VALIDATION_FAILED */
  errors?: FieldError[];
  /** BR1 */
  alternatives?: SlotAlternative[];
  /** BR10 */
  upcomingBookings?: UpcomingBooking[];
  /** Leave / block clash */
  bookings?: ConflictingBooking[];
  /** BLOCK_OVERLAPS_BLOCK: the barber's blocks in the way (may be empty on a race). */
  blocks?: TimeBlock[];
  /** BR7: the cutoff that has passed. */
  changeCutoff?: Instant;
  /** 429 TOO_MANY_ATTEMPTS on login: seconds until the next try is allowed. */
  retryAfterSeconds?: number;
}

/** RFC 9457 problem detail, as sent with `application/problem+json`. */
export interface ProblemDetail extends ProblemExtras {
  type?: string;
  title?: string;
  status: number;
  detail?: string;
  instance?: string;
  /** Business-rule violations, e.g. "BR10". */
  rule?: RuleId | (string & {});
  /** Other machine-readable errors; the HTTP status name unless an endpoint documents one. */
  code?: ErrorCode | (string & {});
}
