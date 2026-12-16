import { render, screen } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import { adminSession } from "@/lib/api/fixtures";
import AdminHome from "./page";

const guard = vi.hoisted(() => ({ requireOwnerSession: vi.fn() }));
vi.mock("@/features/admin-auth/session", () => guard);
vi.mock("next/navigation", async (importOriginal) => ({
  ...(await importOriginal<typeof import("next/navigation")>()),
  useRouter: () => ({ replace: vi.fn(), refresh: vi.fn() }),
}));

test("admin home checks the session for its own path, then shows the owner menu and logout (A8)", async () => {
  guard.requireOwnerSession.mockResolvedValue(adminSession);
  render(await AdminHome({ params: Promise.resolve({ lang: "en" }) } as PageProps<"/[lang]/admin">));

  expect(guard.requireOwnerSession).toHaveBeenCalledWith("en", "/en/admin");
  expect(screen.getByRole("heading", { level: 1, name: "Today" })).toBeInTheDocument();
  expect(screen.getByText("Logged in as 01711111111")).toBeInTheDocument();
  expect(screen.getByRole("button", { name: "Log out" })).toBeInTheDocument();
  expect(screen.getByRole("link", { name: "Today" })).toHaveAttribute("aria-current", "page");
});

test("admin home renders nothing of its own when the guard redirects", async () => {
  guard.requireOwnerSession.mockRejectedValue(new Error("NEXT_REDIRECT"));
  await expect(
    AdminHome({ params: Promise.resolve({ lang: "bn" }) } as PageProps<"/[lang]/admin">),
  ).rejects.toThrow("NEXT_REDIRECT");
});
