// @vitest-environment node
// No `window`: the client behaves as in a Server Component or Server Function.
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { CSRF_HEADER, DEFAULT_API_BASE_URL, NetworkError, adminApi, buildUrl, publicApi } from "./client";
import { forwardedCookies } from "./server";
import { jsonResponse, services, today } from "./fixtures";

const incoming = vi.hoisted(() => ({ cookie: null as string | null }));
vi.mock("next/headers", () => ({
  headers: async () => new Headers(incoming.cookie ? { cookie: incoming.cookie } : {}),
}));

const fetchMock = vi.fn<typeof fetch>();

function lastCall() {
  const [url, init = {}] = fetchMock.mock.lastCall ?? [];
  return { url: String(url), init, headers: (init.headers ?? {}) as Record<string, string> };
}

beforeEach(() => {
  fetchMock.mockReset();
  vi.stubGlobal("fetch", fetchMock);
});

afterEach(() => {
  vi.unstubAllGlobals();
  vi.unstubAllEnvs();
});

describe("URL building on the server", () => {
  it("calls API_BASE_URL directly", async () => {
    vi.stubEnv("API_BASE_URL", "http://api.internal:8080/");
    fetchMock.mockResolvedValue(jsonResponse(services));
    await publicApi.getServices();
    expect(lastCall().url).toBe("http://api.internal:8080/api/public/services");
  });

  it("falls back to the same default as next.config.ts when API_BASE_URL is unset", () => {
    vi.stubEnv("API_BASE_URL", undefined);
    expect(buildUrl("/api/public/salon")).toBe(`${DEFAULT_API_BASE_URL}/api/public/salon`);
  });

  it("builds query strings", () => {
    vi.stubEnv("API_BASE_URL", "http://api");
    expect(buildUrl("/api/admin/reports", { period: "month", date: "2026-12-01" })).toBe(
      "http://api/api/admin/reports?period=month&date=2026-12-01",
    );
  });
});

describe("cookie forwarding on the server", () => {
  beforeEach(() => vi.stubEnv("API_BASE_URL", "http://api"));

  it("forwards the incoming Cookie header on admin reads, without a CSRF header", async () => {
    fetchMock.mockResolvedValue(jsonResponse(today));
    await expect(adminApi.getToday("2026-12-13", { cookie: "JSESSIONID=s1; XSRF-TOKEN=t1" })).resolves.toEqual(today);
    expect(lastCall().url).toBe("http://api/api/admin/today?date=2026-12-13");
    expect(lastCall().headers.Cookie).toBe("JSESSIONID=s1; XSRF-TOKEN=t1");
    expect(lastCall().headers[CSRF_HEADER]).toBeUndefined();
  });

  it("takes the CSRF token from the forwarded cookies on admin writes", async () => {
    fetchMock.mockResolvedValue(jsonResponse({}));
    await adminApi.createBlock(
      { barberId: "brb-rahim", start: "2026-12-13T07:00:00Z", end: "2026-12-13T07:30:00Z", reason: "Lunch" },
      { cookie: "JSESSIONID=s1; XSRF-TOKEN=t1" },
    );
    expect(lastCall().headers[CSRF_HEADER]).toBe("t1");
    expect(lastCall().headers.Cookie).toBe("JSESSIONID=s1; XSRF-TOKEN=t1");
  });

  it("sends no Cookie header when none is given", async () => {
    fetchMock.mockResolvedValue(jsonResponse(services));
    await publicApi.getServices();
    expect(lastCall().headers.Cookie).toBeUndefined();
  });
});

describe("forwardedCookies", () => {
  it("returns the incoming Cookie header unchanged", async () => {
    incoming.cookie = "JSESSIONID=s1; remember-me=YWJj%3D; XSRF-TOKEN=t1";
    await expect(forwardedCookies()).resolves.toBe("JSESSIONID=s1; remember-me=YWJj%3D; XSRF-TOKEN=t1");
  });

  it("returns undefined when the request has no cookies", async () => {
    incoming.cookie = null;
    await expect(forwardedCookies()).resolves.toBeUndefined();
  });
});

describe("network failure on the server", () => {
  it("marks the NetworkError as server-side", async () => {
    vi.stubEnv("API_BASE_URL", "http://api");
    fetchMock.mockRejectedValue(new TypeError("fetch failed"));
    const error = await publicApi.getServices().catch((e: unknown) => e);
    expect(error).toBeInstanceOf(NetworkError);
    expect((error as NetworkError).onServer).toBe(true);
  });
});

describe("admin session guard call on the server (A8)", () => {
  it("getSession forwards the browser's cookies to GET /api/admin/session", async () => {
    vi.stubEnv("API_BASE_URL", "http://api");
    fetchMock.mockResolvedValue(jsonResponse({ phone: "01711111111" }));
    await expect(adminApi.getSession({ cookie: "JSESSIONID=s1" })).resolves.toEqual({ phone: "01711111111" });
    expect(lastCall().url).toBe("http://api/api/admin/session");
    expect(lastCall().headers.Cookie).toBe("JSESSIONID=s1");
  });
});
