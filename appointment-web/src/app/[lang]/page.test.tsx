import { render, screen } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import Home from "./page";

vi.mock("next/navigation", async (importOriginal) => ({
  ...(await importOriginal<typeof import("next/navigation")>()),
  usePathname: () => "/bn",
}));

test("home page renders the salon heading and Bangla copy", async () => {
  render(await Home({ params: Promise.resolve({ lang: "bn" }) } as PageProps<"/[lang]">));
  expect(screen.getByRole("heading", { level: 1 })).toBeInTheDocument();
  expect(screen.getByText("অনলাইন বুকিং শীঘ্রই আসছে।")).toBeInTheDocument();
});

test("home page renders English copy for /en", async () => {
  render(await Home({ params: Promise.resolve({ lang: "en" }) } as PageProps<"/[lang]">));
  expect(screen.getByText("Online booking is coming soon.")).toBeInTheDocument();
});
