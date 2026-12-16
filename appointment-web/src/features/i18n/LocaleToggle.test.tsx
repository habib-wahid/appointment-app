import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { LocaleToggle, pathForLocale } from "./LocaleToggle";

const navigation = vi.hoisted(() => ({ pathname: "/bn" }));

vi.mock("next/navigation", async (importOriginal) => ({
  ...(await importOriginal<typeof import("next/navigation")>()),
  usePathname: () => navigation.pathname,
}));

const labels = { label: "ভাষা", en: "EN", enName: "ইংরেজি", bn: "বাংলা" };

beforeEach(() => {
  document.cookie = "NEXT_LOCALE=; path=/; max-age=0";
});

afterEach(() => {
  navigation.pathname = "/bn";
});

describe("LocaleToggle", () => {
  test("links to the same path in each locale", () => {
    navigation.pathname = "/bn/book/time";
    render(<LocaleToggle locale="bn" labels={labels} />);

    expect(screen.getByRole("link", { name: /^EN/ })).toHaveAttribute("href", "/en/book/time");
    expect(screen.getByRole("link", { name: "বাংলা" })).toHaveAttribute("href", "/bn/book/time");
  });

  test("marks only the active locale as current", () => {
    render(<LocaleToggle locale="bn" labels={labels} />);

    expect(screen.getByRole("link", { name: "বাংলা" })).toHaveAttribute("aria-current", "true");
    expect(screen.getByRole("link", { name: /^EN/ })).not.toHaveAttribute("aria-current");
  });

  test("gives the EN link its full language name", () => {
    render(<LocaleToggle locale="bn" labels={labels} />);
    expect(screen.getByRole("link", { name: "EN, ইংরেজি" })).toBeInTheDocument();
  });

  test("is a labelled navigation landmark", () => {
    render(<LocaleToggle locale="en" labels={{ ...labels, label: "Language" }} />);
    expect(screen.getByRole("navigation", { name: "Language" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /^EN/ })).toHaveAttribute("aria-current", "true");
  });

  test("remembers the chosen locale in the NEXT_LOCALE cookie", async () => {
    render(<LocaleToggle locale="bn" labels={labels} />);
    const english = screen.getByRole("link", { name: /^EN/ });
    // Stop jsdom from attempting the navigation; the cookie is set before it would happen.
    english.addEventListener("click", (event) => event.preventDefault());

    await userEvent.click(english);

    expect(document.cookie).toContain("NEXT_LOCALE=en");
  });
});

describe("pathForLocale", () => {
  test("swaps only the leading locale segment", () => {
    expect(pathForLocale("/bn", "en")).toBe("/en");
    expect(pathForLocale("/en/admin/bn", "bn")).toBe("/bn/admin/bn");
  });

  test("adds a locale to a path without one", () => {
    expect(pathForLocale("/", "en")).toBe("/en");
    expect(pathForLocale("/book", "bn")).toBe("/bn/book");
  });
});
