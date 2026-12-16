import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { problemResponse, unauthenticatedProblem } from "@/lib/api/fixtures";
import { LogoutButton } from "./LogoutButton";

const router = vi.hoisted(() => ({ replace: vi.fn(), refresh: vi.fn() }));
vi.mock("next/navigation", () => ({ useRouter: () => router }));

const fetchMock = vi.fn<typeof fetch>();
const labels = { logout: "Log out", loggingOut: "Logging out…", logoutFailed: "Could not log out." };

beforeEach(() => {
  fetchMock.mockReset();
  router.replace.mockReset();
  vi.stubGlobal("fetch", fetchMock);
  document.cookie = "XSRF-TOKEN=t1; path=/";
});

afterEach(() => {
  vi.unstubAllGlobals();
  document.cookie = "XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/";
});

describe("LogoutButton (A8)", () => {
  it("ends the session with the CSRF header, then opens the login page", async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }));
    render(<LogoutButton lang="en" labels={labels} />);
    await userEvent.click(screen.getByRole("button", { name: "Log out" }));

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/en/admin/login"));
    const [url, init] = fetchMock.mock.lastCall ?? [];
    expect(String(url)).toBe("/api/admin/session");
    expect(init?.method).toBe("DELETE");
    expect((init?.headers as Record<string, string>)["X-XSRF-TOKEN"]).toBe("t1");
  });

  it("still opens the login page when the session had already ended (401)", async () => {
    fetchMock.mockResolvedValue(problemResponse(unauthenticatedProblem));
    render(<LogoutButton lang="bn" labels={labels} />);
    await userEvent.click(screen.getByRole("button", { name: "Log out" }));
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/bn/admin/login"));
  });

  it("stays and explains when logout fails", async () => {
    fetchMock.mockRejectedValue(new TypeError("Failed to fetch"));
    render(<LogoutButton lang="en" labels={labels} />);
    await userEvent.click(screen.getByRole("button", { name: "Log out" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("Could not log out.");
    expect(router.replace).not.toHaveBeenCalled();
  });
});
