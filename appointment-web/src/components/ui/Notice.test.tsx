import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { Notice, type NoticeTone } from "./Notice";

const tones: Array<[NoticeTone, string]> = [
  ["soft", "bg-soft"],
  ["success", "bg-success-soft"],
  ["warning", "bg-gold-soft"],
  ["danger", "bg-danger-soft"],
];

test.each(tones)("%s tone renders its text with a hidden icon", (tone, bg) => {
  const { container } = render(<Notice tone={tone}>Free to cancel up to 1 hour before.</Notice>);
  const text = screen.getByText("Free to cancel up to 1 hour before.");
  const box = container.firstElementChild as HTMLElement;
  expect(box).toHaveClass(bg);
  expect(box).toContainElement(text);
  const svg = box.querySelector("svg");
  expect(svg).toHaveAttribute("aria-hidden", "true");
});

test("role and title are passed through so the notice can be announced", () => {
  render(
    <Notice tone="danger" role="alert" title="Booking limit reached">
      This number already has 2 upcoming bookings.
    </Notice>,
  );
  const alert = screen.getByRole("alert");
  expect(alert).toHaveTextContent("Booking limit reached");
  expect(alert).toHaveTextContent("This number already has 2 upcoming bookings.");
});
