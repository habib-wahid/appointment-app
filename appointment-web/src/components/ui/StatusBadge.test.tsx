import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { StatusBadge, type AppointmentStatus } from "./StatusBadge";

const cases: Array<[AppointmentStatus, string, string[]]> = [
  ["booked", "Booked", ["bg-info-soft", "text-info-ink"]],
  ["arrived", "Arrived", ["bg-gold-soft", "text-gold-ink"]],
  ["completed", "Completed", ["bg-success-soft", "text-success-ink"]],
  ["noShow", "No-show", ["bg-danger-soft", "text-danger-ink"]],
  ["cancelled", "Cancelled", ["bg-neutral-chip", "text-body"]],
];

test.each(cases)("%s shows the given label in its design colours", (status, label, classes) => {
  render(<StatusBadge status={status} label={label} />);
  expect(screen.getByText(label)).toHaveClass(...classes);
});

test("label comes from props, so Bangla text renders as given", () => {
  render(<StatusBadge status="booked" label="বুক করা" />);
  expect(screen.getByText("বুক করা")).toBeInTheDocument();
});
