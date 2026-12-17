import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, expect, test, vi } from "vitest";
import { ServicePicker, type ServicePickerOption } from "./ServicePicker";

const options: ServicePickerOption[] = [
  { id: "svc-haircut", name: "Haircut", duration: "30 min", price: "৳300" },
  { id: "svc-haircut-beard", name: "Haircut + beard", duration: "45 min", price: "৳400" },
];
const labels = { continue: "Continue", noneSelected: "No service chosen yet" };

afterEach(() => {
  vi.restoreAllMocks();
});

test("C1: nothing is chosen at first, so Continue is disabled", () => {
  render(<ServicePicker headingId="h" lang="en" options={options} labels={labels} />);
  for (const button of screen.getAllByRole("button", { pressed: false })) expect(button).toBeEnabled();
  expect(screen.getByRole("button", { name: "Continue" })).toBeDisabled();
  expect(screen.queryByRole("link", { name: "Continue" })).not.toBeInTheDocument();
  expect(screen.getByText("No service chosen yet")).toBeInTheDocument();
});

test("C1: choosing a service marks it pressed, writes ?service= and points Continue at /book/time", async () => {
  const replaceState = vi.spyOn(window.history, "replaceState");
  const user = userEvent.setup();
  render(<ServicePicker headingId="h" lang="en" options={options} labels={labels} />);

  await user.click(screen.getByRole("button", { name: /Haircut \+ beard/ }));

  expect(screen.getByRole("button", { name: /Haircut \+ beard/ })).toHaveAttribute("aria-pressed", "true");
  expect(screen.getByRole("button", { name: /^Haircut 30 min/ })).toHaveAttribute("aria-pressed", "false");
  expect(replaceState).toHaveBeenLastCalledWith(null, "", "?service=svc-haircut-beard");
  expect(screen.getByRole("link", { name: "Continue" })).toHaveAttribute(
    "href",
    "/en/book/time?service=svc-haircut-beard",
  );
  const summary = screen.getByRole("status");
  expect(within(summary).getByText("Haircut + beard")).toBeInTheDocument();
  expect(within(summary).getByText("45 min · ৳400")).toBeInTheDocument();
});

test("C1: only one service at a time (the design says 'Pick one')", async () => {
  const user = userEvent.setup();
  render(<ServicePicker headingId="h" lang="bn" options={options} labels={labels} initialServiceId="svc-haircut" />);
  expect(screen.getByRole("link", { name: "Continue" })).toHaveAttribute("href", "/bn/book/time?service=svc-haircut");

  await user.click(screen.getByRole("button", { name: /Haircut \+ beard/ }));

  expect(screen.getAllByRole("button", { pressed: true })).toHaveLength(1);
  expect(screen.getByRole("link", { name: "Continue" })).toHaveAttribute(
    "href",
    "/bn/book/time?service=svc-haircut-beard",
  );
});
