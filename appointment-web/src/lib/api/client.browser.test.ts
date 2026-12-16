// Runs in jsdom: `window` exists, so the client uses same-origin relative URLs.
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError, CSRF_HEADER, NetworkError, adminApi, buildUrl, publicApi, readCookie } from "./client";
import {
  adminSession,
  badCredentialsProblem,
  bookingCreated,
  haircutAndBeard,
  jsonResponse,
  managedBooking,
  phoneLimitProblem,
  problemResponse,
  rateLimitedProblem,
  services,
  slotTakenProblem,
  today,
  tooLateProblem,
  validationProblem,
} from "./fixtures";

const fetchMock = vi.fn<typeof fetch>();

function lastCall(): { url: string; init: RequestInit; headers: Record<string, string> } {
  const [url, init = {}] = fetchMock.mock.lastCall ?? [];
  return { url: String(url), init, headers: (init.headers ?? {}) as Record<string, string> };
}

function clearCookies() {
  for (const c of document.cookie.split(";")) {
    const name = c.split("=")[0].trim();
    if (name) document.cookie = `${name}=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/`;
  }
}

beforeEach(() => {
  fetchMock.mockReset();
  vi.stubGlobal("fetch", fetchMock);
  vi.stubEnv("API_BASE_URL", "http://api.internal:8080");
});

afterEach(() => {
  vi.unstubAllGlobals();
  vi.unstubAllEnvs();
  clearCookies();
});

describe("URL building in the browser", () => {
  it("uses a relative /api path, never API_BASE_URL", async () => {
    fetchMock.mockResolvedValue(jsonResponse(services));
    await expect(publicApi.getServices()).resolves.toEqual(services);
    expect(lastCall().url).toBe("/api/public/services");
    expect(lastCall().init.credentials).toBe("same-origin");
  });

  it("adds query parameters and skips absent optional ones (BR8: no barberId = any)", () => {
    expect(buildUrl("/api/public/availability", { serviceId: "s1", barberId: undefined, date: "2026-12-14" })).toBe(
      "/api/public/availability?serviceId=s1&date=2026-12-14",
    );
  });

  it("encodes path segments", async () => {
    fetchMock.mockResolvedValue(jsonResponse(managedBooking));
    await publicApi.getBooking("a/b c");
    expect(lastCall().url).toBe("/api/public/bookings/a%2Fb%20c");
  });

  it("sends a JSON body on POST", async () => {
    fetchMock.mockResolvedValue(jsonResponse(bookingCreated, 201));
    const body = {
      serviceId: haircutAndBeard.id,
      start: "2026-12-14T10:30:00Z",
      name: "Arif",
      phone: "+8801712345678",
      locale: "bn" as const,
    };
    await expect(publicApi.createBooking(body)).resolves.toEqual(bookingCreated);
    expect(lastCall().init.method).toBe("POST");
    expect(lastCall().headers["Content-Type"]).toBe("application/json");
    expect(JSON.parse(String(lastCall().init.body))).toEqual(body);
  });

  it("does not set a Cookie header in the browser even if one is passed", async () => {
    fetchMock.mockResolvedValue(jsonResponse({}));
    await adminApi.getToday("2026-12-13", { cookie: "SESSION=abc" });
    expect(lastCall().headers.Cookie).toBeUndefined();
  });
});

describe("CSRF header (ADR 0004)", () => {
  beforeEach(() => {
    document.cookie = "XSRF-TOKEN=tok%2B123; path=/";
  });

  it("is sent on admin writes, from the XSRF-TOKEN cookie", async () => {
    fetchMock.mockResolvedValue(jsonResponse({ ...today.barbers[1].entries[1], status: "ARRIVED" }));
    await adminApi.changeStatus("apt-1130", "ARRIVED");
    expect(lastCall().url).toBe("/api/admin/appointments/apt-1130/status");
    expect(JSON.parse(String(lastCall().init.body))).toEqual({ status: "ARRIVED" });
    expect(lastCall().headers[CSRF_HEADER]).toBe("tok+123");

    fetchMock.mockResolvedValue(new Response(null, { status: 204 }));
    await expect(adminApi.logout()).resolves.toBeUndefined();
    expect(lastCall().init.method).toBe("DELETE");
    expect(lastCall().headers[CSRF_HEADER]).toBe("tok+123");
  });

  it("is sent on admin PUT", async () => {
    fetchMock.mockResolvedValue(jsonResponse({}));
    await adminApi.updateService("svc-1", { name: { bn: "x", en: "x" }, price: "1.00", durationMin: 10, active: true });
    expect(lastCall().headers[CSRF_HEADER]).toBe("tok+123");
  });

  it("is not sent on admin GETs", async () => {
    fetchMock.mockResolvedValue(jsonResponse({}));
    await adminApi.getSettings();
    expect(lastCall().headers[CSRF_HEADER]).toBeUndefined();
  });

  it("is not sent on public writes", async () => {
    fetchMock.mockResolvedValue(jsonResponse(managedBooking));
    await publicApi.cancelBooking("mt_1");
    expect(lastCall().headers[CSRF_HEADER]).toBeUndefined();
  });

  it("is omitted when there is no XSRF-TOKEN cookie", async () => {
    clearCookies();
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }));
    await adminApi.logout();
    expect(lastCall().headers[CSRF_HEADER]).toBeUndefined();
  });
});

describe("ProblemDetail parsing", () => {
  it("turns a 409 BR1 problem into an ApiError with alternatives", async () => {
    fetchMock.mockResolvedValue(problemResponse(slotTakenProblem));
    const error = await publicApi.createBooking({} as never).catch((e: unknown) => e);
    expect(error).toBeInstanceOf(ApiError);
    const apiError = error as ApiError;
    expect(apiError.status).toBe(409);
    expect(apiError.rule).toBe("BR1");
    expect(apiError.detail).toBe(slotTakenProblem.detail);
    expect(apiError.extras.alternatives).toEqual(slotTakenProblem.alternatives);
    expect(apiError.extras).not.toHaveProperty("status");
    expect(apiError.problem).toEqual(slotTakenProblem);
  });

  it("keeps BR10's upcoming bookings", async () => {
    fetchMock.mockResolvedValue(problemResponse(phoneLimitProblem));
    const error = (await publicApi.createBooking({} as never).catch((e: unknown) => e)) as ApiError;
    expect(error.rule).toBe("BR10");
    expect(error.extras.upcomingBookings).toHaveLength(2);
  });

  it("reads BR7 on cancel", async () => {
    fetchMock.mockResolvedValue(problemResponse(tooLateProblem));
    const error = (await publicApi.cancelBooking("mt_1").catch((e: unknown) => e)) as ApiError;
    expect(error.status).toBe(422);
    expect(error.rule).toBe("BR7");
    expect(error.extras.changeCutoff).toBe(tooLateProblem.changeCutoff);
  });

  it("keeps the field errors of a 400 VALIDATION_FAILED problem", async () => {
    fetchMock.mockResolvedValue(problemResponse(validationProblem));
    const error = (await publicApi.createBooking({} as never).catch((e: unknown) => e)) as ApiError;
    expect(error.status).toBe(400);
    expect(error.code).toBe("VALIDATION_FAILED");
    expect(error.rule).toBeUndefined();
    expect(error.extras.errors).toEqual(validationProblem.errors);
  });

  it("falls back to the HTTP status when the body is not JSON", async () => {
    fetchMock.mockResolvedValue(
      new Response("<html>Bad gateway</html>", { status: 502, statusText: "Bad Gateway", headers: { "Content-Type": "text/html" } }),
    );
    const error = (await publicApi.getServices().catch((e: unknown) => e)) as ApiError;
    expect(error).toBeInstanceOf(ApiError);
    expect(error.status).toBe(502);
    expect(error.rule).toBeUndefined();
  });

  it("falls back when a problem+json body is malformed", async () => {
    fetchMock.mockResolvedValue(new Response("{oops", { status: 500, headers: { "Content-Type": "application/problem+json" } }));
    const error = (await publicApi.getServices().catch((e: unknown) => e)) as ApiError;
    expect(error.status).toBe(500);
  });
});

describe("network failure", () => {
  it("wraps a fetch rejection in NetworkError", async () => {
    fetchMock.mockRejectedValue(new TypeError("Failed to fetch"));
    const error = await publicApi.getServices().catch((e: unknown) => e);
    expect(error).toBeInstanceOf(NetworkError);
    expect((error as NetworkError).cause).toBeInstanceOf(TypeError);
    expect((error as NetworkError).onServer).toBe(false);
  });

  it("lets an abort through unchanged", async () => {
    const abort = new DOMException("aborted", "AbortError");
    fetchMock.mockRejectedValue(abort);
    await expect(publicApi.getServices()).rejects.toBe(abort);
  });
});

describe("readCookie", () => {
  it("finds a cookie among others and decodes it", () => {
    expect(readCookie("a=1; XSRF-TOKEN=x%3Dy; b=2", "XSRF-TOKEN")).toBe("x=y");
    expect(readCookie("MY-XSRF-TOKEN=no", "XSRF-TOKEN")).toBeUndefined();
    expect(readCookie(undefined, "XSRF-TOKEN")).toBeUndefined();
  });
});

describe("owner session (A8, ADR 0004)", () => {
  it("login posts the credentials and returns the owner's phone", async () => {
    fetchMock.mockResolvedValue(jsonResponse(adminSession));
    const body = { phone: "+8801711111111", password: "secret", rememberMe: true };
    await expect(adminApi.login(body)).resolves.toEqual(adminSession);
    expect(lastCall().url).toBe("/api/admin/session");
    expect(lastCall().init.method).toBe("POST");
    expect(JSON.parse(String(lastCall().init.body))).toEqual(body);
  });

  it("login surfaces 401 BAD_CREDENTIALS and 429 TOO_MANY_ATTEMPTS with retryAfterSeconds", async () => {
    fetchMock.mockResolvedValueOnce(problemResponse(badCredentialsProblem));
    await expect(adminApi.login({ phone: "1", password: "x", rememberMe: false })).rejects.toMatchObject({
      status: 401,
      code: "BAD_CREDENTIALS",
    });
    fetchMock.mockResolvedValueOnce(problemResponse(rateLimitedProblem));
    const error = await adminApi.login({ phone: "1", password: "x", rememberMe: false }).catch((e: unknown) => e);
    expect(error).toBeInstanceOf(ApiError);
    expect((error as ApiError).extras.retryAfterSeconds).toBe(300);
  });

  it("getSession reads GET /api/admin/session", async () => {
    fetchMock.mockResolvedValue(jsonResponse(adminSession));
    await expect(adminApi.getSession()).resolves.toEqual(adminSession);
    expect(lastCall().url).toBe("/api/admin/session");
    expect(lastCall().init.method).toBe("GET");
  });
});

describe("CSRF retry after a remember-me return (ADR 0004)", () => {
  const csrfProblem = { title: "Forbidden", status: 403, code: "CSRF_TOKEN_INVALID" };

  it("retries an admin write once when the 403 response has set the XSRF-TOKEN cookie", async () => {
    fetchMock.mockImplementationOnce(async () => {
      document.cookie = "XSRF-TOKEN=fresh; path=/"; // what the 403's Set-Cookie does
      return problemResponse(csrfProblem);
    });
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 204 }));

    await expect(adminApi.logout()).resolves.toBeUndefined();
    expect(fetchMock).toHaveBeenCalledTimes(2);
    expect(lastCall().headers[CSRF_HEADER]).toBe("fresh");
  });

  it("does not retry when there is still no token, or more than once", async () => {
    fetchMock.mockImplementation(async () => problemResponse(csrfProblem));
    await expect(adminApi.logout()).rejects.toMatchObject({ status: 403 });
    expect(fetchMock).toHaveBeenCalledTimes(1);

    fetchMock.mockClear();
    document.cookie = "XSRF-TOKEN=stale; path=/";
    await expect(adminApi.logout()).rejects.toMatchObject({ status: 403 });
    expect(fetchMock).toHaveBeenCalledTimes(2);
  });
});
