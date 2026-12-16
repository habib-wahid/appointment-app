import { describe, expect, test } from "vitest";
import { formatDate, formatNumber, formatPrice, formatTime } from "./format";

// 08:30 UTC is 14:30 in Asia/Dhaka (UTC+6, no daylight saving).
const afternoon = "2026-12-17T08:30:00Z";
// 20:15 UTC on the 17th is 02:15 on the 18th in Dhaka: the date must follow Dhaka, not UTC.
const afterMidnightInDhaka = "2026-12-17T20:15:00Z";

describe("formatPrice", () => {
  test("shows taka with Bangla digits for bn", () => {
    expect(formatPrice("400.00", "bn")).toBe("৳৪০০");
    expect(formatPrice(1500, "bn")).toBe("৳১,৫০০");
  });

  test("shows taka with Latin digits for en", () => {
    expect(formatPrice("400.00", "en")).toBe("৳400");
    expect(formatPrice(1500, "en")).toBe("৳1,500");
  });

  test("shows paisa only when present", () => {
    expect(formatPrice("99.50", "en")).toBe("৳99.50");
  });
});

describe("formatTime", () => {
  test("shows the time in Asia/Dhaka", () => {
    expect(formatTime(afternoon, "en")).toMatch(/^2:30\s?PM$/);
  });

  test("uses Bangla digits for bn", () => {
    const time = formatTime(afternoon, "bn");
    expect(time).toContain("২:৩০");
    expect(time).not.toMatch(/[0-9]/);
  });
});

describe("formatDate", () => {
  test("uses the Dhaka calendar day", () => {
    expect(formatDate(afterMidnightInDhaka, "en")).toContain("18");
    expect(formatDate(afterMidnightInDhaka, "bn")).toContain("১৮");
  });

  test("uses Bangla digits for bn and accepts Intl options", () => {
    const date = formatDate(afternoon, "bn", { day: "numeric", month: "long", year: "numeric" });
    expect(date).toContain("১৭");
    expect(date).toContain("২০২৬");
    expect(date).not.toMatch(/[0-9]/);
  });
});

describe("formatNumber", () => {
  test("uses Bangla digits for bn and Latin digits for en", () => {
    expect(formatNumber(5, "bn")).toBe("৫");
    expect(formatNumber(5, "en")).toBe("5");
  });
});
