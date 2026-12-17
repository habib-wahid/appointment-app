/**
 * Small typed fetch wrapper for appointment-api (contract: docs/architecture/api.md).
 *
 * - Browser: calls the web app's own origin (`/api/...`); next.config.ts rewrites it
 *   to API_BASE_URL (ADR 0003), so cookies stay first-party and no CORS is needed.
 * - Server (Server Components, Server Functions): calls `${API_BASE_URL}/api/...`
 *   directly. API_BASE_URL is server-only and must never be a NEXT_PUBLIC_ variable.
 *   The browser's cookies are not sent automatically from the server: admin calls
 *   pass them in `options.cookie` (see `forwardedCookies()` in ./server.ts).
 * - Writes to /api/admin/** send Spring's CSRF token: the `XSRF-TOKEN` cookie is
 *   copied into the `X-XSRF-TOKEN` header (ADR 0004).
 * - Error responses become an `ApiError` (parsed from `application/problem+json`);
 *   a failed connection becomes a `NetworkError`. Map either to a screen state with
 *   `toErrorState` from ./errors.ts.
 *
 * Caching: no `cache` option is set, so Next's default applies (not cached; with
 * `cacheComponents` an uncached read belongs inside <Suspense>). A screen that may
 * cache public data (services, barbers, salon) wraps the call in `"use cache"`.
 * Never cache calls that carry cookies or read availability.
 */
import type {
  AdminService,
  AdminSession,
  Availability,
  AvailabilityDays,
  AvailabilityDaysQuery,
  AvailabilityNow,
  AvailabilityQuery,
  AppointmentEntry,
  Barber,
  BarberSchedule,
  BarberScheduleInput,
  BookingCreated,
  CreateAppointmentRequest,
  CreateBlockRequest,
  CreateBookingRequest,
  Id,
  LocalDate,
  LoginRequest,
  ManagedBooking,
  ProblemDetail,
  ProblemExtras,
  Report,
  ReportQuery,
  RescheduleRequest,
  Salon,
  SalonSettings,
  Service,
  ServiceInput,
  StatusChange,
  TimeBlock,
  Today,
} from "./types";

/** Same default as next.config.ts. */
export const DEFAULT_API_BASE_URL = "http://localhost:8080";
export const CSRF_COOKIE = "XSRF-TOKEN";
export const CSRF_HEADER = "X-XSRF-TOKEN";

export type HttpMethod = "GET" | "POST" | "PUT" | "DELETE";
export type QueryValue = string | number | boolean | null | undefined;

/** Per-call options every endpoint function accepts as its last argument. */
export interface CallOptions {
  /**
   * Server only: the incoming request's `Cookie` header, forwarded to the API so
   * admin calls carry the owner session. Ignored in the browser, where the
   * browser sends cookies itself.
   */
  cookie?: string;
  signal?: AbortSignal;
}

export interface RequestOptions extends CallOptions {
  method?: HttpMethod;
  query?: Record<string, QueryValue>;
  body?: unknown;
}

// ---------------------------------------------------------------- errors

const PROBLEM_FIELDS = new Set(["type", "title", "status", "detail", "instance", "rule", "code"]);

/** The API answered with a non-2xx status. */
export class ApiError extends Error {
  readonly status: number;
  readonly rule?: string;
  readonly code?: string;
  readonly title?: string;
  readonly detail?: string;
  /** Non-standard properties the error screens need (`alternatives`, `upcomingBookings`, …). */
  readonly extras: ProblemExtras & Record<string, unknown>;
  readonly problem: ProblemDetail;

  constructor(problem: ProblemDetail) {
    super(problem.detail ?? problem.title ?? `API error ${problem.status}`);
    this.name = "ApiError";
    this.problem = problem;
    this.status = problem.status;
    this.rule = problem.rule;
    this.code = problem.code;
    this.title = problem.title;
    this.detail = problem.detail;
    const extras: Record<string, unknown> = {};
    for (const [key, value] of Object.entries(problem)) {
      if (!PROBLEM_FIELDS.has(key)) extras[key] = value;
    }
    this.extras = extras as ProblemExtras & Record<string, unknown>;
  }
}

/** The request never got an HTTP answer (offline, DNS, connection refused). */
export class NetworkError extends Error {
  /**
   * True when the failed call ran on the server (web server → API_BASE_URL). That
   * means the backend is unreachable, not that the customer is offline.
   */
  readonly onServer: boolean;

  constructor(cause: unknown, onServer = isServer()) {
    super("Network request failed", { cause });
    this.name = "NetworkError";
    this.onServer = onServer;
  }
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

/** Builds an `ApiError` from a non-2xx response, whatever its body. */
export async function parseApiError(response: Response): Promise<ApiError> {
  const fallback: ProblemDetail = {
    status: response.status,
    title: response.statusText || undefined,
  };
  const contentType = response.headers.get("content-type") ?? "";
  if (!/application\/(problem\+)?json/i.test(contentType)) return new ApiError(fallback);
  try {
    const body: unknown = await response.json();
    if (!isRecord(body)) return new ApiError(fallback);
    return new ApiError({
      ...(body as Partial<ProblemDetail>),
      status: typeof body.status === "number" ? body.status : response.status,
    });
  } catch {
    return new ApiError(fallback);
  }
}

// ---------------------------------------------------------------- request

export function isServer(): boolean {
  return typeof window === "undefined";
}

/** Absolute API URL on the server, same-origin relative URL in the browser. */
export function buildUrl(path: string, query?: Record<string, QueryValue>): string {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(query ?? {})) {
    if (value !== undefined && value !== null) params.append(key, String(value));
  }
  const search = params.size > 0 ? `?${params.toString()}` : "";
  const base = isServer() ? (process.env.API_BASE_URL ?? DEFAULT_API_BASE_URL).replace(/\/+$/, "") : "";
  return `${base}${path}${search}`;
}

/** Reads one cookie's value from a `Cookie` header or `document.cookie` string. */
export function readCookie(cookieHeader: string | undefined, name: string): string | undefined {
  if (!cookieHeader) return undefined;
  for (const part of cookieHeader.split(";")) {
    const eq = part.indexOf("=");
    if (eq === -1) continue;
    if (part.slice(0, eq).trim() !== name) continue;
    const raw = part.slice(eq + 1).trim();
    try {
      return decodeURIComponent(raw);
    } catch {
      return raw;
    }
  }
  return undefined;
}

function isAbort(error: unknown): boolean {
  // DOMException is not an Error subclass in every runtime, so check the name only.
  return typeof error === "object" && error !== null && (error as { name?: unknown }).name === "AbortError";
}

export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  try {
    return await send<T>(path, options);
  } catch (error) {
    // A browser that came back through `remember-me` may not hold an XSRF-TOKEN yet
    // (the guard's server-side call got the fresh one). The 403 response sets it, so
    // one retry with the now-present token succeeds. Never retried on the server.
    if (
      !isServer() &&
      error instanceof ApiError &&
      error.status === 403 &&
      error.code === "CSRF_TOKEN_INVALID" &&
      readCookie(document.cookie, CSRF_COOKIE)
    ) {
      return send<T>(path, options);
    }
    throw error;
  }
}

async function send<T>(path: string, options: RequestOptions): Promise<T> {
  const method = options.method ?? "GET";
  const server = isServer();
  const headers: Record<string, string> = { Accept: "application/json, application/problem+json" };

  if (options.body !== undefined) headers["Content-Type"] = "application/json";
  if (server && options.cookie) headers.Cookie = options.cookie;

  if (method !== "GET" && path.startsWith("/api/admin/")) {
    const cookies = server ? options.cookie : document.cookie;
    const token = readCookie(cookies, CSRF_COOKIE);
    if (token) headers[CSRF_HEADER] = token;
  }

  let response: Response;
  try {
    response = await fetch(buildUrl(path, options.query), {
      method,
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
      credentials: "same-origin",
      signal: options.signal,
    });
  } catch (error) {
    if (isAbort(error)) throw error;
    throw new NetworkError(error, server);
  }

  if (!response.ok) throw await parseApiError(response);
  if (response.status === 204) return undefined as T;
  const text = await response.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

const seg = encodeURIComponent;

// ---------------------------------------------------------------- endpoints

/** /api/public/**: no auth. One function per row of the contract's Public table. */
export const publicApi = {
  /** GET /api/public/salon */
  getSalon: (opts?: CallOptions) => request<Salon>("/api/public/salon", opts),

  /** GET /api/public/services */
  getServices: (opts?: CallOptions) => request<Service[]>("/api/public/services", opts),

  /** GET /api/public/barbers */
  getBarbers: (opts?: CallOptions) => request<Barber[]>("/api/public/barbers", opts),

  /** GET /api/public/availability?serviceId&barberId?&date */
  getAvailability: (query: AvailabilityQuery, opts?: CallOptions) =>
    request<Availability>("/api/public/availability", { ...opts, query: { ...query } }),

  /** GET /api/public/availability/days?serviceId&barberId? */
  getAvailabilityDays: (query: AvailabilityDaysQuery, opts?: CallOptions) =>
    request<AvailabilityDays>("/api/public/availability/days", { ...opts, query: { ...query } }),

  /** POST /api/public/bookings. 409 BR1 (alternatives), 409 BR10 (upcomingBookings), 422 BR6. */
  createBooking: (body: CreateBookingRequest, opts?: CallOptions) =>
    request<BookingCreated>("/api/public/bookings", { ...opts, method: "POST", body }),

  /** GET /api/public/bookings/{manageToken} */
  getBooking: (manageToken: string, opts?: CallOptions) =>
    request<ManagedBooking>(`/api/public/bookings/${seg(manageToken)}`, opts),

  /** POST /api/public/bookings/{manageToken}/cancel. 422 BR7 past the cutoff. */
  cancelBooking: (manageToken: string, opts?: CallOptions) =>
    request<ManagedBooking>(`/api/public/bookings/${seg(manageToken)}/cancel`, { ...opts, method: "POST" }),

  /** POST /api/public/bookings/{manageToken}/reschedule → the new booking. */
  rescheduleBooking: (manageToken: string, body: RescheduleRequest, opts?: CallOptions) =>
    request<BookingCreated>(`/api/public/bookings/${seg(manageToken)}/reschedule`, {
      ...opts,
      method: "POST",
      body,
    }),
};

/**
 * /api/admin/**: needs the owner session cookie. In the browser it is sent
 * automatically; on the server pass `{ cookie: await forwardedCookies() }`.
 *
 * `login` and `logout` must run in the browser: their `Set-Cookie` (session and
 * XSRF-TOKEN) only reaches the browser when the browser made the request. A
 * server-side fetch drops `Set-Cookie`.
 */
export const adminApi = {
  /** POST /api/admin/session: sets the session cookie. 401 BAD_CREDENTIALS, 429 TOO_MANY_ATTEMPTS. */
  login: (body: LoginRequest, opts?: CallOptions) =>
    request<AdminSession>("/api/admin/session", { ...opts, method: "POST", body }),
  /** GET /api/admin/session: the logged-in owner, or 401 UNAUTHENTICATED (admin guard). */
  getSession: (opts?: CallOptions) => request<AdminSession>("/api/admin/session", opts),

  /** DELETE /api/admin/session: clears the session cookie. */
  logout: (opts?: CallOptions) => request<void>("/api/admin/session", { ...opts, method: "DELETE" }),

  /** GET /api/admin/today?date */
  getToday: (date: LocalDate, opts?: CallOptions) =>
    request<Today>("/api/admin/today", { ...opts, query: { date } }),

  /** POST /api/admin/appointments/{id}/status. 422 for illegal transitions or BR11. */
  changeStatus: (id: Id, status: StatusChange, opts?: CallOptions) =>
    request<AppointmentEntry>(`/api/admin/appointments/${seg(id)}/status`, {
      ...opts,
      method: "POST",
      body: { status },
    }),

  /** GET /api/admin/availability/now?serviceId */
  getAvailabilityNow: (serviceId: Id, opts?: CallOptions) =>
    request<AvailabilityNow>("/api/admin/availability/now", { ...opts, query: { serviceId } }),

  /** POST /api/admin/appointments (walk-in or phone, BR9). */
  createAppointment: (body: CreateAppointmentRequest, opts?: CallOptions) =>
    request<AppointmentEntry>("/api/admin/appointments", { ...opts, method: "POST", body }),

  /** GET /api/admin/services */
  getServices: (opts?: CallOptions) => request<AdminService[]>("/api/admin/services", opts),

  /** GET /api/admin/services/{id} */
  getService: (id: Id, opts?: CallOptions) => request<AdminService>(`/api/admin/services/${seg(id)}`, opts),

  /** POST /api/admin/services */
  createService: (body: ServiceInput, opts?: CallOptions) =>
    request<AdminService>("/api/admin/services", { ...opts, method: "POST", body }),

  /** PUT /api/admin/services/{id} */
  updateService: (id: Id, body: ServiceInput, opts?: CallOptions) =>
    request<AdminService>(`/api/admin/services/${seg(id)}`, { ...opts, method: "PUT", body }),

  /** GET /api/admin/barbers: all barbers, inactive included, in list order. */
  getAdminBarbers: (opts?: CallOptions) => request<BarberSchedule[]>("/api/admin/barbers", opts),

  /** GET /api/admin/barbers/{id} */
  getBarber: (id: Id, opts?: CallOptions) => request<BarberSchedule>(`/api/admin/barbers/${seg(id)}`, opts),

  /** PUT /api/admin/barbers/{id}. 409 `LEAVE_CLASHES_WITH_BOOKINGS` when new leave hits bookings (`extras.bookings`). */
  updateBarber: (id: Id, body: BarberScheduleInput, opts?: CallOptions) =>
    request<BarberSchedule>(`/api/admin/barbers/${seg(id)}`, { ...opts, method: "PUT", body }),

  /**
   * POST /api/admin/blocks (A7) → 201. 409 `BLOCK_CLASHES_WITH_BOOKINGS` (`extras.bookings`) or
   * `BLOCK_OVERLAPS_BLOCK` (`extras.blocks`).
   */
  createBlock: (body: CreateBlockRequest, opts?: CallOptions) =>
    request<TimeBlock>("/api/admin/blocks", { ...opts, method: "POST", body }),

  /** GET /api/admin/blocks?date&barberId?: the day's blocks, sorted by start. */
  getBlocks: (date: LocalDate, barberId?: Id, opts?: CallOptions) =>
    request<TimeBlock[]>("/api/admin/blocks", { ...opts, query: { date, barberId } }),

  /** DELETE /api/admin/blocks/{id} → 204. */
  deleteBlock: (id: Id, opts?: CallOptions) =>
    request<void>(`/api/admin/blocks/${seg(id)}`, { ...opts, method: "DELETE" }),

  /** GET /api/admin/settings */
  getSettings: (opts?: CallOptions) => request<SalonSettings>("/api/admin/settings", opts),

  /** PUT /api/admin/settings */
  updateSettings: (body: SalonSettings, opts?: CallOptions) =>
    request<SalonSettings>("/api/admin/settings", { ...opts, method: "PUT", body }),

  /** GET /api/admin/reports?period=day|month&date */
  getReports: (query: ReportQuery, opts?: CallOptions) =>
    request<Report>("/api/admin/reports", { ...opts, query: { ...query } }),
};
