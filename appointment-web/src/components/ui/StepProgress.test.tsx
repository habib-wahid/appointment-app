import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { StepProgress } from "./StepProgress";

test("fills bars up to the current step and shows the label", () => {
  const { container } = render(<StepProgress total={3} current={2} label="Step 2 of 3 · Barber and time" />);
  expect(screen.getByText("Step 2 of 3 · Barber and time")).toBeInTheDocument();
  const bars = container.querySelectorAll("[data-filled]");
  expect(bars).toHaveLength(3);
  expect(Array.from(bars, (b) => b.getAttribute("data-filled"))).toEqual(["true", "true", "false"]);
  expect(bars[0].parentElement).toHaveAttribute("aria-hidden", "true");
});
