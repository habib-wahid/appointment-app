import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, test, vi } from "vitest";
import { ChoiceChip } from "./ChoiceChip";

describe("ChoiceChip", () => {
  test("exposes the selected state with aria-pressed", () => {
    render(
      <>
        <ChoiceChip label="4:30" selected />
        <ChoiceChip label="5:00" />
      </>,
    );
    expect(screen.getByRole("button", { name: "4:30" })).toHaveAttribute("aria-pressed", "true");
    expect(screen.getByRole("button", { name: "5:00" })).toHaveAttribute("aria-pressed", "false");
  });

  test("calls onClick when an available chip is pressed", async () => {
    const onClick = vi.fn();
    render(<ChoiceChip label="5:00" onClick={onClick} />);
    await userEvent.click(screen.getByRole("button", { name: "5:00" }));
    expect(onClick).toHaveBeenCalledOnce();
  });

  test("unavailable chip is disabled, cannot be clicked and is never pressed", async () => {
    const onClick = vi.fn();
    render(<ChoiceChip label="2:30" unavailable strikeThrough selected onClick={onClick} />);
    const chip = screen.getByRole("button", { name: "2:30" });
    expect(chip).toBeDisabled();
    expect(chip).toHaveAttribute("aria-pressed", "false");
    expect(chip).toHaveClass("border-dashed");
    await userEvent.click(chip);
    expect(onClick).not.toHaveBeenCalled();
  });

  test("strike-through only applies to unavailable chips", () => {
    render(
      <>
        <ChoiceChip label="2:30" unavailable strikeThrough />
        <ChoiceChip label="3:00" strikeThrough />
      </>,
    );
    expect(screen.getByText("2:30")).toHaveClass("line-through");
    expect(screen.getByText("3:00")).not.toHaveClass("line-through");
  });

  test("two-line layout puts the caption in the accessible name in reading order", () => {
    render(
      <>
        <ChoiceChip label="14" caption="Mon" captionPlacement="above" />
        <ChoiceChip label="Karim" caption="Free now" captionTone="success" />
      </>,
    );
    expect(screen.getByRole("button", { name: "Mon 14" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Karim Free now" })).toBeInTheDocument();
  });
});

test("leading avatar is decorative and left out of the accessible name", () => {
  render(<ChoiceChip label="Rahim" leading={<span>R</span>} />);
  expect(screen.getByRole("button", { name: "Rahim" })).toBeInTheDocument();
});

test("barber card and filter pill use the design's label sizing", () => {
  render(
    <>
      <ChoiceChip label="Rahim" shape="card" labelSize="xs" labelWeight="semibold" />
      <ChoiceChip label="Karim" shape="pill" />
    </>,
  );
  expect(screen.getByText("Rahim")).toHaveClass("text-xs", "font-semibold");
  expect(screen.getByRole("button", { name: "Rahim" })).toHaveClass("rounded-field");
  expect(screen.getByText("Karim")).toHaveClass("font-semibold");
  expect(screen.getByRole("button", { name: "Karim" })).toHaveClass("rounded-full", "border-line-strong");
});
