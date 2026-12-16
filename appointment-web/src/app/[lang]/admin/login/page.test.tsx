import { render, screen } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import LoginPage from "./page";

vi.mock("next/navigation", async (importOriginal) => ({
  ...(await importOriginal<typeof import("next/navigation")>()),
  useRouter: () => ({ replace: vi.fn(), refresh: vi.fn() }),
}));

test("login page shows the Bangla heading and form by default locale (A8)", async () => {
  render(await LoginPage({ params: Promise.resolve({ lang: "bn" }) } as PageProps<"/[lang]/admin/login">));
  expect(screen.getByRole("heading", { level: 1, name: "মালিক লগইন" })).toBeInTheDocument();
  expect(screen.getByLabelText("পাসওয়ার্ড")).toBeInTheDocument();
});

test("login page shows English copy for /en", async () => {
  render(await LoginPage({ params: Promise.resolve({ lang: "en" }) } as PageProps<"/[lang]/admin/login">));
  expect(screen.getByRole("heading", { level: 1, name: "Owner login" })).toBeInTheDocument();
  expect(screen.getByText(/Forgot your password\?/)).toBeInTheDocument();
});
