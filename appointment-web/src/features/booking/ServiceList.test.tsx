import { render, screen, within } from "@testing-library/react";
import { afterEach, beforeEach, expect, test, vi } from "vitest";
import bn from "@/i18n/dictionaries/bn.json";
import en from "@/i18n/dictionaries/en.json";
import { jsonResponse, problemResponse, services } from "@/lib/api/fixtures";
import { ServiceList } from "./ServiceList";

vi.mock("next/cache", () => ({ cacheLife: vi.fn(), cacheTag: vi.fn() }));
vi.mock("next/navigation", async (importOriginal) => ({
  ...(await importOriginal<typeof import("next/navigation")>()),
  useRouter: () => ({ refresh: vi.fn() }),
}));

const fetchMock = vi.fn<typeof fetch>();
vi.spyOn(console, "error").mockImplementation(() => {});

beforeEach(() => {
  vi.stubGlobal("fetch", fetchMock);
});
afterEach(() => {
  vi.unstubAllGlobals();
  fetchMock.mockReset();
});

async function renderList(lang: "bn" | "en", query: Record<string, string | string[]> = {}) {
  const dict = lang === "bn" ? bn.chooseService : en.chooseService;
  const heading = lang === "bn" ? bn.chooseService.title : en.chooseService.title;
  render(
    <>
      <h1 id="choose-service-title">{heading}</h1>
      {await ServiceList({ lang, dict, headingId: "choose-service-title", searchParams: Promise.resolve(query) })}
    </>,
  );
}

test("C1: lists every active service in English with duration and formatted price", async () => {
  fetchMock.mockResolvedValue(jsonResponse(services));
  await renderList("en");

  expect(String(fetchMock.mock.calls[0]?.[0])).toMatch(/\/api\/public\/services$/);
  const group = screen.getByRole("group", { name: "Choose a service" });
  const options = within(group).getAllByRole("button");
  expect(options).toHaveLength(services.length);
  expect(options[0]).toHaveAccessibleName("Haircut 30 min ৳300");
  expect(within(group).getByRole("button", { name: /Haircut \+ beard/ })).toHaveTextContent("45 min");
  expect(within(group).getByRole("button", { name: /Facial/ })).toHaveTextContent("৳500");
});

test("C1: lists the services in Bangla with Bangla digits", async () => {
  fetchMock.mockResolvedValue(jsonResponse(services));
  await renderList("bn");

  const group = screen.getByRole("group", { name: "সার্ভিস বেছে নিন" });
  expect(within(group).getByRole("button", { name: "চুল কাটা ৩০ মিনিট ৳৩০০" })).toBeInTheDocument();
  expect(within(group).getByRole("button", { name: /দাড়ি ছাঁটা/ })).toHaveTextContent("৳১৫০");
  expect(screen.getByRole("button", { name: "এগিয়ে যান" })).toBeDisabled();
});

test("C1: a ?service= id from the URL starts selected; an unknown id is ignored", async () => {
  fetchMock.mockResolvedValue(jsonResponse(services));
  await renderList("en", { service: "svc-haircut-beard" });
  expect(screen.getByRole("button", { name: /Haircut \+ beard/ })).toHaveAttribute("aria-pressed", "true");
  expect(screen.getByRole("link", { name: "Continue" })).toHaveAttribute(
    "href",
    "/en/book/time?service=svc-haircut-beard",
  );
});

test("C1: an unknown ?service= id leaves nothing selected", async () => {
  fetchMock.mockResolvedValue(jsonResponse(services));
  await renderList("en", { service: "svc-retired" });
  expect(screen.queryByRole("button", { pressed: true })).not.toBeInTheDocument();
  expect(screen.getByRole("button", { name: "Continue" })).toBeDisabled();
});

test("C1: an empty catalogue shows the no-services message and no Continue", async () => {
  fetchMock.mockResolvedValue(jsonResponse([]));
  await renderList("en");
  expect(screen.getByText("No services to book right now")).toBeInTheDocument();
  expect(screen.queryByRole("button", { name: "Continue" })).not.toBeInTheDocument();
});

test("C1: an API error shows a translated, retryable message", async () => {
  fetchMock.mockResolvedValue(problemResponse({ status: 503, title: "Service Unavailable" }));
  await renderList("bn");
  const alert = screen.getByRole("alert");
  expect(alert).toHaveTextContent("সার্ভিসগুলো লোড করা যায়নি");
  expect(alert).toHaveTextContent("আমাদের দিক থেকে একটা সমস্যা হয়েছে। আবার চেষ্টা করুন।");
  expect(screen.getByRole("button", { name: "আবার চেষ্টা করুন" })).toBeEnabled();
});

test("C1: an unreachable API (server-side network failure) shows the same retryable message", async () => {
  fetchMock.mockRejectedValue(new TypeError("fetch failed"));
  await renderList("en");
  expect(screen.getByRole("alert")).toHaveTextContent("Something went wrong on our side. Please try again.");
  expect(screen.getByRole("button", { name: "Try again" })).toBeInTheDocument();
});
