// @vitest-environment node
// Runs like a Server Component: no `window`, cookies come from next/headers.
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { adminSession, jsonResponse, problemResponse, unauthenticatedProblem } from "@/lib/api/fixtures";
import { requireOwnerSession } from "./session";

const incoming = vi.hoisted(() => ({ cookie: null as string | null }));
vi.mock("next/headers", () => ({
  headers: async () => new Headers(incoming.cookie ? { cookie: incoming.cookie } : {}),
}));

class RedirectSignal extends Error {
  constructor(readonly url: string) {
    super(`NEXT_REDIRECT ${url}`);
  }
}
vi.mock("next/navigation", () => ({
  redirect: (url: string) => {
    throw new RedirectSignal(url);
  },
}));

const fetchMock = vi.fn<typeof fetch>();

beforeEach(() => {
  fetchMock.mockReset();
  vi.stubGlobal("fetch", fetchMock);
  vi.stubEnv("API_BASE_URL", "http://api");
  incoming.cookie = null;
});

afterEach(() => {
  vi.unstubAllGlobals();
  vi.unstubAllEnvs();
});

describe("requireOwnerSession (A8 admin guard)", () => {
  it("returns the owner when GET /api/admin/session answers 200, forwarding the browser's cookies", async () => {
    incoming.cookie = "JSESSIONID=s1; XSRF-TOKEN=t1";
    fetchMock.mockResolvedValue(jsonResponse(adminSession));

    await expect(requireOwnerSession("bn", "/bn/admin")).resolves.toEqual(adminSession);

    const [url, init] = fetchMock.mock.lastCall ?? [];
    expect(String(url)).toBe("http://api/api/admin/session");
    expect((init?.headers as Record<string, string>).Cookie).toBe("JSESSIONID=s1; XSRF-TOKEN=t1");
  });

  it("redirects to the login page with next= on 401 UNAUTHENTICATED", async () => {
    fetchMock.mockResolvedValue(problemResponse(unauthenticatedProblem));

    const error = await requireOwnerSession("en", "/en/admin/reports").catch((e: unknown) => e);

    expect(error).toBeInstanceOf(RedirectSignal);
    expect((error as RedirectSignal).url).toBe("/en/admin/login?next=%2Fen%2Fadmin%2Freports");
  });

  it("does not hide other failures behind the login page", async () => {
    fetchMock.mockResolvedValue(problemResponse({ status: 500, title: "Internal Server Error", code: "INTERNAL_ERROR" }));
    await expect(requireOwnerSession("bn", "/bn/admin")).rejects.toMatchObject({ status: 500 });

    fetchMock.mockRejectedValue(new TypeError("fetch failed"));
    await expect(requireOwnerSession("bn", "/bn/admin")).rejects.toMatchObject({ name: "NetworkError" });
  });
});
