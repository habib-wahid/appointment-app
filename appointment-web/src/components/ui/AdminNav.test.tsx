import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { AdminNav } from "./AdminNav";
import { CalendarIcon, ChartIcon, SettingsIcon } from "./icons";

const items = [
  { href: "/en/admin", label: "Today", icon: <CalendarIcon /> },
  { href: "/en/admin/reports", label: "Reports", icon: <ChartIcon /> },
  { href: "/en/admin/settings", label: "Settings", icon: <SettingsIcon /> },
];

test("renders a labelled nav with one link per item", () => {
  render(<AdminNav items={items} currentHref="/en/admin" label="Owner menu" />);
  const nav = screen.getByRole("navigation", { name: "Owner menu" });
  expect(nav).toBeInTheDocument();
  expect(screen.getAllByRole("link")).toHaveLength(3);
  expect(screen.getByRole("link", { name: "Reports" })).toHaveAttribute("href", "/en/admin/reports");
});

test("marks only the current page with aria-current", () => {
  render(<AdminNav items={items} currentHref="/en/admin/reports" label="Owner menu" />);
  expect(screen.getByRole("link", { name: "Reports" })).toHaveAttribute("aria-current", "page");
  expect(screen.getByRole("link", { name: "Today" })).not.toHaveAttribute("aria-current");
  expect(screen.getByRole("link", { name: "Settings" })).not.toHaveAttribute("aria-current");
});

test("prefix items stay current on their sub-pages", () => {
  const withMatch = items.map((i) => (i.label === "Settings" ? { ...i, match: "prefix" as const } : i));
  render(<AdminNav items={withMatch} currentHref="/en/admin/settings/hours" label="Owner menu" />);
  expect(screen.getByRole("link", { name: "Settings" })).toHaveAttribute("aria-current", "page");
  expect(screen.getByRole("link", { name: "Today" })).not.toHaveAttribute("aria-current");
});
