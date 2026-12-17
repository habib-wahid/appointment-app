import { render, screen } from "@testing-library/react";
import { expect, test, vi } from "vitest";
import Home from "./page";

vi.mock("next/navigation", async (importOriginal) => ({
  ...(await importOriginal<typeof import("next/navigation")>()),
  usePathname: () => "/bn",
}));
// The list is an async Server Component (tested in ServiceList.test.tsx); stub it here.
vi.mock("@/features/booking/ServiceList", () => ({
  ServiceList: () => <p>service list</p>,
}));

function props(lang: string, service?: string) {
  return {
    params: Promise.resolve({ lang }),
    searchParams: Promise.resolve(service ? { service } : {}),
  } as PageProps<"/[lang]">;
}

test("C1: the customer home is step 1 of booking, in Bangla by default", async () => {
  render(await Home(props("bn")));
  expect(screen.getByRole("heading", { level: 1, name: "সার্ভিস বেছে নিন" })).toBeInTheDocument();
  expect(screen.getByText("ধাপ ১/৩ · সার্ভিস")).toBeInTheDocument();
  expect(screen.getByText("আপনার ভিজিট বুক করুন")).toBeInTheDocument();
  expect(screen.getByRole("navigation", { name: "ভাষা" })).toBeInTheDocument();
});

test("C1: the customer home renders English for /en", async () => {
  render(await Home(props("en")));
  expect(screen.getByRole("heading", { level: 1, name: "Choose a service" })).toBeInTheDocument();
  expect(screen.getByText("Step 1 of 3 · Service")).toBeInTheDocument();
  expect(screen.getByText("Pick one. You can add more at the counter.")).toBeInTheDocument();
});
